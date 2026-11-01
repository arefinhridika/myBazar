package com.example.mybazar.voice

import java.io.File

sealed class RecorderResult {
    data class Speech(val wavFile: File, val speechMs: Long) : RecorderResult()
    data object NoSpeech : RecorderResult()
    data object TooShort : RecorderResult()
    data class Error(val reason: String) : RecorderResult()
}
