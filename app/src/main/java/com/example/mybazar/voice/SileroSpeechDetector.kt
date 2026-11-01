package com.example.mybazar.voice

import android.content.Context
import com.konovalov.vad.silero.VadSilero
import com.konovalov.vad.silero.config.FrameSize
import com.konovalov.vad.silero.config.Mode
import com.konovalov.vad.silero.config.SampleRate
import java.io.Closeable

class SileroSpeechDetector(
    context: Context,
    config: RecorderConfig
) : SpeechDetector, Closeable {

    private val vad: VadSilero = VadSilero(
        context = context,
        sampleRate = mapSampleRate(config.sampleRate),
        frameSize = mapFrameSize(config.frameSize),
        mode = mapMode(config.vadMode),
        speechDurationMs = config.speechDurationMs,
        silenceDurationMs = config.silenceDurationMs
    )

    @Volatile
    private var closed = false

    override fun isSpeech(frame: ShortArray): Boolean {
        if (closed) return false
        return vad.isSpeech(frame)
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            vad.close()
        } catch (e: Exception) {
            // Ignore if already closed
        }
    }

    private fun mapSampleRate(sampleRate: Int): SampleRate {
        return when (sampleRate) {
            8000 -> SampleRate.SAMPLE_RATE_8K
            16000 -> SampleRate.SAMPLE_RATE_16K
            else -> SampleRate.SAMPLE_RATE_16K
        }
    }

    private fun mapFrameSize(frameSize: Int): FrameSize {
        return when (frameSize) {
            256 -> FrameSize.FRAME_SIZE_256
            512 -> FrameSize.FRAME_SIZE_512
            768 -> FrameSize.FRAME_SIZE_768
            1024 -> FrameSize.FRAME_SIZE_1024
            1536 -> FrameSize.FRAME_SIZE_1536
            else -> FrameSize.FRAME_SIZE_512
        }
    }

    private fun mapMode(mode: VadMode): Mode {
        return when (mode) {
            VadMode.AGGRESSIVE -> Mode.AGGRESSIVE
            VadMode.NORMAL -> Mode.NORMAL
            VadMode.LOW_BITRATE -> Mode.NORMAL
        }
    }
}
