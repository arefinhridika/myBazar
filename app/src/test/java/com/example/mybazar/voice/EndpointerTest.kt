package com.example.mybazar.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Pure-JVM tests for Endpointer state machine.
 * Frame size = 512 samples @ 16 kHz → 32 ms/frame.
 *
 * Config used here:
 *   speechThresholdMs = 160  → startConfirmFrames = 5
 *   silenceHangoverMs = 800  → 25 trailing frames to trigger (trailingStart frame + 25)
 *   minSpeechDurationMs = 300
 *
 * Trailing timing: the first silence frame transitions Speaking→Trailing with elapsed=0.
 * The hangover fires when elapsed = (currentFrame - trailingStartFrame) * 32 >= 800,
 * i.e. 25 frames after trailingStartFrame. So feedSilence(25) + 1 processFrame is needed.
 */
class EndpointerTest {

    private lateinit var endpointer: Endpointer
    private lateinit var config: RecorderConfig

    @Before
    fun setup() {
        config = RecorderConfig(
            sampleRate = 16000,
            frameSize = 512,
            speechThresholdMs = 160,   // 5 frames to confirm start
            silenceHangoverMs = 800,   // 25 trailing frames to end
            minSpeechDurationMs = 300, // ~10 frames minimum speech
            gateMarginDb = 10f,
            noSpeechTimeoutMs = 7000
        )
        endpointer = Endpointer(config)
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private fun feedSpeech(n: Int): Boolean {
        repeat(n) {
            if (endpointer.processFrame(true, -20f, -40f)) return true
        }
        return false
    }

    private fun feedSilence(n: Int): Boolean {
        repeat(n) {
            if (endpointer.processFrame(false, -50f, -40f)) return true
        }
        return false
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    @Test
    fun testShortPhraseDetection() {
        endpointer.reset()

        // 30 speech frames: frames 1-4 confirm candidate, frame 5 enters Speaking
        assertFalse("Should not end during speech", feedSpeech(30))

        // 25 silence frames: frame 31 = Trailing(trailingStart=31, elapsed=0ms),
        // frame 55 = elapsed 24*32=768ms — still below 800ms threshold
        assertFalse("Should not end before hangover", feedSilence(25))

        // Frame 56: elapsed = 25*32 = 800ms >= 800ms → Done
        assertTrue("Should end after hangover", endpointer.processFrame(false, -50f, -40f))
        assertTrue("Result should be Speech", endpointer.getResult(File("")) is RecorderResult.Speech)
    }

    @Test
    fun testMidSentencePause() {
        endpointer.reset()

        // First confirmed speech segment (5 frames to confirm, then 15 more)
        assertFalse(feedSpeech(20))

        // Short pause: 10 frames = 320 ms, well below the 800 ms hangover
        assertFalse("Should not end on short mid-sentence pause", feedSilence(10))

        // Resume speech — Trailing → Speaking
        assertFalse(feedSpeech(20))

        // Final silence: 25 frames before the triggering frame
        assertFalse("Should not end before full hangover", feedSilence(25))

        // This frame crosses 800 ms → Done
        assertTrue("Should end after final hangover", endpointer.processFrame(false, -50f, -40f))
        assertTrue("Result should be Speech", endpointer.getResult(File("")) is RecorderResult.Speech)
    }

    @Test
    fun testNoiseOnlyRejection() {
        endpointer.reset()

        // No speech at all
        assertFalse("Should not end on noise only", feedSilence(50))

        endpointer.cancel()
        assertTrue("Result should be NoSpeech", endpointer.getResult(File("")) is RecorderResult.NoSpeech)
    }

    @Test
    fun testTooShortBlipRejection() {
        endpointer.reset()

        // 5 frames = 160 ms of confirmed speech (exactly startConfirmFrames → enters Speaking)
        // speechStartFrame = 0, trailingStartFrame will be 6
        assertFalse(feedSpeech(5))

        // 25 silence frames: Trailing starts at frame 6, frame 30 has elapsed=768ms < 800ms
        assertFalse("Should not end before hangover", feedSilence(25))

        // Frame 31: elapsed = 25*32 = 800ms → triggers, totalSpeechMs=(6-0)*32=192ms < 300ms → Discard
        assertTrue("Should end after hangover", endpointer.processFrame(false, -50f, -40f))
        assertTrue(
            "Result should be TooShort (192ms < 300ms min)",
            endpointer.getResult(File("")) is RecorderResult.TooShort
        )
    }

    @Test
    fun testGateBlocksDistantNoise() {
        endpointer.reset()

        // Gate already applied before Endpointer in VoiceRecorderSession.
        // Pass vadSpeech=false simulating gated-out frames — endpointer stays in Waiting.
        repeat(50) {
            assertFalse(endpointer.processFrame(false, -38f, -35f))
        }

        endpointer.cancel()
        assertTrue(
            "Gate-blocked noise should yield NoSpeech",
            endpointer.getResult(File("")) is RecorderResult.NoSpeech
        )
    }

    @Test
    fun testCandidateGlitchResetsToWaiting() {
        endpointer.reset()

        // 3 speech frames — not enough to confirm (need 5)
        assertFalse(feedSpeech(3))

        // One silence frame: Candidate → Waiting
        assertFalse("Glitch should reset to Waiting", endpointer.processFrame(false, -50f, -40f))

        // Feed 15 speech frames to confirm and accumulate enough speech duration.
        // startConfirmFrames=5 → Speaking(speechStartFrame=4).
        // 15 frames total → trailingStart will be at frame 5+15+4=24 (approx),
        // giving totalSpeechMs = (trailingStart-4)*32 ≥ 300ms.
        assertFalse(feedSpeech(15))

        // 25 silence frames before the triggering frame (first silence transitions to Trailing with elapsed=0ms)
        assertFalse("Should not end before full hangover", feedSilence(25))

        // Triggering frame: elapsed = 25*32 = 800ms ≥ 800ms → Done
        assertTrue("Should end after full confirm + hangover", endpointer.processFrame(false, -50f, -40f))
        assertTrue("Result should be Speech", endpointer.getResult(File("")) is RecorderResult.Speech)
    }

    @Test
    fun testResetClearsState() {
        endpointer.reset()
        assertFalse(feedSpeech(10))

        endpointer.reset()

        assertFalse(feedSilence(30))
        endpointer.cancel()
        assertTrue("Should be NoSpeech after reset", endpointer.getResult(File("")) is RecorderResult.NoSpeech)
    }

    @Test
    fun testNoSpeechTimeoutFiresCancel() {
        // noSpeechTimeoutMs=320 → 10 frames (10 * 32ms = 320ms)
        val fastTimeoutConfig = config.copy(noSpeechTimeoutMs = 320)
        val ep = Endpointer(fastTimeoutConfig)
        ep.reset()

        // 9 silence frames: elapsedMs = 9*32 = 288ms < 320ms
        repeat(9) {
            assertFalse("Should not timeout before 320ms", ep.processFrame(false, -50f, -40f))
        }

        // Frame 10: elapsedMs = 10*32 = 320ms >= 320ms → Cancel
        assertTrue("Should auto-cancel on noSpeechTimeout", ep.processFrame(false, -50f, -40f))
        assertTrue("Result should be NoSpeech", ep.getResult(File("")) is RecorderResult.NoSpeech)
    }

    @Test
    fun testForceFinishWithEnoughSpeechYieldsSpeech() {
        endpointer.reset()

        // 15 frames → Speaking(speechStart=0), 480ms captured
        assertFalse(feedSpeech(15))

        assertTrue(endpointer.forceFinish())
        assertTrue(
            "Enough speech should survive max-duration cutoff",
            endpointer.getResult(File("")) is RecorderResult.Speech
        )
    }

    @Test
    fun testForceFinishWithShortSpeechYieldsTooShort() {
        endpointer.reset()

        // 5 frames → exactly confirms speech start, 160ms < 300ms minimum
        assertFalse(feedSpeech(5))

        assertTrue(endpointer.forceFinish())
        assertTrue(
            "Speech below minimum should be discarded",
            endpointer.getResult(File("")) is RecorderResult.TooShort
        )
    }

    @Test
    fun testForceFinishInTrailingKeepsConfirmedSpeech() {
        endpointer.reset()

        assertFalse(feedSpeech(20))
        assertFalse(feedSilence(3)) // Speaking → Trailing

        assertTrue(endpointer.forceFinish())
        assertTrue(
            "Trailing speech segment should count as speech",
            endpointer.getResult(File("")) is RecorderResult.Speech
        )
    }

    @Test
    fun testForceFinishInCandidateDiscards() {
        endpointer.reset()

        assertFalse(feedSpeech(3)) // Not yet confirmed

        assertTrue(endpointer.forceFinish())
        assertTrue(
            "Unconfirmed candidate should be discarded",
            endpointer.getResult(File("")) is RecorderResult.TooShort
        )
    }

    @Test
    fun testForceFinishWhileWaitingCancels() {
        endpointer.reset()

        assertTrue(endpointer.forceFinish())
        assertTrue(
            "Waiting session has no speech",
            endpointer.getResult(File("")) is RecorderResult.NoSpeech
        )
    }
}
