package com.example.mybazar.util

import com.example.mybazar.data.AppLanguage
import java.util.Calendar

data class YearMonth(val year: Int, val month: Int) : Comparable<YearMonth> { // month 1 to 12

    fun previous(): YearMonth {
        return if (month == 1) YearMonth(year - 1, 12) else YearMonth(year, month - 1)
    }

    override fun compareTo(other: YearMonth): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }

    val displayName: String
        get() = displayNameFor(AppLanguage.BENGALI)

    fun displayNameFor(language: AppLanguage): String {
        return if (language == AppLanguage.BENGALI) {
            val monthName = if (month in 1..12) BANGLA_MONTHS[month - 1] else ""
            MoneyUtils.toBanglaDigits("$monthName $year")
        } else {
            val monthName = if (month in 1..12) ENGLISH_MONTHS[month - 1] else ""
            "$monthName $year"
        }
    }

    fun shortLabel(language: AppLanguage): String {
        return if (language == AppLanguage.BENGALI) {
            if (month in 1..12) BANGLA_SHORT_MONTHS[month - 1] else ""
        } else {
            if (month in 1..12) ENGLISH_SHORT_MONTHS[month - 1] else ""
        }
    }

    val startTimestamp: Long
        get() {
            val cal = Calendar.getInstance().apply {
                clear()
                set(year, month - 1, 1, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

    val endTimestamp: Long
        get() {
            val cal = Calendar.getInstance().apply {
                clear()
                set(year, month - 1, 1, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, 1)
            }
            return cal.timeInMillis
        }

    companion object {
        private val BANGLA_MONTHS = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        private val ENGLISH_MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        private val BANGLA_SHORT_MONTHS = listOf(
            "জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন",
            "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
        )
        private val ENGLISH_SHORT_MONTHS = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        fun current(): YearMonth {
            val cal = Calendar.getInstance()
            return YearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }

        /** Converts a Unix-millisecond timestamp to [YearMonth], or null for null/zero timestamps. */
        fun fromTimestamp(timestamp: Long?): YearMonth? {
            if (timestamp == null || timestamp <= 0L) return null
            val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
            return YearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }
    }
}
