package com.example.mybazar.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object MoneyUtils {

    var USE_BANGLA_DIGITS: Boolean = true

    private val englishToBanglaDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    private val banglaToEnglishDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    // Cached locale and formatter — SimpleDateFormat is not thread-safe; each thread gets its own.
    private val BN_LOCALE = Locale.forLanguageTag("bn-BD")
    private val DATE_HEADER_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMMM yyyy", BN_LOCALE)
    }

    fun toBanglaDigits(input: String): String {
        if (!USE_BANGLA_DIGITS) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(englishToBanglaDigits[ch] ?: ch)
        }
        return sb.toString()
    }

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
        val (intDigits, decDigits) = formatEnglishParts(paise, hideZeroDecimals = true)
        return toBanglaDigits(intDigits + decDigits)
    }

    fun formatAmount(paise: Long, hideZeroDecimals: Boolean = true): String {
        val (intDigits, decDigits) = formatEnglishParts(paise, hideZeroDecimals)
        return toBanglaDigits("৳ $intDigits$decDigits")
    }

    fun formatAmountParts(paise: Long, hideZeroDecimals: Boolean = true): Pair<String, String> {
        val (intDigits, decDigits) = formatEnglishParts(paise, hideZeroDecimals)
        return toBanglaDigits("৳ $intDigits") to toBanglaDigits(decDigits)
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
        // Build groups in forward order (O(n)) then join — avoids repeated insert(0, …) which is O(n²)
        val groups = mutableListOf<String>()
        var i = 0
        // First group may be 1 or 2 digits (rest.length % 2 == 0 → 2, else → 1)
        val firstGroupSize = if (rest.length % 2 == 0) 2 else 1
        groups.add(rest.substring(0, firstGroupSize))
        i = firstGroupSize
        while (i < rest.length) {
            groups.add(rest.substring(i, i + 2))
            i += 2
        }
        return groups.joinToString(",") + ",$last3"
    }

    fun formatPaiseToCurrency(paise: Long): String {
        return formatAmount(paise, hideZeroDecimals = true)
    }

    fun formatDateHeader(timestamp: Long): String {
        val nowCal = Calendar.getInstance()
        val itemCal = Calendar.getInstance().apply { timeInMillis = timestamp }

        val isSameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
        val isSameDay = isSameYear && nowCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)

        if (isSameDay) return "আজ"

        nowCal.add(Calendar.DAY_OF_YEAR, -1)
        val isYesterday = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)

        if (isYesterday) return "গতকাল"

        return toBanglaDigits(DATE_HEADER_FORMAT.get()!!.format(Date(timestamp)))
    }

    fun formatTime(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute = cal.get(Calendar.MINUTE)

        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }

        // Build with English digits then convert once — avoids mixed-script intermediate strings
        val timeString = String.format(Locale.ENGLISH, "%d:%02d %s", hour12, minute, period)
        return toBanglaDigits(timeString)
    }
}
