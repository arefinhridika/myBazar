package com.example.mybazar.voice

import android.content.Context
import android.util.Log
import com.example.mybazar.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.log10
import kotlin.math.sqrt

class VoiceRecorderSession(
    private val context: Context,
    private val config: RecorderConfig = RecorderConfig()
) {
    private val TAG = "VoiceRecorder"

    private val scope = CoroutineScope(Dispatchers.Default)
    private var captureJob: Job? = null

    @Volatile
    private var stopped = false

    private val pcmCapture = PcmCapture(config)
    private val speechDetector: SileroSpeechDetector = SileroSpeechDetector(context, config)
    private val noiseFloorTracker = NoiseFloorTracker(config.noiseFloorAlpha)
    private val endpointer = Endpointer(config)
    private val wavWriter = WavWriter(context, config.sampleRate)

    // Ring buffer for pre-speech audio (so the first syllable isn't clipped)
    private val preSpeechFrames = config.preSpeechMs / ((config.frameSize * 1000) / config.sampleRate) + 2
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
    private var totalMs: Long = 0
    private var lastLogTimeMs: Long = 0

    fun start() {
        if (captureJob != null) return

        stopped = false
        speechStarted = false
        ringBuffer.clear()
        endpointer.reset()
        Endpointer.debugLogging = BuildConfig.DEBUG
        _stateFlow.value = RecorderState.Listening
        _resultFlow.value = null
        startTimeMs = System.currentTimeMillis()
        lastLogTimeMs = startTimeMs

        wavFile = wavWriter.start()

        pcmCapture.start { frame ->
            processFrame(frame)
        }

        // Observe level changes from PcmCapture for the UI waveform
        captureJob = scope.launch {
            pcmCapture.levelFlow.collect { level ->
                _levelFlow.value = level
            }
        }
    }

    /**
     * Called automatically when the endpointer reaches Done/Discard/noSpeechTimeout.
     * Does NOT cancel the endpointer — reads the result as-is.
     */
    private fun finishNaturally() {
        if (stopped) return
        stopped = true

        captureJob?.cancel()
        captureJob = null
        pcmCapture.stop()
        wavWriter.close()
        speechDetector.close()

        totalMs = System.currentTimeMillis() - startTimeMs
        val result = endpointer.getResult(wavFile ?: File(""))
        _resultFlow.value = result
        _stateFlow.value = RecorderState.Done

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Finished naturally: totalMs=$totalMs, result=$result")
        }

        if (result !is RecorderResult.Speech) {
            wavFile?.delete()
        }
    }

    /**
     * Called by the UI when the user taps Cancel, or by DisposableEffect on dialog close.
     * Marks the result as NoSpeech and cleans up.
     */
    fun stop() {
        if (stopped) return
        stopped = true

        endpointer.cancel()   // mark Cancel so getResult() → NoSpeech
        captureJob?.cancel()
        captureJob = null
        pcmCapture.stop()
        wavWriter.close()
        speechDetector.close()

        totalMs = System.currentTimeMillis() - startTimeMs
        _resultFlow.value = RecorderResult.NoSpeech
        _stateFlow.value = RecorderState.Done

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stopped by user: totalMs=$totalMs")
        }

        wavFile?.delete()
    }

    private fun processFrame(frame: ShortArray) {
        if (stopped) return

        // Work on a copy so the ring buffer holds independent data
        val frameCopy = frame.copyOf()

        val isSpeech = speechDetector.isSpeech(frame)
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
                wavWriter.writeFrame(buffered)
            }
            ringBuffer.clear()
        }

        if (speechStarted) {
            // Write every frame after speech start (silence included — ElevenLabs handles it)
            wavWriter.writeFrame(frameCopy)
        } else {
            // Keep a rolling window of pre-speech frames
            if (ringBuffer.size >= preSpeechFrames) ringBuffer.removeFirst()
            ringBuffer.addLast(frameCopy)
        }

        if (shouldEnd) {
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
        var sum = 0.0
        for (sample in frame) {
            sum += sample * sample
        }
        val rms = sqrt(sum / frame.size)
        return if (rms > 0) 20 * log10(rms / 32768.0).toFloat() else -60f
    }
}
