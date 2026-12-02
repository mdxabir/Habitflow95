package com.habitflow.app.util

import com.habitflow.app.data.local.entity.BookStatus
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HabitFrequency
import com.habitflow.app.data.local.entity.HabitLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.SalahStatus
import com.habitflow.app.data.local.entity.TESRecordEntity
import java.time.LocalDate
import java.time.YearMonth

data class HabitStats(
    val habit: HabitEntity,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val longestStreak: Int,
    val weeklyConsistencyPercent: Int,
    val monthlyConsistencyPercent: Int,
    val totalCompletions: Int
)

data class TESAnalytics(
    val todayMinutes: Int,
    val weeklyMinutes: Int,
    val monthlyMinutes: Int,
    val lifetimeMinutes: Int,
    val subjectMinutes: List<Pair<String, Int>>
)

data class OBSCategorySummary(
    val totalBooks: Int,
    val inProgressBooks: Int,
    val completedBooks: Int,
    val totalPagesRead: Int
)

data class OBSAnalytics(
    val totalBooks: Int,
    val inProgressBooks: Int,
    val completedBooks: Int,
    val totalPagesRead: Int,
    val slySummary: OBSCategorySummary,
    val etcSummary: OBSCategorySummary
)

data class CountAnalytics(
    val todayCount: Int,
    val weeklyCount: Int,
    val monthlyCount: Int,
    val lifetimeCount: Int
)

data class SalahAnalytics(
    val totalJamaat: Int,
    val totalAlone: Int,
    val totalQaza: Int,
    val totalMissed: Int,
    val todayRecordedCount: Int,
    val dailyPerformancePercent: Int,
    val weeklyPerformancePercent: Int,
    val monthlyPerformancePercent: Int
)

object AnalyticsCalculator {

