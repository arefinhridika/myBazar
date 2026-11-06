package com.example.mybazar

import com.example.mybazar.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateTimeUtilsTest {

    private val dhaka: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millis(
        timeZone: TimeZone,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int
    ): Long = Calendar.getInstance(timeZone).apply {
        clear()
        set(year, month, day, hour, minute, 0)
    }.timeInMillis

    private fun calendarOf(timestamp: Long, timeZone: TimeZone): Calendar =
        Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }

    @Test
    fun `date picker millis use local calendar date`() {
        val timestamp = millis(dhaka, 2026, Calendar.NOVEMBER, 7, 23, 30)

        val utcDate = calendarOf(DateTimeUtils.toUtcDatePickerMillis(timestamp, dhaka), utc)

        assertEquals(2026, utcDate.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, utcDate.get(Calendar.MONTH))
        assertEquals(7, utcDate.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, utcDate.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `date picker millis use local date in negative offset zone`() {
        val newYork = TimeZone.getTimeZone("America/New_York")
        val timestamp = millis(newYork, 2026, Calendar.NOVEMBER, 7, 23, 30)

        val utcDate = calendarOf(DateTimeUtils.toUtcDatePickerMillis(timestamp, newYork), utc)

        assertEquals(Calendar.NOVEMBER, utcDate.get(Calendar.MONTH))
        assertEquals(7, utcDate.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `withDate keeps local time of day`() {
        val original = millis(dhaka, 2026, Calendar.NOVEMBER, 7, 23, 30)
        val picked = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.OCTOBER, 15)
        }.timeInMillis

        val result = calendarOf(DateTimeUtils.withDate(original, picked, dhaka), dhaka)

        assertEquals(2026, result.get(Calendar.YEAR))
        assertEquals(Calendar.OCTOBER, result.get(Calendar.MONTH))
        assertEquals(15, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, result.get(Calendar.MINUTE))
    }

    @Test
    fun `withTime replaces time and clears seconds`() {
        val original = millis(dhaka, 2026, Calendar.NOVEMBER, 7, 23, 30)

        val result = calendarOf(DateTimeUtils.withTime(original, 4, 5, dhaka), dhaka)

        assertEquals(2026, result.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, result.get(Calendar.MONTH))
        assertEquals(7, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(4, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(5, result.get(Calendar.MINUTE))
        assertEquals(0, result.get(Calendar.SECOND))
        assertEquals(0, result.get(Calendar.MILLISECOND))
    }

    @Test
    fun `unchanged date picker selection preserves timestamp`() {
        val original = millis(dhaka, 2026, Calendar.MARCH, 31, 18, 45)
        val pickerMillis = DateTimeUtils.toUtcDatePickerMillis(original, dhaka)

        val restored = DateTimeUtils.withDate(original, pickerMillis, dhaka)

        assertEquals(original, restored)
    }

    @Test
    fun `formatFullDate uses Bengali digits`() {
        val timestamp = millis(dhaka, 2026, Calendar.NOVEMBER, 7, 10, 0)

        val text = DateTimeUtils.formatFullDate(timestamp, dhaka)

        assertTrue(text.contains("৭"))
        assertTrue(text.contains("২০২৬"))
    }
}
