package com.example.mybazar.voice

import kotlinx.coroutines.CancellationException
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

    private val availabilityCache = ElevenLabsAvailabilityCache()

    /**
     * True when Scribe should be attempted. Uses a cached result when it is
     * still fresh, otherwise checks /v1/user; transient check failures are not
     * cached so the next recording retries.
     */
    suspend fun ensureAvailable(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (ElevenLabsConfig.apiKey.isBlank()) return false
        availabilityCache.get(nowMs)?.let { return it.isUsable }
        return refresh(nowMs)
    }

    suspend fun refresh(nowMs: Long = System.currentTimeMillis()): Boolean = withContext(Dispatchers.IO) {
        val apiKey = ElevenLabsConfig.apiKey.trim()
        if (apiKey.isBlank()) {
            availabilityCache.put(ElevenLabsStatus.KEY_REJECTED, nowMs)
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
                    availabilityCache.put(statusForHttpCode(response.code), nowMs)
                    return@withContext false
                }
                val body = response.body?.string() ?: ""
                val hasCredit = parseSubscriptionJson(body)
                availabilityCache.put(
                    if (hasCredit) ElevenLabsStatus.AVAILABLE else ElevenLabsStatus.QUOTA_EXHAUSTED,
                    nowMs
                )
                hasCredit
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A network blip must not disable ElevenLabs for the session.
            availabilityCache.invalidate()
            false
        }
    }

    fun markAvailable(nowMs: Long = System.currentTimeMillis()) {
        availabilityCache.put(ElevenLabsStatus.AVAILABLE, nowMs)
    }

    fun markPermanentFailure(
        status: ElevenLabsStatus,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (status == ElevenLabsStatus.AVAILABLE) return
        availabilityCache.put(status, nowMs)
    }

    fun invalidate() {
        availabilityCache.invalidate()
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

    private fun statusForHttpCode(code: Int): ElevenLabsStatus {
        return when (code) {
            401, 403 -> ElevenLabsStatus.KEY_REJECTED
            402 -> ElevenLabsStatus.QUOTA_EXHAUSTED
            else -> ElevenLabsStatus.UNAVAILABLE
        }
    }
}
