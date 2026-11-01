package com.example.mybazar.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PcmCapture(
    private val config: RecorderConfig
) {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private val _levelFlow = MutableStateFlow(0f)
    val levelFlow: StateFlow<Float> = _levelFlow

    private val bufferSize: Int = AudioRecord.getMinBufferSize(
        config.sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ) * 2

    fun start(onFrame: (ShortArray) -> Unit) {
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            config.sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        if (config.enableNoiseSuppressor) {
            attachNoiseSuppressor()
        }

        if (config.enableAutomaticGainControl) {
            attachAutomaticGainControl()
        }

        audioRecord?.startRecording()
        isRecording = true

        Thread {
            val buffer = ShortArray(config.frameSize)
            while (isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    val level = calculateLevel(buffer)
                    _levelFlow.value = level
                    onFrame(buffer)
                }
            }
        }.start()
    }

    fun stop() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
    }

    private fun attachNoiseSuppressor() {
        val ns = audioRecord?.getAudioSessionId()?.let { sessionId ->
            android.media.audiofx.NoiseSuppressor.create(sessionId)
        }
        ns?.setEnabled(true)
    }

    private fun attachAutomaticGainControl() {
        val agc = audioRecord?.getAudioSessionId()?.let { sessionId ->
            android.media.audiofx.AutomaticGainControl.create(sessionId)
        }
        agc?.setEnabled(true)
    }

    private fun calculateLevel(frame: ShortArray): Float {
        var sum = 0.0
        for (sample in frame) {
            sum += sample * sample
        }
        val rms = kotlin.math.sqrt(sum / frame.size)
        return (rms / 32768.0).toFloat()
    }
}
