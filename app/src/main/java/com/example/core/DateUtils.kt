package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {

    private val shortDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val dayMonthFormat = SimpleDateFormat("dd MMM", Locale.ENGLISH)
    private val monthYearFormat = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
    private val yearFormat = SimpleDateFormat("yyyy", Locale.ENGLISH)
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH)

    fun formatShortDate(millis: Long): String = synchronized(shortDateFormat) {
        shortDateFormat.format(Date(millis))
    }

    fun formatDayMonth(millis: Long): String = synchronized(dayMonthFormat) {
        dayMonthFormat.format(Date(millis))
    }

    fun formatMonthYear(millis: Long): String = synchronized(monthYearFormat) {
        monthYearFormat.format(Date(millis))
    }

    fun formatYear(millis: Long): String = synchronized(yearFormat) {
        yearFormat.format(Date(millis))
    }

    fun formatIsoDate(millis: Long): String = synchronized(isoDateFormat) {
        isoDateFormat.format(Date(millis))
    }

    fun formatFileStamp(millis: Long = System.currentTimeMillis()): String = synchronized(fileStampFormat) {
        fileStampFormat.format(Date(millis))
    }

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        return cal.timeInMillis
    }

    fun startOfYear(year: Int): Long = startOfMonth(year, Calendar.JANUARY)

    fun endOfYear(year: Int): Long = endOfMonth(year, Calendar.DECEMBER)

    fun addMonthsWithDueDay(startMillis: Long, monthsToAdd: Int, dueDayOfMonth: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthsToAdd)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dueDayOfMonth.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun shiftDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun shiftMonths(millis: Long, months: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.MONTH, months)
        }
        return cal.timeInMillis
    }

    fun shiftYears(millis: Long, years: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.YEAR, years)
        }
        return cal.timeInMillis
    }

    fun yearOf(millis: Long): Int = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.YEAR)
    fun monthOf(millis: Long): Int = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.MONTH)
}
