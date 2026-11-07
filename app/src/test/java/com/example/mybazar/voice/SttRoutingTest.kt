package com.example.mybazar.voice

import com.example.mybazar.data.SttMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SttRoutingTest {

    @Test
    fun googleModeAlwaysUsesGoogle() {
        assertEquals(VoiceInputRoute.GOOGLE, VoiceInputRouter.route(SttMode.GOOGLE, true))
        assertEquals(VoiceInputRoute.GOOGLE, VoiceInputRouter.route(SttMode.GOOGLE, false))
    }

    @Test
    fun elevenLabsModeAlwaysUsesElevenLabs() {
        assertEquals(VoiceInputRoute.ELEVENLABS, VoiceInputRouter.route(SttMode.ELEVENLABS, true))
        assertEquals(VoiceInputRoute.ELEVENLABS, VoiceInputRouter.route(SttMode.ELEVENLABS, false))
    }

    @Test
    fun autoModeUsesElevenLabsWhenUsable() {
        assertEquals(VoiceInputRoute.ELEVENLABS, VoiceInputRouter.route(SttMode.AUTO, true))
    }

    @Test
    fun autoModeFallsBackToGoogleWhenNotUsable() {
        assertEquals(VoiceInputRoute.GOOGLE, VoiceInputRouter.route(SttMode.AUTO, false))
    }

    @Test
    fun googleFallbackOnlyAllowedInAutoMode() {
        assertTrue(VoiceInputRouter.allowsGoogleFallback(SttMode.AUTO))
        assertFalse(VoiceInputRouter.allowsGoogleFallback(SttMode.ELEVENLABS))
        assertFalse(VoiceInputRouter.allowsGoogleFallback(SttMode.GOOGLE))
    }
}
