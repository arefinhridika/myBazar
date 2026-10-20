package com.example.mybazar.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class PauseTolerantSpeechCapture(
    context: Context,
    private val onFinalResults: (List<String>) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val speechContext = context
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var lastPartial: List<String> = emptyList()
    private var delivered = false
    private var listening = false

    private val silenceStop = Runnable {
        if (listening) {
            runCatching { recognizer?.stopListening() }
        }
    }

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun start(prompt: String) {
        stopInternal(destroy = true)
        delivered = false
        lastPartial = emptyList()
        if (!isAvailable()) {
            onError("ভয়েস সার্চ অ্যাপ পাওয়া যায়নি। হাতে যোগ করুন।")
            return
        }

        val speech = SpeechRecognizer.createSpeechRecognizer(speechContext)
        recognizer = speech
        speech.setRecognitionListener(listener)
        listening = true
        onListeningChanged(true)
        speech.startListening(recognitionIntent(prompt))
        handler.postDelayed(silenceStop, MAX_UTTERANCE_MS)
    }

    fun cancel() {
        stopInternal(destroy = true)
    }

    private fun recognitionIntent(prompt: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 8_000L)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                SILENCE_MS
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                SILENCE_MS
            )
        }
    }

    private fun restartSilenceTimer() {
        handler.removeCallbacks(silenceStop)
        handler.postDelayed(silenceStop, SILENCE_MS)
    }

    private fun deliver(results: List<String>) {
        if (delivered) return
        delivered = true
        stopInternal(destroy = true)
        val cleaned = results.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            onError("কোন কণ্ঠস্বর পাওয়া যায়নি (No voice recognized)")
        } else {
            onFinalResults(cleaned)
        }
    }

    private fun stopInternal(destroy: Boolean) {
        handler.removeCallbacks(silenceStop)
        if (listening) {
            listening = false
            onListeningChanged(false)
        }
        val speech = recognizer
        if (speech != null) {
            runCatching { speech.stopListening() }
            runCatching { speech.cancel() }
            if (destroy) {
                runCatching { speech.destroy() }
                recognizer = null
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() {
            restartSilenceTimer()
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (delivered) return
            if (lastPartial.isNotEmpty()) {
                deliver(lastPartial)
                return
            }
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "কোন কণ্ঠস্বর পাওয়া যায়নি (No voice recognized)"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "মাইক্রোফোনের অনুমতি প্রয়োজন"
                else -> "ভয়েস চেনা যায়নি, আবার চেষ্টা করুন"
            }
            stopInternal(destroy = true)
            onError(message)
        }

        override fun onResults(results: Bundle?) {
            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.toList()
                .orEmpty()
            deliver(if (matches.isNotEmpty()) matches else lastPartial)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.toList()
                .orEmpty()
            if (matches.any { it.isNotBlank() }) {
                lastPartial = matches
                restartSilenceTimer()
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        const val SILENCE_MS = 4_000L
        private const val MAX_UTTERANCE_MS = 25_000L
    }
}
