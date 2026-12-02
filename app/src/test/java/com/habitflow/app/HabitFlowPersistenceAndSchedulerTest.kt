package com.habitflow.app

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.habitflow.app.data.local.HabitFlowDatabase
import com.habitflow.app.data.local.entity.BookStatus
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.ReminderType
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.SalahPrayer
import com.habitflow.app.data.local.entity.SalahStatus
import com.habitflow.app.data.local.entity.TESRecordEntity
import com.habitflow.app.data.preferences.UserPreferencesManager
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.worker.ReminderNotificationHelper
import com.habitflow.app.worker.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabitFlowPersistenceAndSchedulerTest {

    private lateinit var context: Context
    private lateinit var db: HabitFlowDatabase
    private lateinit var prefs: UserPreferencesManager
    private lateinit var repository: HabitFlowRepository
    private lateinit var scheduler: ReminderScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val wmConfig = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, wmConfig)

        db = Room.inMemoryDatabaseBuilder(context, HabitFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = UserPreferencesManager(context)
        repository = HabitFlowRepository(db, prefs)
        scheduler = ReminderScheduler(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `completing selected SLY book never completes other SLY books or ETC books`() = runTest {
        val sly1 = repository.saveSLYBook(SLYBookEntity(bookName = "Syllabus A", totalPages = 100))
        val sly2 = repository.saveSLYBook(SLYBookEntity(bookName = "Syllabus B", totalPages = 120))
        val etc1 = repository.saveETCBook(ETCBookEntity(bookName = "Other Book A", totalPages = 200))

        repository.addSLYReadingLog(SLYReadingLogEntity(bookId = sly1, date = "2026-06-10", pagesRead = 40))
        repository.addETCReadingLog(ETCReadingLogEntity(bookId = etc1, date = "2026-06-10", pagesRead = 25))

        // Complete ONLY sly1
        repository.markSLYBookCompleted(sly1, "2026-06-10")

        val slyList = repository.slyBooksFlow.first()
        val etcList = repository.etcBooksFlow.first()

        assertEquals(BookStatus.COMPLETED, slyList.first { it.id == sly1 }.status)
        assertEquals(100, slyList.first { it.id == sly1 }.pagesRead)
        assertEquals(BookStatus.IN_PROGRESS, slyList.first { it.id == sly2 }.status)
        assertEquals(BookStatus.IN_PROGRESS, etcList.first { it.id == etc1 }.status)
        assertEquals(25, etcList.first { it.id == etc1 }.pagesRead)

        // Complete ONLY etc1
        repository.markETCBookCompleted(etc1, "2026-06-10")
        val updatedEtc = repository.etcBooksFlow.first()
        assertEquals(BookStatus.COMPLETED, updatedEtc.first { it.id == etc1 }.status)
    }

    @Test
    fun `full JSON backup and restore preserves all domain records across restart`() = runTest {
        val habitId = repository.saveHabit(HabitEntity(name = "Deep Work", startDate = "2026-06-01"))
        repository.toggleHabitCompletion(habitId, "2026-06-10", completed = true, actualValue = 60, note = "Focused")
        repository.saveTESRecord(TESRecordEntity(subjectName = "Algorithms", date = "2026-06-10", durationHours = 2, durationMinutes = 15))
        repository.saveQuranRecord(QuranRecordEntity(date = "2026-06-10", surahName = "Al-Baqarah", startingAyat = 1, endingAyat = 20, totalAyat = 20))
        repository.saveHadithRecord(HadithRecordEntity(date = "2026-06-10", bookName = "Sahih Muslim", hadithCount = 4))
        repository.saveSalahStatus("2026-06-10", SalahPrayer.FAJR.key, SalahStatus.JAMAAT.key, "On time")
        repository.saveJournalEntry(JournalEntity(date = "2026-06-10", achievements = "Finished chapter 3", mood = "GRATEFUL"))
        repository.saveReminder(
            ReminderEntity(
                type = ReminderType.CUSTOM,
                title = "Evening Review",
                message = "Review today's goals",
                hour = 21,
                minute = 0
            )
        )
        repository.updateProfileName("Amina")

        val json = repository.exportBackupJson()

        // Wipe everything then restore
        repository.clearAllData()
        assertTrue(repository.habitsFlow.first().isEmpty())
        assertTrue(repository.tesRecordsFlow.first().isEmpty())

        repository.restoreFromBackupJson(json)

        assertEquals(1, repository.habitsFlow.first().size)
        assertEquals("Deep Work", repository.habitsFlow.first().first().name)
        assertEquals(1, repository.tesRecordsFlow.first().size)
        assertEquals(135, repository.tesRecordsFlow.first().first().totalMinutes)
        assertEquals(20, repository.quranRecordsFlow.first().first().totalAyat)
        assertEquals(4, repository.hadithRecordsFlow.first().first().hadithCount)
        assertEquals(SalahStatus.JAMAAT.key, repository.salahLogsFlow.first().first().status)
        assertEquals("Finished chapter 3", repository.journalEntriesFlow.first().first().achievements)
        assertEquals(1, repository.remindersFlow.first().size)
        assertEquals("Amina", repository.getPreferencesSnapshot().profileName)
    }

    @Test
    fun `reminder scheduling prevents duplicates and cancels cleanly when master disabled`() = runTest {
        val remId = repository.saveReminder(
            ReminderEntity(
                type = ReminderType.STUDY,
                subType = "TES",
                title = "Study Time",
                message = "Take some time for your studies today.",
                hour = 19,
                minute = 30,
                enabled = true,
                useExactAlarm = false
            )
        )
        val reminder = repository.getReminderById(remId)!!

        // Schedule twice — ExistingWorkPolicy.REPLACE prevents duplicates
        scheduler.scheduleReminder(reminder, masterEnabled = true)
        scheduler.scheduleReminder(reminder, masterEnabled = true)

        val wm = WorkManager.getInstance(context)
        val workInfos = wm.getWorkInfosForUniqueWork(ReminderScheduler.uniqueWorkName(remId)).get()
        assertEquals(1, workInfos.size)
        assertEquals(WorkInfo.State.ENQUEUED, workInfos.first().state)

        // Cancel all (master toggle OFF) cancels scheduled work while DB record stays preserved
        scheduler.cancelAllReminders(listOf(reminder))
        val afterCancel = wm.getWorkInfosForUniqueWork(ReminderScheduler.uniqueWorkName(remId)).get()
        assertTrue(afterCancel.all { it.state == WorkInfo.State.CANCELLED })
        assertEquals(1, repository.getAllRemindersSync().size)
    }

    @Test
    fun `notification helper maps channels and target routes distinctly`() {
        assertEquals(ReminderNotificationHelper.CHANNEL_HABIT, ReminderNotificationHelper.channelIdForType(ReminderType.HABIT))
        assertEquals(ReminderNotificationHelper.CHANNEL_STUDY, ReminderNotificationHelper.channelIdForType(ReminderType.STUDY))
        assertEquals(ReminderNotificationHelper.CHANNEL_SALAH, ReminderNotificationHelper.channelIdForType(ReminderType.SALAH))
        assertEquals(ReminderNotificationHelper.CHANNEL_CUSTOM, ReminderNotificationHelper.channelIdForType(ReminderType.CUSTOM))

        val salahRem = ReminderEntity(type = ReminderType.SALAH, title = "Salah", message = "Prepare", hour = 5, minute = 0)
        assertEquals("salah", ReminderNotificationHelper.targetRouteForReminder(salahRem))
    }

    @Test
    fun `fitness sync prevents duplicate activities, handles revocation, and deletes only local fitness data`() = runTest {
        val habitId = repository.saveHabit(HabitEntity(name = "Morning Walk Habit", startDate = "2026-06-01"))
        val activity = com.habitflow.app.data.local.entity.FitnessActivityEntity(
            healthConnectId = "hc_session_42",
            activityType = com.habitflow.app.data.local.entity.FitnessActivityType.WALKING,
            title = "Morning Walk",
            date = "2026-06-15",
            startTimeMillis = 1_750_000_000_000L,
            endTimeMillis = 1_750_001_800_000L,
            durationMinutes = 30,
            distanceMeters = 2500.0,
            caloriesKcal = 140.0,
            sourcePackage = "com.google.android.apps.fitness",
            sourceName = "Google Fit"
        )
        val summary = com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity(
            date = "2026-06-15",
            totalSteps = 7500L,
            walkingDistanceMeters = 2500.0,
            totalExerciseDurationMinutes = 30,
            activeCaloriesKcal = 140.0,
            primarySourceName = "Google Fit"
        )

        val outcome = com.habitflow.app.data.fitness.FitnessSyncOutcome.Success(
            dailySummaries = listOf(summary),
            activities = listOf(activity, activity), // Duplicate healthConnectId
            deletedHealthConnectIds = emptyList(),
            nextChangesToken = "token_1",
            grantedPermissions = com.habitflow.app.data.fitness.HealthConnectManager.CORE_READ_PERMISSIONS,
            hasAnyData = true,
            isIncremental = false
        )
        repository.applyFitnessSyncOutcome(outcome)
        // Re-syncing the same record must upsert without duplicating
        repository.applyFitnessSyncOutcome(outcome)

        assertEquals(1, repository.fitnessActivitiesFlow.first().size)
        assertEquals(7500L, repository.dailyFitnessSummariesFlow.first().first().totalSteps)
        assertEquals(
            com.habitflow.app.data.local.entity.FitnessSyncStatus.SUCCESS,
            repository.fitnessSyncStateFlow.first()?.lastSyncStatus
        )

        // Revoking permissions transitions sync state cleanly without crashing
        repository.applyFitnessSyncOutcome(
            com.habitflow.app.data.fitness.FitnessSyncOutcome.PermissionRevoked(emptySet())
        )
        assertEquals(
            com.habitflow.app.data.local.entity.FitnessSyncStatus.PERMISSION_REVOKED,
            repository.fitnessSyncStateFlow.first()?.lastSyncStatus
        )

        // Deleting local fitness data removes ONLY fitness tables and preserves Habits
        repository.clearLocalFitnessData()
        assertTrue(repository.fitnessActivitiesFlow.first().isEmpty())
        assertTrue(repository.dailyFitnessSummariesFlow.first().isEmpty())
        assertEquals(1, repository.habitsFlow.first().count { it.id == habitId })
    }
}
