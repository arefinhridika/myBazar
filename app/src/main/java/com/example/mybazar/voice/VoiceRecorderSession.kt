package com.example.mybazar.voice

import android.content.Context
import android.util.Log
import com.example.mybazar.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.log10
import kotlin.math.sqrt

class VoiceRecorderSession(
    private val context: Context,
    private val config: RecorderConfig = RecorderConfig()
) {
    private val TAG = "VoiceRecorder"

    private val scope = CoroutineScope(Dispatchers.Default)
    private var levelJob: Job? = null

    private val stopped = AtomicBoolean(false)

    @Volatile
    private var sessionJob: Job? = null

    private var pcmCapture: PcmCapture? = null
    private var speechDetector: SileroSpeechDetector? = null
    private var wavWriter: WavWriter? = null
    private val noiseFloorTracker = NoiseFloorTracker(config.noiseFloorAlpha)
    private val endpointer = Endpointer(config)

    // Ring buffer for pre-speech audio (so the first syllable isn't clipped)
    private val frameDurationMs = ((config.frameSize * 1000) / config.sampleRate).coerceAtLeast(1)
    private val preSpeechFrames = config.preSpeechMs / frameDurationMs + 2
    private val ringBuffer = ArrayDeque<ShortArray>(preSpeechFrames)
    private var speechStarted = false  // true once Candidate → Speaking confirmed

    private val _stateFlow = MutableStateFlow<RecorderState>(RecorderState.Idle)
    val stateFlow: StateFlow<RecorderState> = _stateFlow

    private val _resultFlow = MutableStateFlow<RecorderResult?>(null)
    val resultFlow: StateFlow<RecorderResult?> = _resultFlow

    private val _levelFlow = MutableStateFlow(0f)
    val levelFlow: StateFlow<Float> = _levelFlow

    private val _isSpeechFlow = MutableStateFlow(false)
    val isSpeechFlow: StateFlow<Boolean> = _isSpeechFlow

    private var wavFile: File? = null
    private var startTimeMs: Long = 0
    private var lastLogTimeMs: Long = 0

    fun start() {
        if (sessionJob != null) return

        stopped.set(false)
        speechStarted = false
        ringBuffer.clear()
        endpointer.reset()
        Endpointer.debugLogging = BuildConfig.DEBUG
        _stateFlow.value = RecorderState.Listening
        _resultFlow.value = null
        _levelFlow.value = 0f
        _isSpeechFlow.value = false
        startTimeMs = System.currentTimeMillis()
        lastLogTimeMs = startTimeMs

        sessionJob = scope.launch { startInternal() }
    }

    private fun startInternal() {
        try {
            val detector = SileroSpeechDetector(context, config)
            val capture = PcmCapture(config)
            val writer = WavWriter(context, config.sampleRate)
            val file = writer.start()

            synchronized(this) {
                if (stopped.get()) {
                    writer.close()
                    detector.close()
                    file.delete()
                    return
                }
                wavFile = file
                wavWriter = writer
                speechDetector = detector
                pcmCapture = capture
            }

            levelJob = scope.launch {
                capture.levelFlow.collect { level ->
                    _levelFlow.value = level
                }
            }

            val started = capture.start { frame ->
                processFrame(frame)
            }

            if (stopped.get()) {
                // stop() ran while the microphone was starting; release everything here.
                capture.stop()
                cleanup()
                synchronized(this) {
                    wavFile?.delete()
                    wavFile = null
                }
                return
            }

            if (!started) {
                fail("মাইক্রোফোন শুরু করা যায়নি")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fail(e.message ?: "রেকর্ডার শুরু করা যায়নি")
        }
    }

    /**
     * Called automatically when the endpointer reaches Done/Discard/noSpeechTimeout.
     * Does NOT cancel the endpointer — reads the result as-is.
     */
    private fun finishNaturally() {
        if (!stopped.compareAndSet(false, true)) return

        sessionJob?.cancel()
        sessionJob = null
        cleanup()

        val file = synchronized(this) {
            val current = wavFile
            wavFile = null
            current
        }
        val result = endpointer.getResult(file ?: File(""))
        _resultFlow.value = result
        _stateFlow.value = RecorderState.Done

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Finished naturally: totalMs=${System.currentTimeMillis() - startTimeMs}, result=$result")
        }

        if (result !is RecorderResult.Speech) {
            file?.delete()
        }
    }

    /**
     * Called by the UI when the user taps Cancel, or by DisposableEffect on dialog close.
     * A user cancel is silent: no result is emitted so the caller does not fall back.
     */
    fun stop() {
        if (!stopped.compareAndSet(false, true)) return

        sessionJob?.cancel()
        sessionJob = null
        cleanup()

        synchronized(this) {
            wavFile?.delete()
            wavFile = null
        }
        _stateFlow.value = RecorderState.Done

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stopped by user: totalMs=${System.currentTimeMillis() - startTimeMs}")
        }
    }

    private fun fail(reason: String) {
        if (!stopped.compareAndSet(false, true)) return

        sessionJob?.cancel()
        sessionJob = null
        cleanup()

        synchronized(this) {
            wavFile?.delete()
            wavFile = null
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Recorder error: $reason")
        }

        _resultFlow.value = RecorderResult.Error(reason)
        _stateFlow.value = RecorderState.Done
    }

    @Synchronized
    private fun cleanup() {
        levelJob?.cancel()
        levelJob = null
        pcmCapture?.stop()
        pcmCapture = null
        wavWriter?.close()
        wavWriter = null
        speechDetector?.close()
        speechDetector = null
        _levelFlow.value = 0f
        _isSpeechFlow.value = false
    }

    private fun processFrame(frame: ShortArray) {
        if (stopped.get() || frame.isEmpty()) return
        val detector = speechDetector ?: return
        val writer = wavWriter ?: return

        // Work on a copy so the ring buffer holds independent data
        val frameCopy = frame.copyOf()

        // Silero VAD expects exact frameSize samples; treat short/partial frames as non-speech.
        val isSpeech = if (frame.size == config.frameSize) {
            try {
                detector.isSpeech(frame)
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
        val levelDb = calculateDbfs(frame)
        val noiseFloorDb = noiseFloorTracker.update(frame, isSpeech)

        _isSpeechFlow.value = isSpeech

        val gateOpen = levelDb > (noiseFloorDb + config.gateMarginDb)
        val gatedSpeech = isSpeech && gateOpen

        val shouldEnd = endpointer.processFrame(gatedSpeech, levelDb, noiseFloorDb)

        // Once the endpointer confirms speech has started (first gatedSpeech frame),
        // flush the ring buffer into the WAV so pre-speech context is captured.
        if (gatedSpeech && !speechStarted) {
            speechStarted = true
            for (buffered in ringBuffer) {
                writer.writeFrame(buffered)
            }
            ringBuffer.clear()
        }

        if (speechStarted) {
            // Write every frame after speech start (silence included — ElevenLabs handles it)
            writer.writeFrame(frameCopy)
        } else {
            // Keep a rolling window of pre-speech frames
            if (ringBuffer.size >= preSpeechFrames) ringBuffer.removeFirst()
            ringBuffer.addLast(frameCopy)
        }

        if (shouldEnd) {
            finishNaturally()
            return
        }

        val elapsedMs = System.currentTimeMillis() - startTimeMs
        if (speechStarted && elapsedMs >= config.maxRecordingMs) {
            endpointer.forceFinish()
            finishNaturally()
            return
        }

        if (BuildConfig.DEBUG) {
            val currentTimeMs = System.currentTimeMillis()
            if (currentTimeMs - lastLogTimeMs >= 1000) {
                Log.d(
                    TAG,
                    "levelDb=${"%.1f".format(levelDb)}, " +
                    "noiseFloorDb=${"%.1f".format(noiseFloorDb)}, " +
                    "margin=${"%.1f".format(levelDb - noiseFloorDb)}, " +
                    "speech=$isSpeech, gate=$gateOpen"
                )
                lastLogTimeMs = currentTimeMs
            }
        }
    }

    private fun calculateDbfs(frame: ShortArray): Float {
        if (frame.isEmpty()) return -60f
        var sum = 0.0
        for (sample in frame) {
            val s = sample.toDouble()
            sum += s * s
        }
        val rms = sqrt(sum / frame.size)
        return if (rms > 0) 20 * log10(rms / 32768.0).toFloat() else -60f
    }
}
