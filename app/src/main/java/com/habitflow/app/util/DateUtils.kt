package com.habitflow.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object DateUtils {
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun todayIso(): String = LocalDate.now().format(isoFormatter)

    fun parseIso(iso: String): LocalDate =
        runCatching { LocalDate.parse(iso, isoFormatter) }.getOrElse { LocalDate.now() }

    fun toIso(date: LocalDate): String = date.format(isoFormatter)

    fun formatDisplayDate(date: LocalDate = LocalDate.now()): String =
        date.format(displayDateFormatter)

    fun formatShortDate(iso: String): String =
        parseIso(iso).format(shortDateFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(monthYearFormatter)

    fun startOfWeek(date: LocalDate, firstDayOfWeekInt: Int = 1): LocalDate {
        val dow = DayOfWeek.of(firstDayOfWeekInt.coerceIn(1, 7))
        return date.with(TemporalAdjusters.previousOrSame(dow))
    }

    fun weekDates(referenceDate: LocalDate = LocalDate.now(), firstDayOfWeekInt: Int = 1): List<LocalDate> {
        val start = startOfWeek(referenceDate, firstDayOfWeekInt)
        return (0..6).map { start.plusDays(it.toLong()) }
    }

    fun monthDates(yearMonth: YearMonth): List<LocalDate> {
        val length = yearMonth.lengthOfMonth()
        return (1..length).map { yearMonth.atDay(it) }
    }

    fun lastNDates(n: Int, endDate: LocalDate = LocalDate.now()): List<LocalDate> =
        ((n - 1) downTo 0).map { endDate.minusDays(it.toLong()) }

    fun parseSelectedDays(csv: String): Set<Int> {
        if (csv.isBlank()) return setOf(1, 2, 3, 4, 5, 6, 7)
        val parsed = csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return if (parsed.isEmpty()) setOf(1, 2, 3, 4, 5, 6, 7) else parsed
    }

    fun formatSelectedDays(csv: String): String {
        val days = parseSelectedDays(csv)
        if (days.size == 7) return "Every day"
        if (days == setOf(1, 2, 3, 4, 5)) return "Weekdays"
        if (days == setOf(6, 7)) return "Weekends"
        val labels = mapOf(
            1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu",
            5 to "Fri", 6 to "Sat", 7 to "Sun"
        )
        return days.sorted().mapNotNull { labels[it] }.joinToString(", ")
    }

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatHoursDecimal(totalMinutes: Int): String {
        val hours = totalMinutes.coerceAtLeast(0) / 60.0
        return String.format(Locale.US, "%.1fh", hours)
    }

    fun formatTime12Hour(hour: Int, minute: Int): String {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        val period = if (safeH < 12) "AM" else "PM"
        val displayH = when {
            safeH == 0 -> 12
            safeH > 12 -> safeH - 12
            else -> safeH
        }
        return String.format(Locale.US, "%d:%02d %s", displayH, safeM, period)
    }

    fun timeBasedGreeting(now: LocalTime = LocalTime.now()): String {
        return when (now.hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Peaceful night"
        }
    }

    fun dayShortLabel(isoDay: Int): String = when (isoDay) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        7 -> "S"
        else -> ""
    }

    fun dayFullLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> "Monday"
    }
}
