package com.example.mybazar.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

object MoneyUtils {

    private val banglaToEnglishDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    fun normalizeBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) sb.append(banglaToEnglishDigits[ch] ?: ch)
        return sb.toString()
    }

    fun parseTakaToPaise(text: String): Long {
        val cleanText = normalizeBanglaDigits(text).replace(",", "").trim()
        if (cleanText.isBlank()) return 0L
        return try {
            BigDecimal(cleanText)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .toLong()
        } catch (_: NumberFormatException) {
            0L
        }
    }

    fun doubleTakaToPaise(taka: Double): Long {
        return Math.round(taka * 100.0)
    }

    fun formatPaiseToTakaPlain(paise: Long): String {
        if (paise <= 0L) return ""
        val taka = paise / 100.0
        return if (paise % 100L == 0L) {
            String.format(Locale.US, "%.0f", taka)
        } else {
            String.format(Locale.US, "%.2f", taka)
        }
    }

    fun formatPaiseToCurrency(paise: Long): String {
        val taka = paise / 100.0
        val formatter = NumberFormat.getNumberInstance(Locale.US) as DecimalFormat
        formatter.applyPattern("#,##0.00")
        return "৳ " + formatter.format(taka)
    }
}
