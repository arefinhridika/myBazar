package com.example.mybazar.voice

sealed class RecorderState {
    data object Idle : RecorderState()
    data object Listening : RecorderState()
    data object Processing : RecorderState()
    data object Done : RecorderState()
}
