package com.habitflow.app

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
import com.habitflow.app.util.AnalyticsCalculator
import com.habitflow.app.util.BackupManager
import com.habitflow.app.util.DateUtils
import com.habitflow.app.worker.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HabitFlowAnalyticsTest {

    @Test
    fun `habit streak and weekly consistency calculate accurately`() {
        val today = LocalDate.of(2026, 6, 10)
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Reading",
            frequency = HabitFrequency.DAILY,
            startDate = "2026-06-01"
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = "2026-06-08", completed = true),
            HabitLogEntity(habitId = 1L, date = "2026-06-09", completed = true),
            HabitLogEntity(habitId = 1L, date = "2026-06-10", completed = true)
        )

        val stats = AnalyticsCalculator.calculateHabitStats(habit, logs, today = today, firstDayOfWeek = 1)
        assertTrue(stats.isCompletedToday)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
        assertEquals(100, stats.weeklyConsistencyPercent)
    }

    @Test
    fun `TES study hours sum multiple sessions per day and by subject`() {
        val today = LocalDate.of(2026, 6, 10)
        val records = listOf(
            TESRecordEntity(subjectName = "Physics", date = "2026-06-10", durationHours = 1, durationMinutes = 30, totalMinutes = 90),
            TESRecordEntity(subjectName = "Physics", date = "2026-06-10", durationHours = 0, durationMinutes = 45, totalMinutes = 45),
            TESRecordEntity(subjectName = "Math", date = "2026-06-09", durationHours = 2, durationMinutes = 0, totalMinutes = 120)
        )

        val analytics = AnalyticsCalculator.calculateTESAnalytics(records, today = today)
        assertEquals(135, analytics.todayMinutes)
        assertEquals(255, analytics.weeklyMinutes)
        assertEquals(255, analytics.monthlyMinutes)
        assertEquals("Physics", analytics.subjectMinutes.first().first)
        assertEquals(135, analytics.subjectMinutes.first().second)
    }

    @Test
    fun `OBS SLY and ETC statistics remain strictly separated`() {
        val slyBooks = listOf(
            SLYBookEntity(id = 1L, bookName = "Syllabus Vol 1", totalPages = 200, pagesRead = 100, status = BookStatus.IN_PROGRESS),
            SLYBookEntity(id = 2L, bookName = "Syllabus Vol 2", totalPages = 150, pagesRead = 150, status = BookStatus.COMPLETED)
        )
        val etcBooks = listOf(
            ETCBookEntity(id = 1L, bookName = "Atomic Habits", totalPages = 300, pagesRead = 60, status = BookStatus.IN_PROGRESS)
        )

        val obs = AnalyticsCalculator.calculateOBSAnalytics(slyBooks, etcBooks)
        assertEquals(3, obs.totalBooks)
        assertEquals(2, obs.inProgressBooks)
        assertEquals(1, obs.completedBooks)
        assertEquals(310, obs.totalPagesRead)
        assertEquals(250, obs.slySummary.totalPagesRead)
        assertEquals(1, obs.slySummary.completedBooks)
        assertEquals(60, obs.etcSummary.totalPagesRead)
        assertEquals(0, obs.etcSummary.completedBooks)
        assertEquals(50, AnalyticsCalculator.calculateBookProgressPercent(100, 200))
        assertEquals(100, AnalyticsCalculator.calculateRemainingPages(100, 200))
    }

    @Test
    fun `Quran Ayat calculation supports range and manual fallback separately from Hadith`() {
        assertEquals(10, AnalyticsCalculator.calculateQuranAyatCount(1, 10, null))
        assertEquals(15, AnalyticsCalculator.calculateQuranAyatCount(null, null, 15))
        assertEquals(21, AnalyticsCalculator.calculateQuranAyatCount(5, 25, 99))

        val today = LocalDate.of(2026, 6, 10)
        val quran = listOf(
            QuranRecordEntity(date = "2026-06-10", surahName = "Al-Mulk", startingAyat = 1, endingAyat = 30, totalAyat = 30),
            QuranRecordEntity(date = "2026-06-09", surahName = "Yasin", totalAyat = 20)
        )
        val hadith = listOf(
            HadithRecordEntity(date = "2026-06-10", bookName = "Riyad as-Salihin", hadithCount = 5)
        )

        val qStats = AnalyticsCalculator.calculateQuranAnalytics(quran, today = today)
        val hStats = AnalyticsCalculator.calculateHadithAnalytics(hadith, today = today)
        assertEquals(30, qStats.todayCount)
        assertEquals(50, qStats.weeklyCount)
        assertEquals(5, hStats.todayCount)
        assertEquals(5, hStats.lifetimeCount)
    }

    @Test
    fun `Salah analytics counts statuses and computes daily performance accurately`() {
        val today = LocalDate.of(2026, 6, 10)
        val logs = listOf(
            SalahLogEntity(date = "2026-06-10", prayerName = "FAJR", status = SalahStatus.JAMAAT.key),
            SalahLogEntity(date = "2026-06-10", prayerName = "DHUHR", status = SalahStatus.ALONE.key),
            SalahLogEntity(date = "2026-06-10", prayerName = "ASR", status = SalahStatus.QAZA.key),
            SalahLogEntity(date = "2026-06-10", prayerName = "MAGHRIB", status = SalahStatus.MISSED.key),
            SalahLogEntity(date = "2026-06-10", prayerName = "ISHA", status = SalahStatus.JAMAAT.key)
        )
        val stats = AnalyticsCalculator.calculateSalahAnalytics(logs, today = today)
        assertEquals(2, stats.totalJamaat)
        assertEquals(1, stats.totalAlone)
        assertEquals(1, stats.totalQaza)
        assertEquals(1, stats.totalMissed)
        assertEquals(5, stats.todayRecordedCount)
        // (1.0 + 0.85 + 0.45 + 0.0 + 1.0) / 5.0 * 100 = 66%
        assertEquals(66, stats.dailyPerformancePercent)
    }

    @Test
    fun `CSV export keeps study measurement units strictly distinct`() {
        val csv = BackupManager.exportStudyHistoryCsv(
            tesRecords = listOf(TESRecordEntity(subjectName = "Calculus", date = "2026-06-10", durationHours = 1, durationMinutes = 0, totalMinutes = 60)),
            slyBooks = listOf(SLYBookEntity(id = 1L, bookName = "Syllabus Book")),
            slyLogs = emptyList(),
            etcBooks = emptyList(),
            etcLogs = emptyList(),
            quranRecords = listOf(QuranRecordEntity(date = "2026-06-10", surahName = "Al-Kahf", totalAyat = 10)),
            hadithRecords = listOf(HadithRecordEntity(date = "2026-06-10", bookName = "Bukhari", hadithCount = 3))
        )
        assertTrue(csv.contains("TES,2026-06-10,Calculus,,60,minutes"))
        assertTrue(csv.contains("SEI-Quran,2026-06-10,Al-Kahf,,10,ayat"))
        assertTrue(csv.contains("SEI-Hadis,2026-06-10,Bukhari,,3,hadith"))
    }

    @Test
    fun `reminder scheduler computes next trigger respecting selected weekdays`() {
        val zone = ZoneId.of("UTC")
        // 2026-06-10 is Wednesday (ISO day 3) at 10:00 UTC
        val now = ZonedDateTime.of(2026, 6, 10, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        // Schedule only on Friday (ISO day 5) at 08:30 UTC
        val next = ReminderScheduler.computeNextTriggerMillis(
            hour = 8,
            minute = 30,
            selectedDaysCsv = "5",
            nowMillis = now,
            zoneId = zone
        )
        val expected = ZonedDateTime.of(2026, 6, 12, 8, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, next)
        assertEquals("habitflow_reminder_42", ReminderScheduler.uniqueWorkName(42L))
    }

    @Test
    fun `duration formatter formats hours and minutes cleanly`() {
        assertEquals("2h 15m", DateUtils.formatDuration(135))
        assertEquals("2h", DateUtils.formatDuration(120))
        assertEquals("45m", DateUtils.formatDuration(45))
    }
}