    fun isHabitScheduledForDate(habit: HabitEntity, date: LocalDate): Boolean {
        val start = DateUtils.parseIso(habit.startDate)
        if (date.isBefore(start)) return false
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SELECTED_DAYS -> {
                val allowed = DateUtils.parseSelectedDays(habit.selectedDays)
                date.dayOfWeek.value in allowed
            }
            HabitFrequency.WEEKLY -> true
            else -> true
        }
    }

    fun calculateHabitStats(
        habit: HabitEntity,
        allLogsForHabit: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): HabitStats {
        val completedDates = allLogsForHabit
            .filter { it.completed }
            .map { DateUtils.parseIso(it.date) }
            .toSet()

        val isCompletedToday = today in completedDates

        // Current streak
        var currentStreak = 0
        var cursor = today
        val start = DateUtils.parseIso(habit.startDate)
        // If today isn't completed yet, allow counting streak up to yesterday
        if (!isCompletedToday) {
            cursor = today.minusDays(1)
        }
        var safety = 0
        while (!cursor.isBefore(start) && safety < 1095) {
            safety++
            if (isHabitScheduledForDate(habit, cursor)) {
                if (cursor in completedDates) {
                    currentStreak++
                } else {
                    break
                }
            }
            cursor = cursor.minusDays(1)
        }

        // Longest streak
        var longestStreak = 0
        if (completedDates.isNotEmpty()) {
            val minDate = minOf(start, completedDates.min())
            var scan = minDate
            var running = 0
            while (!scan.isAfter(today)) {
                if (isHabitScheduledForDate(habit, scan)) {
                    if (scan in completedDates) {
                        running++
                        if (running > longestStreak) longestStreak = running
                    } else {
                        running = 0
                    }
                }
                scan = scan.plusDays(1)
            }
        }

        // Weekly consistency
        val weekDates = DateUtils.weekDates(today, firstDayOfWeek).filter { !it.isAfter(today) }
        val weeklyPercent = if (habit.frequency == HabitFrequency.WEEKLY) {
            val done = weekDates.count { it in completedDates }
            val target = habit.weeklyTargetCount.coerceIn(1, 7)
            ((done.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
        } else {
            val scheduled = weekDates.filter { isHabitScheduledForDate(habit, it) }
            if (scheduled.isEmpty()) 0
            else {
                val done = scheduled.count { it in completedDates }
                ((done.toFloat() / scheduled.size) * 100f).toInt().coerceIn(0, 100)
            }
        }

        // Monthly consistency
        val currentMonth = YearMonth.from(today)
        val monthDates = DateUtils.monthDates(currentMonth).filter { !it.isAfter(today) }
        val scheduledMonth = monthDates.filter { isHabitScheduledForDate(habit, it) }
        val monthlyPercent = if (scheduledMonth.isEmpty()) 0 else {
            val done = scheduledMonth.count { it in completedDates }
            ((done.toFloat() / scheduledMonth.size) * 100f).toInt().coerceIn(0, 100)
        }

        return HabitStats(
            habit = habit,
            isCompletedToday = isCompletedToday,
            currentStreak = currentStreak,
            longestStreak = maxOf(longestStreak, currentStreak),
            weeklyConsistencyPercent = weeklyPercent,
            monthlyConsistencyPercent = monthlyPercent,
            totalCompletions = completedDates.size
        )
    }

    fun calculateTESAnalytics(
        records: List<TESRecordEntity>,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): TESAnalytics {
        val todayIso = DateUtils.toIso(today)
        val weekSet = DateUtils.weekDates(today, firstDayOfWeek).map { DateUtils.toIso(it) }.toSet()
        val monthPrefix = todayIso.substring(0, 7) // yyyy-MM

        val todayMin = records.filter { it.date == todayIso }.sumOf { it.totalMinutes }
        val weekMin = records.filter { it.date in weekSet }.sumOf { it.totalMinutes }
        val monthMin = records.filter { it.date.startsWith(monthPrefix) }.sumOf { it.totalMinutes }
        val lifetimeMin = records.sumOf { it.totalMinutes }

        val bySubject = records
            .groupBy { it.subjectName.trim().ifEmpty { "General" } }
            .map { (subject, list) -> subject to list.sumOf { it.totalMinutes } }
            .sortedByDescending { it.second }

        return TESAnalytics(
            todayMinutes = todayMin,
            weeklyMinutes = weekMin,
            monthlyMinutes = monthMin,
            lifetimeMinutes = lifetimeMin,
            subjectMinutes = bySubject
        )
    }

    fun calculateOBSAnalytics(
        slyBooks: List<SLYBookEntity>,
        etcBooks: List<ETCBookEntity>
    ): OBSAnalytics {
        val slySummary = OBSCategorySummary(
            totalBooks = slyBooks.size,
            inProgressBooks = slyBooks.count { it.status == BookStatus.IN_PROGRESS },
            completedBooks = slyBooks.count { it.status == BookStatus.COMPLETED },
            totalPagesRead = slyBooks.sumOf { it.pagesRead }
        )
        val etcSummary = OBSCategorySummary(
            totalBooks = etcBooks.size,
            inProgressBooks = etcBooks.count { it.status == BookStatus.IN_PROGRESS },
            completedBooks = etcBooks.count { it.status == BookStatus.COMPLETED },
            totalPagesRead = etcBooks.sumOf { it.pagesRead }
        )
        return OBSAnalytics(
            totalBooks = slySummary.totalBooks + etcSummary.totalBooks,
            inProgressBooks = slySummary.inProgressBooks + etcSummary.inProgressBooks,
            completedBooks = slySummary.completedBooks + etcSummary.completedBooks,
            totalPagesRead = slySummary.totalPagesRead + etcSummary.totalPagesRead,
            slySummary = slySummary,
            etcSummary = etcSummary
        )
    }

    fun calculateBookProgressPercent(pagesRead: Int, totalPages: Int?): Int? {
        if (totalPages == null || totalPages <= 0) return null
        return ((pagesRead.toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun calculateRemainingPages(pagesRead: Int, totalPages: Int?): Int? {
        if (totalPages == null || totalPages <= 0) return null
        return (totalPages - pagesRead).coerceAtLeast(0)
    }

    /**
     * Calculates Ayat count from starting and ending Ayat when both are valid (inclusive),
     * otherwise falls back to manualTotal.
     */
    fun calculateQuranAyatCount(
        startingAyat: Int?,
        endingAyat: Int?,
        manualTotal: Int?
    ): Int {
        if (startingAyat != null && endingAyat != null && startingAyat > 0 && endingAyat >= startingAyat) {
            return (endingAyat - startingAyat) + 1
        }
        return (manualTotal ?: 0).coerceAtLeast(0)
    }

    fun calculateQuranAnalytics(
        records: List<QuranRecordEntity>,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): CountAnalytics {
        val todayIso = DateUtils.toIso(today)
        val weekSet = DateUtils.weekDates(today, firstDayOfWeek).map { DateUtils.toIso(it) }.toSet()
        val monthPrefix = todayIso.substring(0, 7)

        return CountAnalytics(
            todayCount = records.filter { it.date == todayIso }.sumOf { it.totalAyat },
            weeklyCount = records.filter { it.date in weekSet }.sumOf { it.totalAyat },
            monthlyCount = records.filter { it.date.startsWith(monthPrefix) }.sumOf { it.totalAyat },
            lifetimeCount = records.sumOf { it.totalAyat }
        )
    }

    fun calculateHadithAnalytics(
        records: List<HadithRecordEntity>,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): CountAnalytics {
        val todayIso = DateUtils.toIso(today)
        val weekSet = DateUtils.weekDates(today, firstDayOfWeek).map { DateUtils.toIso(it) }.toSet()
        val monthPrefix = todayIso.substring(0, 7)

        return CountAnalytics(
            todayCount = records.filter { it.date == todayIso }.sumOf { it.hadithCount },
            weeklyCount = records.filter { it.date in weekSet }.sumOf { it.hadithCount },
            monthlyCount = records.filter { it.date.startsWith(monthPrefix) }.sumOf { it.hadithCount },
            lifetimeCount = records.sumOf { it.hadithCount }
        )
    }

    private fun salahScoreForStatus(status: String): Float = when (status) {
        SalahStatus.JAMAAT.key -> 1.0f
        SalahStatus.ALONE.key -> 0.85f
        SalahStatus.QAZA.key -> 0.45f
        SalahStatus.MISSED.key -> 0.0f
        else -> 0.0f
    }

    fun calculateSalahAnalytics(
        logs: List<SalahLogEntity>,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): SalahAnalytics {
        val todayIso = DateUtils.toIso(today)
        val weekDates = DateUtils.weekDates(today, firstDayOfWeek).filter { !it.isAfter(today) }
        val weekSet = weekDates.map { DateUtils.toIso(it) }.toSet()
        val monthPrefix = todayIso.substring(0, 7)
        val daysElapsedInMonth = today.dayOfMonth

        val todayLogs = logs.filter { it.date == todayIso }
        val weekLogs = logs.filter { it.date in weekSet }
        val monthLogs = logs.filter { it.date.startsWith(monthPrefix) }

        val dailyPct = ((todayLogs.sumOf { salahScoreForStatus(it.status).toDouble() } / 5.0) * 100.0)
            .toInt().coerceIn(0, 100)
        val weekMax = (weekDates.size * 5).coerceAtLeast(5)
        val weeklyPct = ((weekLogs.sumOf { salahScoreForStatus(it.status).toDouble() } / weekMax.toDouble()) * 100.0)
            .toInt().coerceIn(0, 100)
        val monthMax = (daysElapsedInMonth * 5).coerceAtLeast(5)
        val monthlyPct = ((monthLogs.sumOf { salahScoreForStatus(it.status).toDouble() } / monthMax.toDouble()) * 100.0)
            .toInt().coerceIn(0, 100)

        return SalahAnalytics(
            totalJamaat = logs.count { it.status == SalahStatus.JAMAAT.key },
            totalAlone = logs.count { it.status == SalahStatus.ALONE.key },
            totalQaza = logs.count { it.status == SalahStatus.QAZA.key },
            totalMissed = logs.count { it.status == SalahStatus.MISSED.key },
            todayRecordedCount = todayLogs.size,
            dailyPerformancePercent = dailyPct,
            weeklyPerformancePercent = weeklyPct,
            monthlyPerformancePercent = monthlyPct
        )
    }
}
