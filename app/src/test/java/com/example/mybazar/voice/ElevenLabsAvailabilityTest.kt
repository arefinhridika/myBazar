package com.example.mybazar.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevenLabsAvailabilityTest {

    private val now = 1_000_000L

    @Test
    fun cacheIsEmptyInitially() {
        val cache = ElevenLabsAvailabilityCache()
        assertNull(cache.get(now))
    }

    @Test
    fun availableEntryExpiresAfterTtl() {
        val cache = ElevenLabsAvailabilityCache(availableTtlMs = 5_000L)
        cache.put(ElevenLabsStatus.AVAILABLE, now)

        val fresh = cache.get(now + 4_999L)
        assertNotNull(fresh)
        assertTrue(fresh!!.isUsable)

        assertNull(cache.get(now + 5_000L))
    }

    @Test
    fun quotaExhaustedEntryKeepsTtlAndStaysUnusable() {
        val cache = ElevenLabsAvailabilityCache(quotaTtlMs = 5_000L)
        cache.put(ElevenLabsStatus.QUOTA_EXHAUSTED, now)

        val cached = cache.get(now + 1_000L)
        assertNotNull(cached)
        assertEquals(ElevenLabsStatus.QUOTA_EXHAUSTED, cached!!.status)
        assertFalse(cached.isUsable)

        assertNull(cache.get(now + 5_000L))
    }

    @Test
    fun keyRejectedEntryLastsLonger() {
        val cache = ElevenLabsAvailabilityCache(keyRejectedTtlMs = 30_000L)
        cache.put(ElevenLabsStatus.KEY_REJECTED, now)

        assertNotNull(cache.get(now + 29_999L))
        assertNull(cache.get(now + 30_000L))
    }

    @Test
    fun unavailableEntryExpiresAfterShortTtl() {
        val cache = ElevenLabsAvailabilityCache(unavailableTtlMs = 1_000L)
        cache.put(ElevenLabsStatus.UNAVAILABLE, now)

        assertNotNull(cache.get(now + 999L))
        assertNull(cache.get(now + 1_000L))
    }

    @Test
    fun invalidateClearsEntry() {
        val cache = ElevenLabsAvailabilityCache()
        cache.put(ElevenLabsStatus.AVAILABLE, now)
        assertNotNull(cache.get(now))

        cache.invalidate()
        assertNull(cache.get(now))
    }

    @Test
    fun newestStatusReplacesOlderOne() {
        val cache = ElevenLabsAvailabilityCache()
        cache.put(ElevenLabsStatus.AVAILABLE, now)
        cache.put(ElevenLabsStatus.QUOTA_EXHAUSTED, now + 100L)

        val cached = cache.get(now + 100L)
        assertEquals(ElevenLabsStatus.QUOTA_EXHAUSTED, cached?.status)
    }
}

class SttFailureClassifierTest {

    private fun http(code: Int) = ElevenLabsScribeClient.HttpException(code, "error $code")

    @Test
    fun unknownThrowableIsTransient() {
        assertEquals(SttFailureKind.TRANSIENT, SttFailureClassifier.classify(null))
        assertEquals(SttFailureKind.TRANSIENT, SttFailureClassifier.classify(IllegalStateException("boom")))
    }

    @Test
    fun authAndPaymentErrorsArePermanent() {
        assertEquals(SttFailureKind.PERMANENT, SttFailureClassifier.classify(http(401)))
        assertEquals(SttFailureKind.PERMANENT, SttFailureClassifier.classify(http(403)))
        assertEquals(SttFailureKind.PERMANENT, SttFailureClassifier.classify(http(402)))
    }

    @Test
    fun otherClientErrorsArePermanent() {
        assertEquals(SttFailureKind.PERMANENT, SttFailureClassifier.classify(http(400)))
        assertEquals(SttFailureKind.PERMANENT, SttFailureClassifier.classify(http(404)))
    }

    @Test
    fun rateLimitAndServerErrorsAreTransient() {
        assertEquals(SttFailureKind.TRANSIENT, SttFailureClassifier.classify(http(429)))
        assertEquals(SttFailureKind.TRANSIENT, SttFailureClassifier.classify(http(500)))
        assertEquals(SttFailureKind.TRANSIENT, SttFailureClassifier.classify(http(503)))
    }

    @Test
    fun permanentStatusMapping() {
        assertEquals(ElevenLabsStatus.KEY_REJECTED, SttFailureClassifier.statusForPermanent(http(401)))
        assertEquals(ElevenLabsStatus.KEY_REJECTED, SttFailureClassifier.statusForPermanent(http(403)))
        assertEquals(ElevenLabsStatus.QUOTA_EXHAUSTED, SttFailureClassifier.statusForPermanent(http(402)))
        assertEquals(ElevenLabsStatus.UNAVAILABLE, SttFailureClassifier.statusForPermanent(http(404)))
        assertEquals(ElevenLabsStatus.UNAVAILABLE, SttFailureClassifier.statusForPermanent(null))
    }
}
