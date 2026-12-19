package com.example.mybazar.voice

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile

class WavWriter(
    private val context: Context,
    private val sampleRate: Int = 16000
) {
    companion object {
        fun clearWavCache(context: Context) {
            try {
                context.cacheDir
                    .listFiles { _, name -> name.startsWith("recording_") && name.endsWith(".wav") }
                    ?.forEach { it.delete() }
            } catch (_: Exception) {}
        }
    }

    private var outputStream: FileOutputStream? = null
    private var dataLength: Int = 0
    private var closed: Boolean = true
    private lateinit var wavFile: File

    @Synchronized
    fun start(): File {
        val cacheDir = context.cacheDir
        wavFile = File(cacheDir, "recording_${System.currentTimeMillis()}.wav")
        val out = FileOutputStream(wavFile)
        try {
            // Write placeholder header (44 bytes)
            out.write(ByteArray(44))
        } catch (e: IOException) {
            out.close()
            throw e
        }
        outputStream = out

        dataLength = 0
        closed = false
        return wavFile
    }

    @Synchronized
    fun writeFrame(frame: ShortArray) {
        if (closed) return
        val out = outputStream ?: return
        val bytes = shortArrayToByteArray(frame)
        try {
            out.write(bytes)
            dataLength += bytes.size
        } catch (_: IOException) {
            // Shutdown may be closing the stream; never crash the capture thread.
            closed = true
        }
    }

    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        val out = outputStream
        outputStream = null
        try {
            out?.flush()
            out?.close()
            updateHeader()
        } catch (_: IOException) {
            // Keep whatever was written; only the final header update is lost.
        }
    }

    private fun updateHeader() {
        if (!::wavFile.isInitialized || !wavFile.exists()) return
        val totalLength = wavFile.length()
        if (totalLength < 44L) return

        val header = ByteArray(44)

        // RIFF header
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()

        // File size - 8
        val fileSize = (totalLength - 8L).toInt()
        header[4] = (fileSize and 0xFF).toByte()
        header[5] = ((fileSize shr 8) and 0xFF).toByte()
        header[6] = ((fileSize shr 16) and 0xFF).toByte()
        header[7] = ((fileSize shr 24) and 0xFF).toByte()

        // WAVE
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()

        // fmt chunk
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()

        // fmt chunk size (16 for PCM)
        header[16] = 16
        header[17] = 0
        header[18] = 0
        header[19] = 0

        // Audio format (1 = PCM)
        header[20] = 1
        header[21] = 0

        // Channels (1 = mono)
        header[22] = 1
        header[23] = 0

        // Sample rate
        header[24] = (sampleRate and 0xFF).toByte()
        header[25] = ((sampleRate shr 8) and 0xFF).toByte()
        header[26] = ((sampleRate shr 16) and 0xFF).toByte()
        header[27] = ((sampleRate shr 24) and 0xFF).toByte()

        // Byte rate (sampleRate * channels * bitsPerSample/8)
        val byteRate = sampleRate * 1 * 2
        header[28] = (byteRate and 0xFF).toByte()
        header[29] = ((byteRate shr 8) and 0xFF).toByte()
        header[30] = ((byteRate shr 16) and 0xFF).toByte()
        header[31] = ((byteRate shr 24) and 0xFF).toByte()

        // Block align (channels * bitsPerSample/8)
        header[32] = 2
        header[33] = 0

        // Bits per sample (16)
        header[34] = 16
        header[35] = 0

        // data chunk
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()

        // Data size
        val dataSize = dataLength
        header[40] = (dataSize and 0xFF).toByte()
        header[41] = ((dataSize shr 8) and 0xFF).toByte()
        header[42] = ((dataSize shr 16) and 0xFF).toByte()
        header[43] = ((dataSize shr 24) and 0xFF).toByte()

        // Patch only the 44-byte header in place without loading the whole file into memory.
        RandomAccessFile(wavFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    private fun shortArrayToByteArray(shortArray: ShortArray): ByteArray {
        val byteArray = ByteArray(shortArray.size * 2)
        for (i in shortArray.indices) {
            val short = shortArray[i]
            byteArray[i * 2] = (short.toInt() and 0xFF).toByte()
            byteArray[i * 2 + 1] = ((short.toInt() shr 8) and 0xFF).toByte()
        }
        return byteArray
    }
}
