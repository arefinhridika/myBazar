package com.example.mybazar

import com.example.mybazar.voice.ElevenLabsConfig
import com.example.mybazar.voice.ElevenLabsScribeClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class ElevenLabsScribeClientTest {

    @Test
    fun parseResponseJson_validText() {
        val sampleJson = """{"text":"চাল ৫ কেজি ২৯৯৯ টাকা","language_code":"bng"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertEquals("চাল ৫ কেজি ২৯৯৯ টাকা", text)
    }

    @Test
    fun parseResponseJson_emptyTextReturnsNull() {
        val sampleJson = """{"text":"","language_code":"bng"}"""
        val text = ElevenLabsScribeClient.parseResponseJson(sampleJson)
        assertNull(text)
    }

    @Test
    fun parseResponseJson_invalidJsonReturnsNull() {
        val text = ElevenLabsScribeClient.parseResponseJson("not json")
        assertNull(text)
    }

    @Test
    fun debugElevenLabsApi400Error() = runBlocking {
        if (ElevenLabsConfig.apiKey.isNotBlank()) {
            val tempFile = File.createTempFile("voice_input", ".m4a")
            tempFile.writeBytes(ByteArray(2048)) // 2KB dummy payload
            val result = ElevenLabsScribeClient.transcribeAudioFile(tempFile)
            tempFile.delete()

            if (result.isFailure) {
                val exception = result.exceptionOrNull()
                println("ElevenLabs API Exception Details: ${exception?.message}")
            }
        }
    }
}
