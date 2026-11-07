package com.example.mybazar.voice

data class RecorderConfig(
    val sampleRate: Int = 16000,
    val frameSize: Int = 512,
    val vadMode: VadMode = VadMode.NORMAL,
    val speechThresholdMs: Int = 500,
    val silenceHangoverMs: Int = 900,   // endHangoverMs from plan
    val minSpeechDurationMs: Int = 300,
    val speechDurationMs: Int = 50,
    val silenceDurationMs: Int = 100,
    val gateMarginDb: Float = 10f,
    val noiseFloorAlpha: Float = 0.02f,
    val preSpeechMs: Int = 300,          // ring-buffer size before first word
    val noSpeechTimeoutMs: Int = 7000,   // cancel if Waiting too long
    val maxRecordingMs: Int = 30_000,    // hard cap once speech has started
    val enableNoiseSuppressor: Boolean = true,
    val enableAutomaticGainControl: Boolean = true
)

enum class VadMode {
    AGGRESSIVE,
    NORMAL,
    LOW_BITRATE
}
