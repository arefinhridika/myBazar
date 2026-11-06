package com.example.mybazar.util

import java.util.Calendar

data class YearMonth(val year: Int, val month: Int) : Comparable<YearMonth> { // month 1 to 12

    fun next(): YearMonth {
        return if (month == 12) YearMonth(year + 1, 1) else YearMonth(year, month + 1)
    }

    fun previous(): YearMonth {
        return if (month == 1) YearMonth(year - 1, 12) else YearMonth(year, month - 1)
    }

    override fun compareTo(other: YearMonth): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }

    val displayName: String
        get() {
            val monthName = if (month in 1..12) BANGLA_MONTHS[month - 1] else ""
            return MoneyUtils.toBanglaDigits("$monthName $year")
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
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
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

        /** Distinct months present in [timestamps], newest first. */
        fun monthsFromTimestamps(timestamps: List<Long>): List<YearMonth> {
            return timestamps.mapNotNull { fromTimestamp(it) }.distinct().sortedDescending()
        }
    }
}
