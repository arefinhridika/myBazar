package com.example.mybazar.voice

object ElevenLabsConfig {
    // API key for ElevenLabs Scribe STT API
    var apiKey: String = "sk_459dd177f48f78d0b7abc3e5e93f9833d59c7d304555e7af"

    const val ENDPOINT_URL = "https://api.elevenlabs.io/v1/speech-to-text"
    const val MODEL_ID = "scribe_v1"
    // ISO-639-1 two-letter code (bng/ISO-639-3 is rejected by the API)
    const val LANGUAGE_CODE = "ben"
}
