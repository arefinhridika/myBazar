package com.example.mybazar.util

import com.example.mybazar.data.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateTimeUtils {

    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    private val BN_LOCALE: Locale = Locale.forLanguageTag("bn-BD")
    private val FULL_DATE_FORMAT_BN = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("d MMMM yyyy", BN_LOCALE)
    }
    private val FULL_DATE_FORMAT_EN = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH)
    }

    /**
     * Material3's DatePicker works with UTC midnight millis, so the local
     * calendar date has to be re-encoded as UTC before handing it over.
     */
    fun toUtcDatePickerMillis(
        timestamp: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val local = Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        return Calendar.getInstance(UTC).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    /** Replaces the calendar date while keeping the local time of day. */
    fun withDate(
        timestamp: Long,
        utcDateMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val picked = Calendar.getInstance(UTC).apply { timeInMillis = utcDateMillis }
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = timestamp
            set(
                picked.get(Calendar.YEAR),
                picked.get(Calendar.MONTH),
                picked.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    /** Replaces the local time of day, dropping seconds and millis. */
    fun withTime(
        timestamp: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatFullDate(
        timestamp: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        language: AppLanguage = AppLanguage.BENGALI
    ): String {
        return if (language == AppLanguage.BENGALI) {
            val format = FULL_DATE_FORMAT_BN.get()!!
            format.timeZone = timeZone
            MoneyUtils.toBanglaDigits(format.format(Date(timestamp)))
        } else {
            val format = FULL_DATE_FORMAT_EN.get()!!
            format.timeZone = timeZone
            format.format(Date(timestamp))
        }
    }
}
