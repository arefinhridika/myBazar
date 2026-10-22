package com.example.mybazar.voice

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ElevenLabsUserClient {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    var isAvailable: Boolean = false
        private set

    fun disableForSession() {
        isAvailable = false
    }

    suspend fun checkCredits(): Boolean = withContext(Dispatchers.IO) {
        val apiKey = ElevenLabsConfig.apiKey.trim()
        if (apiKey.isBlank()) {
            isAvailable = false
            return@withContext false
        }

        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/user")
                .addHeader("xi-api-key", apiKey)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    isAvailable = false
                    return@withContext false
                }
                val body = response.body?.string() ?: ""
                val hasCredit = parseSubscriptionJson(body)
                isAvailable = hasCredit
                hasCredit
            }
        } catch (_: Exception) {
            isAvailable = false
            false
        }
    }

    fun parseSubscriptionJson(jsonString: String): Boolean {
        return try {
            val json = JSONObject(jsonString)
            val sub = json.optJSONObject("subscription") ?: return false
            val count = sub.optLong("character_count", 0L)
            val limit = sub.optLong("character_limit", 0L)
            count < limit
        } catch (_: Exception) {
            val countMatch = Regex(""""character_count"\s*:\s*(\d+)""").find(jsonString)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val limitMatch = Regex(""""character_limit"\s*:\s*(\d+)""").find(jsonString)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            limitMatch > 0 && countMatch < limitMatch
        }
    }
}
