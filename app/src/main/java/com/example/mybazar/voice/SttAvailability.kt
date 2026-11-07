package com.example.mybazar.voice

import java.util.concurrent.atomic.AtomicReference

enum class SttFailureKind {
    PERMANENT,
    TRANSIENT
}

enum class ElevenLabsStatus {
    AVAILABLE,
    QUOTA_EXHAUSTED,
    KEY_REJECTED,
    UNAVAILABLE
}

data class ElevenLabsAvailability(
    val status: ElevenLabsStatus,
    val checkedAtMs: Long
) {
    val isUsable: Boolean get() = status == ElevenLabsStatus.AVAILABLE
}

/** Short-lived availability cache so every tap does not cost a /user request. */
class ElevenLabsAvailabilityCache(
    private val availableTtlMs: Long = 5 * 60_000L,
    private val quotaTtlMs: Long = 5 * 60_000L,
    private val keyRejectedTtlMs: Long = 30 * 60_000L,
    private val unavailableTtlMs: Long = 60_000L
) {
    private val state = AtomicReference<ElevenLabsAvailability?>(null)

    fun get(nowMs: Long): ElevenLabsAvailability? {
        val current = state.get() ?: return null
        val ttl = when (current.status) {
            ElevenLabsStatus.AVAILABLE -> availableTtlMs
            ElevenLabsStatus.QUOTA_EXHAUSTED -> quotaTtlMs
            ElevenLabsStatus.KEY_REJECTED -> keyRejectedTtlMs
            ElevenLabsStatus.UNAVAILABLE -> unavailableTtlMs
        }
        return if (nowMs - current.checkedAtMs >= ttl) null else current
    }

    fun put(status: ElevenLabsStatus, nowMs: Long) {
        state.set(ElevenLabsAvailability(status, nowMs))
    }

    fun invalidate() {
        state.set(null)
    }
}

object SttFailureClassifier {

    fun classify(throwable: Throwable?): SttFailureKind {
        val code = (throwable as? ElevenLabsScribeClient.HttpException)?.code
            ?: return SttFailureKind.TRANSIENT
        return when {
            code == 401 || code == 403 || code == 402 -> SttFailureKind.PERMANENT
            code in 400..499 && code != 429 -> SttFailureKind.PERMANENT
            else -> SttFailureKind.TRANSIENT
        }
    }

    fun statusForPermanent(throwable: Throwable?): ElevenLabsStatus {
        return when ((throwable as? ElevenLabsScribeClient.HttpException)?.code) {
            401, 403 -> ElevenLabsStatus.KEY_REJECTED
            402 -> ElevenLabsStatus.QUOTA_EXHAUSTED
            else -> ElevenLabsStatus.UNAVAILABLE
        }
    }
}
