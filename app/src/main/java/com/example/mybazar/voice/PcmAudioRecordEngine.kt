package com.example.mybazar.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.ArrayDeque
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * @deprecated Replaced by VoiceRecorderSession with Silero VAD for more reliable speech detection.
 * This class uses energy-based VAD which is less reliable on noisy environments.
 */
@Deprecated("Replaced by VoiceRecorderSession with Silero VAD")
class PcmAudioRecordEngine(private val context: Context) {

    companion object {
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val FRAME_SIZE_BYTES = 1600
        const val RING_BUFFER_MAX_FRAMES = 6

        fun writeWavHeader(
            out: FileOutputStream,
            totalAudioLen: Int,
            sampleRate: Int,
            channels: Int,
            bitsPerSample: Int
        ) {
            val totalDataLen = totalAudioLen + 36
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = channels * bitsPerSample / 8

            val header = ByteArray(44)
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()

            header[4] = (totalDataLen and 0xff).toByte()
            header[5] = (totalDataLen shr 8 and 0xff).toByte()
            header[6] = (totalDataLen shr 16 and 0xff).toByte()
            header[7] = (totalDataLen shr 24 and 0xff).toByte()

            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()

            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()

            header[16] = 16
            header[17] = 0
            header[18] = 0
            header[19] = 0

            header[20] = 1 // Audio format PCM
            header[21] = 0
            header[22] = channels.toByte()
            header[23] = 0

            header[24] = (sampleRate and 0xff).toByte()
            header[25] = (sampleRate shr 8 and 0xff).toByte()
            header[26] = (sampleRate shr 16 and 0xff).toByte()
            header[27] = (sampleRate shr 24 and 0xff).toByte()

            header[28] = (byteRate and 0xff).toByte()
            header[29] = (byteRate shr 8 and 0xff).toByte()
            header[30] = (byteRate shr 16 and 0xff).toByte()
            header[31] = (byteRate shr 24 and 0xff).toByte()

            header[32] = blockAlign.toByte()
            header[33] = 0
            header[34] = bitsPerSample.toByte()
            header[35] = 0

            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()

            header[40] = (totalAudioLen and 0xff).toByte()
            header[41] = (totalAudioLen shr 8 and 0xff).toByte()
            header[42] = (totalAudioLen shr 16 and 0xff).toByte()
            header[43] = (totalAudioLen shr 24 and 0xff).toByte()

            out.write(header, 0, 44)
        }
    }

    private var audioRecord: AudioRecord? = null
    @Volatile private var isRecording = false

    var currentNormalizedRms: Float = 0f
        private set

    @SuppressLint("MissingPermission")
    suspend fun recordSpeechUntilSilence(): File? = withContext(Dispatchers.IO) {
        val minBufferSize = max(
            AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT),
            FRAME_SIZE_BYTES * 4
        )

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                minBufferSize
            )
        } catch (_: Exception) {
            return@withContext null
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }

        audioRecord = recorder
        isRecording = true

        val ringBuffer = ArrayDeque<ByteArray>()
        val speechPayload = ByteArrayOutputStream()

        var totalFrames = 0
        var speechDetected = false
        var consecutiveSpeechFrames = 0
        var silenceFrames = 0
        var noiseFloorSum = 0f
        var speechThreshold = 0.32f

        val frameBuffer = ByteArray(FRAME_SIZE_BYTES)

        try {
            recorder.startRecording()

            while (isRecording) {
                val bytesRead = recorder.read(frameBuffer, 0, FRAME_SIZE_BYTES)
                if (bytesRead <= 0) continue

                totalFrames++
                val frameCopy = frameBuffer.copyOf(bytesRead)
                val rms = calculateRms(frameCopy, bytesRead)
                currentNormalizedRms = rms

                // 1. Initial 250ms (5 frames) noise floor calibration
                if (totalFrames <= 5) {
                    noiseFloorSum += rms
                    if (totalFrames == 5) {
                        val avgNoise = noiseFloorSum / 5f
                        speechThreshold = (avgNoise * 2.0f).coerceIn(0.28f, 0.48f)
                    }
                    if (ringBuffer.size >= RING_BUFFER_MAX_FRAMES) ringBuffer.removeFirst()
                    ringBuffer.addLast(frameCopy)
                    continue
                }

                // Maintain 300ms pre-speech rolling ring buffer
                if (!speechDetected) {
                    if (ringBuffer.size >= RING_BUFFER_MAX_FRAMES) ringBuffer.removeFirst()
                    ringBuffer.addLast(frameCopy)
                }

                // 2. VAD State Machine
                if (rms >= speechThreshold) {
                    consecutiveSpeechFrames++
                    if (consecutiveSpeechFrames >= 2 && !speechDetected) {
                        speechDetected = true
                        // Prepend the 300ms ring buffer to guarantee 0% word-start syllable clipping
                        while (ringBuffer.isNotEmpty()) {
                            speechPayload.write(ringBuffer.removeFirst())
                        }
                    }
                    if (speechDetected) {
                        speechPayload.write(frameCopy)
                    }
                    silenceFrames = 0
                } else {
                    consecutiveSpeechFrames = 0
                    if (speechDetected) {
                        speechPayload.write(frameCopy)
                        silenceFrames++
                        // 28 frames * 50ms = 1.4 seconds post-speech silence cutoff (allows natural mid-sentence pauses)
                        if (silenceFrames >= 28) {
                            break
                        }
                    } else {
                        // If no speech detected after 4 seconds (80 frames), dismiss without STT request
                        if (totalFrames >= 80) {
                            stop()
                            return@withContext null
                        }
                    }
                }
            }
        } catch (_: Exception) {
            stop()
            return@withContext null
        } finally {
            try {
                recorder.stop()
                recorder.release()
            } catch (_: Exception) {}
            audioRecord = null
            isRecording = false
        }

        val rawPcmBytes = speechPayload.toByteArray()
        if (!speechDetected || rawPcmBytes.isEmpty()) {
            return@withContext null
        }

        // Encode clean WAV file with 44-byte RIFF header
        val outputFile = File(context.cacheDir, "voice_input.wav")
        if (outputFile.exists()) outputFile.delete()

        try {
            FileOutputStream(outputFile).use { fos ->
                writeWavHeader(fos, rawPcmBytes.size, SAMPLE_RATE, 1, 16)
                fos.write(rawPcmBytes)
            }
            if (outputFile.exists() && outputFile.length() > 44L) outputFile else null
        } catch (_: Exception) {
            null
        }
    }

    fun stop() {
        isRecording = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
    }

    private fun calculateRms(buffer: ByteArray, bytesRead: Int): Float {
        if (bytesRead < 2) return 0f
        val shortBuffer = ByteBuffer.wrap(buffer, 0, bytesRead).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        var sum = 0.0
        val sampleCount = shortBuffer.remaining()
        if (sampleCount == 0) return 0f

        while (shortBuffer.hasRemaining()) {
            val sample = shortBuffer.get().toDouble()
            sum += sample * sample
        }
        val rms = sqrt(sum / sampleCount)
        return min(1.0f, (rms / 10000.0).toFloat())
    }
}
