package com.example.mybazar.voice

import com.example.mybazar.data.SttMode

enum class VoiceInputRoute {
    ELEVENLABS,
    GOOGLE
}

object VoiceInputRouter {

    fun route(mode: SttMode, elevenLabsUsable: Boolean): VoiceInputRoute = when (mode) {
        SttMode.GOOGLE -> VoiceInputRoute.GOOGLE
        SttMode.ELEVENLABS -> VoiceInputRoute.ELEVENLABS
        SttMode.AUTO -> if (elevenLabsUsable) VoiceInputRoute.ELEVENLABS else VoiceInputRoute.GOOGLE
    }

    fun allowsGoogleFallback(mode: SttMode): Boolean = mode == SttMode.AUTO
}
