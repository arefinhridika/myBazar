package com.example.mybazar.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlin.math.log10

/**
 * @deprecated MediaRecorder-based recording replaced by VoiceRecorderSession with Silero VAD.
 * Cache clearing methods are still used by ShoppingScreen.
 */
@Deprecated("Replaced by VoiceRecorderSession with Silero VAD")
class AudioRecorder(private val context: Context) {

    companion object {
        fun clearAudioCache(context: Context) {
            try {
                val cacheDir = context.cacheDir
                cacheDir.listFiles { _, name -> name.startsWith("voice_input") }?.forEach {
                    it.delete()
                }
            } catch (_: Exception) {}
        }

        fun clearWavCache(context: Context) {
            try {
                val cacheDir = context.cacheDir
                cacheDir.listFiles { _, name -> name.startsWith("recording_") && name.endsWith(".wav") }?.forEach {
                    it.delete()
                }
            } catch (_: Exception) {}
        }
    }

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null

    @Deprecated("Replaced by VoiceRecorderSession")
    fun startRecording(): File? {
        stopRecording()
        try {
            val file = File(context.cacheDir, "voice_input.m4a")
            if (file.exists()) file.delete()

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            outputFile = file
            return file
        } catch (_: Exception) {
            stopRecording()
            return null
        }
    }

    fun getMaxAmplitude(): Int {
        return try {
            mediaRecorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun getLiveAmplitudeLevel(): Float {
        val maxAmp = getMaxAmplitude()
        if (maxAmp <= 0) return 0f
        val ratio = maxAmp / 32767.0
        val db = 20.0 * log10(ratio.coerceAtLeast(1e-4))
        return ((db + 50.0) / 50.0).coerceIn(0.0, 1.0).toFloat()
    }

    @Deprecated("Replaced by VoiceRecorderSession")
    fun stopRecording(): File? {
        return try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            val file = outputFile
            outputFile = null
            if (file != null && file.exists() && file.length() > 0L) file else null
        } catch (_: Exception) {
            mediaRecorder?.release()
            mediaRecorder = null
            outputFile = null
            null
        }
    }
}
