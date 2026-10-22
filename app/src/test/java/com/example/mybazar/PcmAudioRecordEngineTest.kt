package com.example.mybazar

import com.example.mybazar.voice.PcmAudioRecordEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

class PcmAudioRecordEngineTest {

    @Test
    fun writeWavHeader_generatesValid44ByteHeader() {
        val tempFile = File.createTempFile("test_wav", ".wav")
        val sampleData = ByteArray(3200) // 100ms of audio at 16kHz 16-bit mono

        FileOutputStream(tempFile).use { fos ->
            PcmAudioRecordEngine.writeWavHeader(fos, sampleData.size, PcmAudioRecordEngine.SAMPLE_RATE, 1, 16)
            fos.write(sampleData)
        }

        assertEquals(44L + sampleData.size, tempFile.length())
        val bytes = tempFile.readBytes()

        // RIFF magic header bytes 'R', 'I', 'F', 'F'
        assertEquals('R'.code.toByte(), bytes[0])
        assertEquals('I'.code.toByte(), bytes[1])
        assertEquals('F'.code.toByte(), bytes[2])
        assertEquals('F'.code.toByte(), bytes[3])

        // WAVE header bytes 'W', 'A', 'V', 'E'
        assertEquals('W'.code.toByte(), bytes[8])
        assertEquals('A'.code.toByte(), bytes[9])
        assertEquals('V'.code.toByte(), bytes[10])
        assertEquals('E'.code.toByte(), bytes[11])

        tempFile.delete()
    }
}
