package com.example.mybazar

import com.example.mybazar.voice.ElevenLabsScribeClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ElevenLabsScribeClientTest {

    @Test
    fun parseResponseJson_validText() {
        val sampleJson = """{"text":"চাল ৫ কেজি ২৯৯৯ টাকা","language_code":"ben"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertEquals("চাল ৫ কেজি ২৯৯৯ টাকা", text)
    }

    @Test
    fun parseResponseJson_emptyTextReturnsNull() {
        val sampleJson = """{"text":"","language_code":"ben"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertNull(text)
    }

    @Test
    fun parseResponseJson_invalidJsonReturnsNull() {
        val text = ElevenLabsScribeClient.parseResponseJson("not json")
        assertNull(text)
    }

    @Test
    fun parseResponseJson_handlesEscapedQuotes() {
        val sampleJson = """{"text":"চাল \"মিনিকেট\" ৫০০ টাকা"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertEquals("চাল \"মিনিকেট\" ৫০০ টাকা", text)
    }

    @Test
    fun parseResponseJson_decodesUnicodeEscapes() {
        val sampleJson = """{"text":"\u099A\u09BE\u09B2 \u09EB\u09E6\u09E6 \u099F\u09BE\u0995\u09BE"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertEquals("চাল ৫০০ টাকা", text)
    }
}
