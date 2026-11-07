package com.example.mybazar.data

enum class SttMode(val displayName: String, val description: String) {
    AUTO(
        displayName = "স্বয়ংক্রিয় (Auto)",
        description = "ElevenLabs, কাজ না করলে Google"
    ),
    ELEVENLABS(
        displayName = "ElevenLabs STT",
        description = "শুধু ElevenLabs, fallback নেই"
    ),
    GOOGLE(
        displayName = "Google STT",
        description = "শুধু Google STT"
    )
}
