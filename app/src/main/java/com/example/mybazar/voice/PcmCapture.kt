package com.example.mybazar.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.max
import kotlin.math.sqrt

class PcmCapture(
    private val config: RecorderConfig
) {
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var automaticGainControl: AutomaticGainControl? = null
    @Volatile
    private var isRecording = false

    private val _levelFlow = MutableStateFlow(0f)
    val levelFlow: StateFlow<Float> = _levelFlow

    /**
     * Returns false when the microphone could not be initialized so the session
     * can surface a RecorderResult.Error instead of crashing.
     */
    @SuppressLint("MissingPermission")
    @Synchronized
    fun start(onFrame: (ShortArray) -> Unit): Boolean {
        if (isRecording) return true

        val minBufferSize = AudioRecord.getMinBufferSize(
            config.sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = if (minBufferSize > 0) {
            max(minBufferSize * 2, config.frameSize * 4)
        } else {
            config.frameSize * 4
        }

        return try {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                config.sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return false
            }

            audioRecord = recorder
            attachEffects(recorder.audioSessionId)
            recorder.startRecording()
            isRecording = true

            Thread {
                val buffer = ShortArray(config.frameSize)
                while (isRecording) {
                    val read = try {
                        recorder.read(buffer, 0, buffer.size)
                    } catch (_: Exception) {
                        -1
                    }
                    if (read > 0) {
                        val frame = buffer.copyOf(read)
                        _levelFlow.value = calculateLevel(frame)
                        onFrame(frame)
                    } else if (read < 0) {
                        break
                    }
                }
            }.apply {
                name = "PcmCapture"
                start()
            }
            true
        } catch (_: Exception) {
            releaseResources()
            false
        }
    }

    @Synchronized
    fun stop() {
        val recorder = audioRecord
        if (!isRecording && recorder == null) return
        isRecording = false
        audioRecord = null
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        releaseResources()
    }

    private fun attachEffects(sessionId: Int) {
        if (config.enableNoiseSuppressor) {
            try {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { setEnabled(true) }
            } catch (_: Exception) {
            }
        }
        if (config.enableAutomaticGainControl) {
            try {
                automaticGainControl = AutomaticGainControl.create(sessionId)?.apply { setEnabled(true) }
            } catch (_: Exception) {
            }
        }
    }

    private fun releaseResources() {
        try {
            noiseSuppressor?.release()
        } catch (_: Exception) {
        }
        noiseSuppressor = null
        try {
            automaticGainControl?.release()
        } catch (_: Exception) {
        }
        automaticGainControl = null
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }

    private fun calculateLevel(frame: ShortArray): Float {
        var sum = 0.0
        for (sample in frame) {
            sum += sample * sample
        }
        val rms = sqrt(sum / frame.size)
        return (rms / 32768.0).toFloat()
    }
}
