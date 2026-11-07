package com.example.mybazar.voice

/**
 * Pure Kotlin state machine: no Android imports.
 *
 * Input : one frame decision per call (vadSpeech gated by noise gate).
 * Output: returns true when the session should end (Done or timeout).
 *
 * States: Waiting → Candidate → Speaking → Trailing → Done / Discard
 * Cancel : set externally when the user dismisses the dialog.
 */
class Endpointer(
    private val config: RecorderConfig
) {
    companion object {
        /**
         * Set to true in tests or by the Android layer.
         * In production Android code, VoiceRecorderSession enables this when BuildConfig.DEBUG.
         */
        var debugLogging: Boolean = false
        private const val TAG = "Endpointer"
    }

    private fun log(msg: String) {
        if (debugLogging) println("$TAG: $msg")
    }

    // ── frame timing ─────────────────────────────────────────────────────────
    private val msPerFrame: Double = (config.frameSize * 1000.0) / config.sampleRate

    // Frames needed to confirm speech start (startConfirmMs → frames)
    private val startConfirmFrames: Int =
        (config.speechThresholdMs / msPerFrame).toInt().coerceAtLeast(1)

    // ── internal state ────────────────────────────────────────────────────────
    private sealed class State {
        data object Waiting : State()
        data class Candidate(val consecutiveSpeechFrames: Int) : State()
        data class Speaking(val speechStartFrame: Int) : State()
        data class Trailing(val speechStartFrame: Int, val trailingStartFrame: Int) : State()
        data object Done : State()
        data object Discard : State()
        data object Cancel : State()
    }

    private var state: State = State.Waiting
    private var frameCount: Int = 0

    // ── public API ────────────────────────────────────────────────────────────

    fun reset() {
        state = State.Waiting
        frameCount = 0
        log("reset()")
    }

    /**
     * Feed one frame decision.
     * @return true when the session should end (caller must call stop/finishNaturally).
     */
    fun processFrame(vadSpeech: Boolean, levelDb: Float, noiseFloorDb: Float): Boolean {
        frameCount++
        val f = frameCount  // alias

        // Periodic per-second log
        if (debugLogging && f % 31 == 0) {
            log(
                "frame=$f state=${state::class.simpleName} " +
                "level=${"%.1f".format(levelDb)} noise=${"%.1f".format(noiseFloorDb)} " +
                "speech=$vadSpeech"
            )
        }

        return when (val s = state) {
            // ── Waiting ───────────────────────────────────────────────────────
            is State.Waiting -> {
                if (vadSpeech) {
                    state = State.Candidate(1)
                    log("Waiting → Candidate (frame $f)")
                } else {
                    // Timeout: no speech detected after noSpeechTimeoutMs
                    val elapsedMs = f * msPerFrame
                    if (elapsedMs >= config.noSpeechTimeoutMs) {
                        state = State.Cancel
                        log("Waiting → Cancel (timeout at ${elapsedMs.toInt()} ms)")
                        return true
                    }
                }
                false
            }

            // ── Candidate ────────────────────────────────────────────────────
            is State.Candidate -> {
                if (vadSpeech) {
                    val confirmed = s.consecutiveSpeechFrames + 1
                    if (confirmed >= startConfirmFrames) {
                        state = State.Speaking(f - confirmed) // speech started at the first candidate frame
                        log("Candidate → Speaking (frame $f, confirmed=${confirmed}f)")
                    } else {
                        state = State.Candidate(confirmed)
                    }
                } else {
                    // Allow ONE glitch frame — if none before, stay candidate with a slight penalty
                    // Simple policy: reset to Waiting on any non-speech in candidate
                    state = State.Waiting
                    log("Candidate → Waiting (glitch at frame $f)")
                }
                false
            }

            // ── Speaking ─────────────────────────────────────────────────────
            is State.Speaking -> {
                if (!vadSpeech) {
                    state = State.Trailing(s.speechStartFrame, f)
                    val speechSoFarMs = (f - s.speechStartFrame) * msPerFrame
                    log("Speaking → Trailing (speechSoFar=${speechSoFarMs.toInt()} ms, frame $f)")
                }
                false
            }

            // ── Trailing ─────────────────────────────────────────────────────
            is State.Trailing -> {
                if (vadSpeech) {
                    // Mid-sentence pause — resume Speaking
                    state = State.Speaking(s.speechStartFrame)
                    log("Trailing → Speaking (frame $f)")
                    false
                } else {
                    val trailingElapsedMs = (f - s.trailingStartFrame) * msPerFrame
                    if (trailingElapsedMs >= config.silenceHangoverMs) {
                        val totalSpeechMs = (s.trailingStartFrame - s.speechStartFrame) * msPerFrame
                        if (totalSpeechMs >= config.minSpeechDurationMs) {
                            state = State.Done
                            log("Trailing → Done (speechMs=${totalSpeechMs.toInt()}, trailingMs=${trailingElapsedMs.toInt()}, frame $f)")
                        } else {
                            state = State.Discard
                            log("Trailing → Discard (speechMs=${totalSpeechMs.toInt()} < min=${config.minSpeechDurationMs}, frame $f)")
                        }
                        true
                    } else {
                        false
                    }
                }
            }

            // ── Terminal states ───────────────────────────────────────────────
            is State.Done, is State.Discard, is State.Cancel -> true
        }
    }

    fun getResult(wavFile: java.io.File): RecorderResult {
        val result = when (state) {
            is State.Done    -> {
                // Compute speech duration from frame counts stored in Done path
                // (already logged; use wavFile size as proxy if needed)
                RecorderResult.Speech(wavFile, estimateSpeechMs())
            }
            is State.Discard -> RecorderResult.TooShort
            is State.Cancel  -> RecorderResult.NoSpeech
            else             -> RecorderResult.NoSpeech
        }
        log("getResult: state=${state::class.simpleName} → $result")
        return result
    }

    fun cancel() {
        // Only override if we haven't already reached a terminal speech result
        if (state !is State.Done) {
            state = State.Cancel
        }
        log("cancel() called, final state=${state::class.simpleName}")
    }

    /**
     * Ends the session from outside the normal hangover path (e.g. max duration).
     * Resolves to Done when enough speech was captured, otherwise Discard.
     */
    fun forceFinish(): Boolean {
        when (val s = state) {
            is State.Speaking -> {
                val speechMs = (frameCount - s.speechStartFrame) * msPerFrame
                state = if (speechMs >= config.minSpeechDurationMs) State.Done else State.Discard
            }
            is State.Trailing -> {
                val speechMs = (s.trailingStartFrame - s.speechStartFrame) * msPerFrame
                state = if (speechMs >= config.minSpeechDurationMs) State.Done else State.Discard
            }
            is State.Candidate -> state = State.Discard
            is State.Waiting -> state = State.Cancel
            is State.Done, is State.Discard, is State.Cancel -> {}
        }
        log("forceFinish() → ${state::class.simpleName}")
        return true
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private fun estimateSpeechMs(): Long {
        // At the point getResult() is called we're in Done state.
        // The trailing state logged the correct speechMs; reconstruct from frameCount
        // as a reasonable upper bound (actual speech is stored via Trailing.speechStartFrame
        // but we've transitioned to Done). Use total elapsed as a safe fallback.
        return (frameCount * msPerFrame).toLong()
    }
}
