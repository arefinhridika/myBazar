package com.example.mybazar

import com.example.mybazar.voice.ElevenLabsUserClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevenLabsUserClientTest {

    @Test
    fun parseSubscriptionJson_hasCredits() {
        val json = """{"subscription":{"character_count":38,"character_limit":10000}}"""
        assertTrue(ElevenLabsUserClient.parseSubscriptionJson(json))
    }

    @Test
    fun parseSubscriptionJson_limitReached() {
        val json = """{"subscription":{"character_count":10000,"character_limit":10000}}"""
        assertFalse(ElevenLabsUserClient.parseSubscriptionJson(json))
    }
}
