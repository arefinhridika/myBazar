package com.example.mybazar.voice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

object ElevenLabsScribeClient {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun transcribeAudioFile(audioFile: File): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = ElevenLabsConfig.apiKey.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API Key is missing"))
        }

        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext Result.failure(IllegalArgumentException("Audio file does not exist or is empty"))
        }

        try {
            val fileBody = audioFile.asRequestBody("audio/wav".toMediaTypeOrNull())

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", audioFile.name, fileBody)
                .addFormDataPart("model_id", ElevenLabsConfig.MODEL_ID)
                .addFormDataPart("language_code", ElevenLabsConfig.LANGUAGE_CODE)
                .build()

            val request = Request.Builder()
                .url(ElevenLabsConfig.ENDPOINT_URL)
                .addHeader("xi-api-key", apiKey)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        HttpException(response.code, "ElevenLabs API Error: ${response.code} $bodyString")
                    )
                }

                val text = parseResponseJson(bodyString)
                if (!text.isNullOrBlank()) {
                    Result.success(text)
                } else {
                    Result.failure(IllegalStateException("Empty transcription returned from ElevenLabs API"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseResponseJson(jsonString: String): String? {
        return try {
            JSONObject(jsonString)
                .optString("text")
                .trim()
                .takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    class HttpException(
        val code: Int,
        message: String
    ) : Exception(message)
}
