package com.example.mybazar.voice

import com.example.mybazar.BuildConfig

object ElevenLabsConfig {
    // Injected from local.properties; never hardcode the key in source.
    val apiKey: String = BuildConfig.ELEVENLABS_API_KEY

    const val ENDPOINT_URL = "https://api.elevenlabs.io/v1/speech-to-text"
    const val MODEL_ID = "scribe_v1"
    // ISO 639-2/3 code for Bengali; Scribe rejects the non-standard "bng".
    const val LANGUAGE_CODE = "ben"
}
