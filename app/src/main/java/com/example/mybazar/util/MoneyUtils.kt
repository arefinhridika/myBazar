package com.example.mybazar.util

import com.example.mybazar.data.AppLanguage
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object MoneyUtils {

    private const val BANGLA_ZERO = '০'

    // SimpleDateFormat is not thread-safe; each thread gets its own.
    private val BN_LOCALE = Locale.forLanguageTag("bn-BD")
    private val DATE_HEADER_FORMAT_BN = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMMM yyyy", BN_LOCALE)
    }
    private val DATE_HEADER_FORMAT_EN = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH)
    }

    fun toBanglaDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            append(if (ch in '0'..'9') BANGLA_ZERO + (ch - '0') else ch)
        }
    }

    fun normalizeBanglaDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            append(if (ch in '০'..'৯') '0' + (ch - '০') else ch)
        }
    }

    private fun localizeDigits(input: String, language: AppLanguage): String =
        if (language == AppLanguage.BENGALI) toBanglaDigits(input) else input

    fun parseTakaToPaise(text: String): Long {
        val cleanText = normalizeBanglaDigits(text).replace(",", "").trim()
        if (cleanText.isBlank()) return 0L
        return try {
            val paise = BigDecimal(cleanText)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (paise > 0L) paise else 0L
        } catch (_: NumberFormatException) {
            0L
        } catch (_: ArithmeticException) {
            0L
        }
    }

    fun doubleTakaToPaise(taka: Double): Long {
        return Math.round(taka * 100.0)
    }

    /** Unformatted value for editable amount fields — no group separators. */
    fun formatPaiseToTakaPlain(paise: Long, language: AppLanguage = AppLanguage.BENGALI): String {
        if (paise <= 0L) return ""
        val taka = paise / 100L
        val paiseRemainder = paise % 100L
        val plain = if (paiseRemainder == 0L) {
            taka.toString()
        } else {
            String.format(Locale.ENGLISH, "%d.%02d", taka, paiseRemainder)
        }
        return localizeDigits(plain, language)
    }

    fun formatAmount(
        paise: Long,
        hideZeroDecimals: Boolean = true,
        language: AppLanguage = AppLanguage.BENGALI
    ): String {
        val sign = if (paise < 0L) "- " else ""
        val (intDigits, decDigits) = formatEnglishParts(paise, hideZeroDecimals)
        return sign + localizeDigits("৳ $intDigits$decDigits", language)
    }

    /** Absolute-value parts; callers render any leading sign themselves. */
    fun formatAmountParts(
        paise: Long,
        hideZeroDecimals: Boolean = true,
        language: AppLanguage = AppLanguage.BENGALI
    ): Pair<String, String> {
        val (intDigits, decDigits) = formatEnglishParts(paise, hideZeroDecimals)
        return localizeDigits("৳ $intDigits", language) to localizeDigits(decDigits, language)
    }

    /** Returns (taka integer digits, ".dd" decimal suffix or "") in English digits. */
    private fun formatEnglishParts(paise: Long, hideZeroDecimals: Boolean): Pair<String, String> {
        val absPaise = abs(paise)
        val intPart = formatIndianStyle(absPaise / 100L)
        val rem = absPaise % 100L
        val decPart = if (rem != 0L || !hideZeroDecimals) {
            String.format(Locale.ENGLISH, ".%02d", rem)
        } else {
            ""
        }
        return intPart to decPart
    }

    private fun formatIndianStyle(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val last3 = s.substring(s.length - 3)
        val rest = s.substring(0, s.length - 3)
        val groups = mutableListOf<String>()
        val firstGroupSize = if (rest.length % 2 == 0) 2 else 1
        groups.add(rest.substring(0, firstGroupSize))
        var i = firstGroupSize
        while (i < rest.length) {
            groups.add(rest.substring(i, i + 2))
            i += 2
        }
        return groups.joinToString(",") + ",$last3"
    }

    fun formatDateHeader(timestamp: Long, language: AppLanguage = AppLanguage.BENGALI): String {
        val nowCal = Calendar.getInstance()
        val itemCal = Calendar.getInstance().apply { timeInMillis = timestamp }

        val isSameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
        val isSameDay = isSameYear && nowCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)

        if (isSameDay) return if (language == AppLanguage.BENGALI) "আজ" else "Today"

        nowCal.add(Calendar.DAY_OF_YEAR, -1)
        val isYesterday = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)

        if (isYesterday) return if (language == AppLanguage.BENGALI) "গতকাল" else "Yesterday"

        return if (language == AppLanguage.BENGALI) {
            toBanglaDigits(DATE_HEADER_FORMAT_BN.get()!!.format(Date(timestamp)))
        } else {
            DATE_HEADER_FORMAT_EN.get()!!.format(Date(timestamp))
        }
    }

    fun formatTime(timestamp: Long, language: AppLanguage = AppLanguage.BENGALI): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute = cal.get(Calendar.MINUTE)

        return if (language == AppLanguage.BENGALI) {
            val period = when (hour24) {
                in 4..11 -> "সকাল"
                in 12..14 -> "দুপুর"
                in 15..17 -> "বিকাল"
                in 18..19 -> "সন্ধ্যা"
                else -> "রাত"
            }
            val timeString = String.format(Locale.ENGLISH, "%d:%02d %s", hour12, minute, period)
            toBanglaDigits(timeString)
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            String.format(Locale.ENGLISH, "%d:%02d %s", hour12, minute, amPm)
        }
    }
}
