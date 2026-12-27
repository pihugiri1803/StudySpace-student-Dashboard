package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API 24-compatible date & time utilities using epoch days (days since 1970-01-01 local date)
 * so we never rely on java.time desugaring on older Android versions.
 */
object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Int {
        val cal = Calendar.getInstance()
        return dateToEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Int {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (utc.timeInMillis / MILLIS_PER_DAY).toInt()
    }

    fun epochDayToCalendar(epochDay: Int): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay.toLong() * MILLIS_PER_DAY
        }
    }

    fun mondayOfWeek(epochDay: Int): Int {
        val cal = epochDayToCalendar(epochDay)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 ... Sat=7
        val diffFromMonday = when (dayOfWeek) {
            Calendar.SUNDAY -> 6
            else -> dayOfWeek - Calendar.MONDAY
        }
        return epochDay - diffFromMonday
    }

    fun weekDaysStartingMonday(referenceEpochDay: Int): List<Int> {
        val monday = mondayOfWeek(referenceEpochDay)
        return (0..6).map { monday + it }
    }

    fun formatShortDate(epochDay: Int): String {
        val cal = epochDayToCalendar(epochDay)
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatFullDate(epochDay: Int): String {
        val cal = epochDayToCalendar(epochDay)
        val fmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatDayLabel(epochDay: Int): String {
        val cal = epochDayToCalendar(epochDay)
        val fmt = SimpleDateFormat("EEE", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatDayNumber(epochDay: Int): String {
        return epochDayToCalendar(epochDay).get(Calendar.DAY_OF_MONTH).toString()
    }

    fun formatMonthYear(epochDay: Int): String {
        val cal = epochDayToCalendar(epochDay)
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatWeekRange(mondayEpochDay: Int): String {
        val sundayEpochDay = mondayEpochDay + 6
        val start = formatShortDate(mondayEpochDay)
        val end = formatShortDate(sundayEpochDay)
        val year = epochDayToCalendar(sundayEpochDay).get(Calendar.YEAR)
        return "$start – $end, $year"
    }

    fun formatRelativeDue(epochDay: Int): String {
        val today = todayEpochDay()
        return when (epochDay - today) {
            0 -> "Today"
            1 -> "Tomorrow"
            -1 -> "Yesterday"
            in 2..6 -> "In ${epochDay - today}d (${formatShortDate(epochDay)})"
            in -30..-2 -> "${today - epochDay}d overdue"
            else -> formatShortDate(epochDay)
        }
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val min = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, min, amPm)
    }

    fun formatCurrentClock(): String {
        val fmt = SimpleDateFormat("EEEE, MMM d  •  h:mm a", Locale.getDefault())
        return fmt.format(Date())
    }

    fun greetingPrefix(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night focus"
        }
    }

    fun formatHours(hours: Double): String {
        return if (hours % 1.0 == 0.0) {
            String.format(Locale.getDefault(), "%.0fh", hours)
        } else {
            String.format(Locale.getDefault(), "%.1fh", hours)
        }
    }
}
