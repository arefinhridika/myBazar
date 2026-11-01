package com.example.mybazar.voice

interface SpeechDetector {
    fun isSpeech(frame: ShortArray): Boolean
    fun close()
}
