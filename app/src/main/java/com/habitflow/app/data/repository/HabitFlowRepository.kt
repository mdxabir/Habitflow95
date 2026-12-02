package com.habitflow.app.data.repository

import androidx.room.withTransaction
import com.habitflow.app.data.fitness.FitnessSyncOutcome
import com.habitflow.app.data.local.HabitFlowDatabase
import com.habitflow.app.data.local.entity.BookStatus
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessSyncStateEntity
import com.habitflow.app.data.local.entity.FitnessSyncStatus
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HabitLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.ReminderType
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.TESRecordEntity
import com.habitflow.app.data.local.entity.UserSettingsEntity
import com.habitflow.app.data.preferences.GoogleAccountProfile
import com.habitflow.app.data.preferences.ThemeMode
import com.habitflow.app.data.preferences.UserPreferences
import com.habitflow.app.data.preferences.UserPreferencesManager
import com.habitflow.app.util.BackupManager
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.HabitFlowBackupData
import kotlinx.coroutines.flow.Flow

class HabitFlowRepository(
    private val database: HabitFlowDatabase,
    private val preferencesManager: UserPreferencesManager
) {
    private val habitDao = database.habitDao()
    private val studyDao = database.studyDao()
    private val salahDao = database.salahDao()
    private val journalDao = database.journalDao()
    private val reminderDao = database.reminderDao()
    private val userSettingsDao = database.userSettingsDao()
    private val fitnessDao = database.fitnessDao()

    // Reactive Streams
    val habitsFlow: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val habitLogsFlow: Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()
    val tesRecordsFlow: Flow<List<TESRecordEntity>> = studyDao.observeAllTESRecords()
    val slyBooksFlow: Flow<List<SLYBookEntity>> = studyDao.observeAllSLYBooks()
    val slyLogsFlow: Flow<List<SLYReadingLogEntity>> = studyDao.observeAllSLYLogs()
    val etcBooksFlow: Flow<List<ETCBookEntity>> = studyDao.observeAllETCBooks()
    val etcLogsFlow: Flow<List<ETCReadingLogEntity>> = studyDao.observeAllETCLogs()
    val quranRecordsFlow: Flow<List<QuranRecordEntity>> = studyDao.observeAllQuranRecords()
    val hadithRecordsFlow: Flow<List<HadithRecordEntity>> = studyDao.observeAllHadithRecords()
    val salahLogsFlow: Flow<List<SalahLogEntity>> = salahDao.observeAllSalahLogs()
    val journalEntriesFlow: Flow<List<JournalEntity>> = journalDao.observeAllEntries()
    val remindersFlow: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val fitnessActivitiesFlow: Flow<List<FitnessActivityEntity>> = fitnessDao.observeAllActivities()
    val dailyFitnessSummariesFlow: Flow<List<DailyFitnessSummaryEntity>> = fitnessDao.observeAllDailySummaries()
    val fitnessSyncStateFlow: Flow<FitnessSyncStateEntity?> = fitnessDao.observeSyncState()
    val preferencesFlow: Flow<UserPreferences> = preferencesManager.preferencesFlow

    // --- Habits ---
    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) {
            habitDao.insertHabit(habit)
        } else {
            habitDao.updateHabit(habit)
            habit.id
        }
    }

    suspend fun deleteHabit(habitId: Long) {
        reminderDao.deleteRemindersByReference(ReminderType.HABIT, habitId)
        habitDao.deleteHabitById(habitId)
    }

    suspend fun toggleHabitCompletion(
        habitId: Long,
        date: String,
        completed: Boolean,
        actualValue: Int? = null,
        note: String = ""
    ) {
        val existing = habitDao.getLogForHabitOnDate(habitId, date)
        if (!completed) {
            if (existing != null) {
                habitDao.deleteLogForHabitOnDate(habitId, date)
            }
        } else {
            val entity = HabitLogEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                date = date,
                completed = true,
                actualValue = actualValue ?: existing?.actualValue,
                note = note.ifBlank { existing?.note ?: "" },
                updatedAt = System.currentTimeMillis()
            )
            habitDao.upsertHabitLog(entity)
        }
    }

    // --- Study: TES ---
    suspend fun saveTESRecord(record: TESRecordEntity): Long {
        val normalized = record.copy(
            totalMinutes = (record.durationHours.coerceAtLeast(0) * 60) +
                record.durationMinutes.coerceAtLeast(0)
        )
        return studyDao.insertTESRecord(normalized)
    }

    suspend fun deleteTESRecord(record: TESRecordEntity) {
        studyDao.deleteTESRecord(record)
    }

    // --- Study: OBS SLY (From Syllabus) ---
    suspend fun saveSLYBook(book: SLYBookEntity): Long {
        return if (book.id == 0L) studyDao.insertSLYBook(book)
        else {
            studyDao.updateSLYBook(book)
            book.id
        }
    }

    suspend fun deleteSLYBook(book: SLYBookEntity) {
        studyDao.deleteSLYBook(book)
    }

    suspend fun addSLYReadingLog(log: SLYReadingLogEntity): Long {
        return database.withTransaction {
            val id = studyDao.insertSLYLog(log)
            recalculateSLYBookProgress(log.bookId)
            id
        }
    }

    suspend fun deleteSLYReadingLog(log: SLYReadingLogEntity) {
        database.withTransaction {
            studyDao.deleteSLYLog(log)
            recalculateSLYBookProgress(log.bookId)
        }
    }

    /**
     * Completes ONLY the specific SLY book selected by the user.
     */
    suspend fun markSLYBookCompleted(bookId: Long, date: String = DateUtils.todayIso()) {
        val book = studyDao.getSLYBookById(bookId) ?: return
        val updatedPages = if (book.totalPages != null && book.pagesRead < book.totalPages) {
            book.totalPages
        } else {
            book.pagesRead
        }
        studyDao.updateSLYBook(
            book.copy(
                status = BookStatus.COMPLETED,
                pagesRead = updatedPages,
                completedDate = date,
                lastReadingDate = date
            )
        )
    }

    suspend fun reopenSLYBook(bookId: Long) {
        val book = studyDao.getSLYBookById(bookId) ?: return
        studyDao.updateSLYBook(
            book.copy(status = BookStatus.IN_PROGRESS, completedDate = null)
        )
    }

    private suspend fun recalculateSLYBookProgress(bookId: Long) {
        val book = studyDao.getSLYBookById(bookId) ?: return
        val logs = studyDao.getSLYLogsForBookSync(bookId)
        val totalRead = logs.sumOf { it.pagesRead }
        val latestDate = logs.maxByOrNull { it.date }?.date
        studyDao.updateSLYBook(
            book.copy(
                pagesRead = totalRead,
                lastReadingDate = latestDate ?: book.lastReadingDate
            )
        )
    }

    // --- Study: OBS ETC (Other Books) ---
    suspend fun saveETCBook(book: ETCBookEntity): Long {
        return if (book.id == 0L) studyDao.insertETCBook(book)
        else {
            studyDao.updateETCBook(book)
            book.id
        }
    }

    suspend fun deleteETCBook(book: ETCBookEntity) {
        studyDao.deleteETCBook(book)
    }

    suspend fun addETCReadingLog(log: ETCReadingLogEntity): Long {
        return database.withTransaction {
            val id = studyDao.insertETCLog(log)
            recalculateETCBookProgress(log.bookId)
            id
        }
    }

    suspend fun deleteETCReadingLog(log: ETCReadingLogEntity) {
        database.withTransaction {
            studyDao.deleteETCLog(log)
            recalculateETCBookProgress(log.bookId)
        }
    }

    /**
     * Completes ONLY the specific ETC book selected by the user.
     */
    suspend fun markETCBookCompleted(bookId: Long, date: String = DateUtils.todayIso()) {
        val book = studyDao.getETCBookById(bookId) ?: return
        val updatedPages = if (book.totalPages != null && book.pagesRead < book.totalPages) {
            book.totalPages
        } else {
            book.pagesRead
        }
        studyDao.updateETCBook(
            book.copy(
                status = BookStatus.COMPLETED,
                pagesRead = updatedPages,
                completedDate = date,
                lastReadingDate = date
            )
        )
    }

    suspend fun reopenETCBook(bookId: Long) {
        val book = studyDao.getETCBookById(bookId) ?: return
        studyDao.updateETCBook(
            book.copy(status = BookStatus.IN_PROGRESS, completedDate = null)
        )
    }

    private suspend fun recalculateETCBookProgress(bookId: Long) {
        val book = studyDao.getETCBookById(bookId) ?: return
        val logs = studyDao.getETCLogsForBookSync(bookId)
        val totalRead = logs.sumOf { it.pagesRead }
        val latestDate = logs.maxByOrNull { it.date }?.date
        studyDao.updateETCBook(
            book.copy(
                pagesRead = totalRead,
                lastReadingDate = latestDate ?: book.lastReadingDate
            )
        )
    }

    // --- Study: SEI (Quran & Hadith) ---
    suspend fun saveQuranRecord(record: QuranRecordEntity): Long {
        return studyDao.insertQuranRecord(record)
    }

    suspend fun deleteQuranRecord(record: QuranRecordEntity) {
        studyDao.deleteQuranRecord(record)
    }

    suspend fun saveHadithRecord(record: HadithRecordEntity): Long {
        return studyDao.insertHadithRecord(record)
    }

    suspend fun deleteHadithRecord(record: HadithRecordEntity) {
        studyDao.deleteHadithRecord(record)
    }

    // --- Salah ---
    suspend fun saveSalahStatus(
        date: String,
        prayerName: String,
        status: String,
        note: String = ""
    ) {
        val existing = salahDao.getSalahLog(date, prayerName)
        salahDao.upsertSalahLog(
            SalahLogEntity(
                id = existing?.id ?: 0,
                date = date,
                prayerName = prayerName,
                status = status,
                note = note.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearSalahStatus(date: String, prayerName: String) {
        salahDao.deleteSalahLog(date, prayerName)
    }

    // --- Journal ---
    suspend fun saveJournalEntry(entry: JournalEntity): Long {
        val existing = journalDao.getEntryByDate(entry.date)
        return journalDao.upsertEntry(
            entry.copy(
                id = existing?.id ?: entry.id,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteJournalEntry(entry: JournalEntity) {
        journalDao.deleteEntry(entry)
    }

    // --- Reminders ---
    suspend fun getAllRemindersSync(): List<ReminderEntity> = reminderDao.getAllRemindersSync()
    suspend fun getEnabledRemindersSync(): List<ReminderEntity> = reminderDao.getEnabledRemindersSync()
    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        return if (reminder.id == 0L) {
            reminderDao.insertReminder(reminder.copy(updatedAt = System.currentTimeMillis()))
        } else {
            reminderDao.updateReminder(reminder.copy(updatedAt = System.currentTimeMillis()))
            reminder.id
        }
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.deleteReminderById(id)
    }

    // --- Preferences & User Settings ---
    suspend fun updateProfileName(name: String) {
        preferencesManager.updateProfileName(name)
        syncSettingsToRoom()
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        preferencesManager.updateThemeMode(mode)
        syncSettingsToRoom()
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        preferencesManager.updateHapticFeedback(enabled)
        syncSettingsToRoom()
    }

    suspend fun updateMasterNotifications(enabled: Boolean) {
        preferencesManager.updateMasterNotifications(enabled)
        syncSettingsToRoom()
    }

    suspend fun markNotificationPermissionPrompted() {
        preferencesManager.markNotificationPermissionPrompted()
    }

    suspend fun updateStudyGoals(dailyMinutes: Int, weeklyMinutes: Int) {
        preferencesManager.updateStudyGoals(dailyMinutes, weeklyMinutes)
        syncSettingsToRoom()
    }

    suspend fun updateFirstDayOfWeek(dayOfWeek: Int) {
        preferencesManager.updateFirstDayOfWeek(dayOfWeek)
        syncSettingsToRoom()
    }

    suspend fun getPreferencesSnapshot(): UserPreferences = preferencesManager.getSnapshot()

    private suspend fun syncSettingsToRoom() {
        val prefs = preferencesManager.getSnapshot()
        userSettingsDao.upsertSettings(
            UserSettingsEntity(
                id = 1,
                profileName = prefs.profileName,
                themeMode = prefs.themeMode.key,
                hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                masterNotificationsEnabled = prefs.masterNotificationsEnabled,
                dailyStudyGoalMinutes = prefs.dailyStudyGoalMinutes,
                weeklyStudyGoalMinutes = prefs.weeklyStudyGoalMinutes,
                firstDayOfWeek = prefs.firstDayOfWeek
            )
        )
    }

    // --- Backup, Restore, Export, Clear ---
    suspend fun exportBackupJson(): String {
        val prefs = preferencesManager.getSnapshot()
        val settings = UserSettingsEntity(
            id = 1,
            profileName = prefs.profileName,
            themeMode = prefs.themeMode.key,
            hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
            masterNotificationsEnabled = prefs.masterNotificationsEnabled,
            dailyStudyGoalMinutes = prefs.dailyStudyGoalMinutes,
            weeklyStudyGoalMinutes = prefs.weeklyStudyGoalMinutes,
            firstDayOfWeek = prefs.firstDayOfWeek
        )
        val data = HabitFlowBackupData(
            habits = habitDao.getAllHabitsSync(),
            habitLogs = habitDao.getAllLogsSync(),
            tesRecords = studyDao.getAllTESRecordsSync(),
            slyBooks = studyDao.getAllSLYBooksSync(),
            slyLogs = studyDao.getAllSLYLogsSync(),
            etcBooks = studyDao.getAllETCBooksSync(),
            etcLogs = studyDao.getAllETCLogsSync(),
            quranRecords = studyDao.getAllQuranRecordsSync(),
            hadithRecords = studyDao.getAllHadithRecordsSync(),
            salahLogs = salahDao.getAllSalahLogsSync(),
            journalEntries = journalDao.getAllEntriesSync(),
            reminders = reminderDao.getAllRemindersSync(),
            userSettings = settings
        )
        return BackupManager.toJson(data)
    }

    suspend fun restoreFromBackupJson(json: String) {
        val backup = BackupManager.fromJson(json)
        database.withTransaction {
            clearDatabaseTablesOnly()
            backup.habits.forEach { habitDao.insertHabit(it) }
            backup.habitLogs.forEach { habitDao.upsertHabitLog(it) }
            backup.tesRecords.forEach { studyDao.insertTESRecord(it) }
            backup.slyBooks.forEach { studyDao.insertSLYBook(it) }
            backup.slyLogs.forEach { studyDao.insertSLYLog(it) }
            backup.etcBooks.forEach { studyDao.insertETCBook(it) }
            backup.etcLogs.forEach { studyDao.insertETCLog(it) }
            backup.quranRecords.forEach { studyDao.insertQuranRecord(it) }
            backup.hadithRecords.forEach { studyDao.insertHadithRecord(it) }
            backup.salahLogs.forEach { salahDao.upsertSalahLog(it) }
            backup.journalEntries.forEach { journalDao.upsertEntry(it) }
            backup.reminders.forEach { reminderDao.insertReminder(it) }
            userSettingsDao.upsertSettings(backup.userSettings)
        }
        preferencesManager.applyPreferences(
            UserPreferences(
                profileName = backup.userSettings.profileName,
                themeMode = ThemeMode.fromKey(backup.userSettings.themeMode),
                hapticFeedbackEnabled = backup.userSettings.hapticFeedbackEnabled,
                masterNotificationsEnabled = backup.userSettings.masterNotificationsEnabled,
                dailyStudyGoalMinutes = backup.userSettings.dailyStudyGoalMinutes,
                weeklyStudyGoalMinutes = backup.userSettings.weeklyStudyGoalMinutes,
                firstDayOfWeek = backup.userSettings.firstDayOfWeek
            )
        )
    }

    suspend fun exportStudyCsv(): String {
        return BackupManager.exportStudyHistoryCsv(
            tesRecords = studyDao.getAllTESRecordsSync(),
            slyBooks = studyDao.getAllSLYBooksSync(),
            slyLogs = studyDao.getAllSLYLogsSync(),
            etcBooks = studyDao.getAllETCBooksSync(),
            etcLogs = studyDao.getAllETCLogsSync(),
            quranRecords = studyDao.getAllQuranRecordsSync(),
            hadithRecords = studyDao.getAllHadithRecordsSync()
        )
    }

    suspend fun clearAllData() {
        database.withTransaction {
            clearDatabaseTablesOnly()
        }
        preferencesManager.resetAll()
    }

    // --- Fitness & Health Connect ---
    suspend fun getFitnessSyncStateSync(): FitnessSyncStateEntity? = fitnessDao.getSyncStateSync()

    suspend fun upsertFitnessActivity(activity: FitnessActivityEntity): Long =
        fitnessDao.upsertActivity(activity)

    suspend fun upsertDailyFitnessSummary(summary: DailyFitnessSummaryEntity) =
        fitnessDao.upsertDailySummary(summary)

    suspend fun updateFitnessSyncState(state: FitnessSyncStateEntity) =
        fitnessDao.upsertSyncState(state)

    suspend fun applyFitnessSyncOutcome(outcome: FitnessSyncOutcome) {
        val now = System.currentTimeMillis()
        val existing = fitnessDao.getSyncStateSync() ?: FitnessSyncStateEntity()
        database.withTransaction {
            when (outcome) {
                is FitnessSyncOutcome.Success -> {
                    outcome.deletedHealthConnectIds.forEach { hcId ->
                        fitnessDao.deleteActivityByHealthConnectId(hcId)
                    }
                    if (outcome.activities.isNotEmpty()) {
                        fitnessDao.upsertActivities(outcome.activities)
                    }
                    if (outcome.dailySummaries.isNotEmpty()) {
                        fitnessDao.upsertDailySummaries(outcome.dailySummaries)
                    }
                    val anyLocalData = outcome.hasAnyData ||
                        fitnessDao.getAllDailySummariesSync().isNotEmpty() ||
                        fitnessDao.getAllActivitiesSync().isNotEmpty()
                    fitnessDao.upsertSyncState(
                        existing.copy(
                            isConnected = true,
                            changesToken = outcome.nextChangesToken ?: existing.changesToken,
                            lastSyncTimeMillis = now,
                            lastSyncStatus = if (anyLocalData) FitnessSyncStatus.SUCCESS else FitnessSyncStatus.NO_DATA,
                            lastErrorMessage = null,
                            grantedPermissionsCsv = outcome.grantedPermissions.sorted().joinToString(","),
                            updatedAt = now
                        )
                    )
                }
                is FitnessSyncOutcome.PermissionRevoked -> {
                    fitnessDao.upsertSyncState(
                        existing.copy(
                            isConnected = false,
                            changesToken = null,
                            lastSyncStatus = FitnessSyncStatus.PERMISSION_REVOKED,
                            lastErrorMessage = "Health Connect permissions were revoked or not granted.",
                            grantedPermissionsCsv = outcome.grantedPermissions.sorted().joinToString(","),
                            updatedAt = now
                        )
                    )
                }
                is FitnessSyncOutcome.Unavailable -> {
                    fitnessDao.upsertSyncState(
                        existing.copy(
                            isConnected = false,
                            lastSyncStatus = FitnessSyncStatus.UNAVAILABLE,
                            lastErrorMessage = "Health Connect is not available or requires installation.",
                            updatedAt = now
                        )
                    )
                }
                is FitnessSyncOutcome.Error -> {
                    fitnessDao.upsertSyncState(
                        existing.copy(
                            lastSyncStatus = FitnessSyncStatus.ERROR,
                            lastErrorMessage = outcome.message,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    suspend fun disconnectHealthConnect() {
        val now = System.currentTimeMillis()
        val existing = fitnessDao.getSyncStateSync() ?: FitnessSyncStateEntity()
        fitnessDao.upsertSyncState(
            existing.copy(
                isConnected = false,
                changesToken = null,
                lastSyncStatus = FitnessSyncStatus.IDLE,
                lastErrorMessage = null,
                grantedPermissionsCsv = "",
                updatedAt = now
            )
        )
        preferencesManager.updateFitnessBackgroundRefresh(false)
    }

    /**
     * Deletes ONLY locally imported HabitFlow fitness records without affecting Health Connect.
     */
    suspend fun clearLocalFitnessData() {
        val now = System.currentTimeMillis()
        database.withTransaction {
            fitnessDao.clearAllActivities()
            fitnessDao.clearAllDailySummaries()
            val existing = fitnessDao.getSyncStateSync()
            if (existing != null) {
                fitnessDao.upsertSyncState(
                    existing.copy(
                        changesToken = null,
                        lastSyncTimeMillis = null,
                        lastSyncStatus = if (existing.isConnected) FitnessSyncStatus.NO_DATA else FitnessSyncStatus.IDLE,
                        lastErrorMessage = null,
                        updatedAt = now
                    )
                )
            }
        }
    }

    suspend fun updateFitnessAutoRefresh(enabled: Boolean) {
        preferencesManager.updateFitnessAutoRefresh(enabled)
    }

    suspend fun updateFitnessBackgroundRefresh(enabled: Boolean) {
        preferencesManager.updateFitnessBackgroundRefresh(enabled)
    }

    suspend fun updateDailyStepGoal(steps: Int) {
        preferencesManager.updateDailyStepGoal(steps)
    }

    suspend fun saveGoogleAccountProfile(profile: GoogleAccountProfile) {
        preferencesManager.saveGoogleAccountProfile(profile)
    }

    suspend fun clearGoogleAccountProfile() {
        preferencesManager.clearGoogleAccountProfile()
    }

    private suspend fun clearDatabaseTablesOnly() {
        habitDao.clearAllLogs()
        habitDao.clearAllHabits()
        studyDao.clearAllTESRecords()
        studyDao.clearAllSLYLogs()
        studyDao.clearAllSLYBooks()
        studyDao.clearAllETCLogs()
        studyDao.clearAllETCBooks()
        studyDao.clearAllQuranRecords()
        studyDao.clearAllHadithRecords()
        salahDao.clearAllSalahLogs()
        journalDao.clearAllEntries()
        reminderDao.clearAllReminders()
        userSettingsDao.clearSettings()
        fitnessDao.clearAllActivities()
        fitnessDao.clearAllDailySummaries()
        fitnessDao.clearSyncState()
    }
}
