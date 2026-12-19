package com.example.mybazar.voice

import kotlin.math.log10
import kotlin.math.sqrt

class NoiseFloorTracker(private val alpha: Float = 0.02f) {
    private var noiseFloorDb: Float = -60f

    fun update(frame: ShortArray, isSpeech: Boolean): Float {
        val levelDb = calculateDbfs(frame)
        
        if (!isSpeech) {
            noiseFloorDb = alpha * levelDb + (1 - alpha) * noiseFloorDb
        }
        
        return noiseFloorDb
    }

    fun getNoiseFloorDb(): Float = noiseFloorDb

    private fun calculateDbfs(frame: ShortArray): Float {
        if (frame.isEmpty()) return -60f
        var sum = 0.0
        for (sample in frame) {
            val s = sample.toDouble()
            sum += s * s
        }
        val rms = sqrt(sum / frame.size)
        return if (rms > 0) {
            20 * log10(rms / 32768.0).toFloat()
        } else {
            -60f
        }
    }
}
