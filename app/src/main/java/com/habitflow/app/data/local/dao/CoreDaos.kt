package com.habitflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.UserSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalahDao {
    @Query("SELECT * FROM salah_logs ORDER BY date DESC")
    fun observeAllSalahLogs(): Flow<List<SalahLogEntity>>

    @Query("SELECT * FROM salah_logs ORDER BY date DESC")
    suspend fun getAllSalahLogsSync(): List<SalahLogEntity>

    @Query("SELECT * FROM salah_logs WHERE date = :date")
    fun observeSalahLogsForDate(date: String): Flow<List<SalahLogEntity>>

    @Query("SELECT * FROM salah_logs WHERE date = :date AND prayerName = :prayerName LIMIT 1")
    suspend fun getSalahLog(date: String, prayerName: String): SalahLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSalahLog(log: SalahLogEntity): Long

    @Query("DELETE FROM salah_logs WHERE date = :date AND prayerName = :prayerName")
    suspend fun deleteSalahLog(date: String, prayerName: String)

    @Query("DELETE FROM salah_logs")
    suspend fun clearAllSalahLogs()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun observeAllEntries(): Flow<List<JournalEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    suspend fun getAllEntriesSync(): List<JournalEntity>

    @Query("SELECT * FROM journal_entries WHERE date = :date LIMIT 1")
    suspend fun getEntryByDate(date: String): JournalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntity): Long

    @Delete
    suspend fun deleteEntry(entry: JournalEntity)

    @Query("DELETE FROM journal_entries")
    suspend fun clearAllEntries()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY type ASC, hour ASC, minute ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY id ASC")
    suspend fun getAllRemindersSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE enabled = 1")
    suspend fun getEnabledRemindersSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE type = :type AND referenceId = :referenceId")
    suspend fun getRemindersByReference(type: String, referenceId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE type = :type AND subType = :subType LIMIT 1")
    suspend fun getReminderByTypeAndSubType(type: String, subType: String): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM reminders WHERE type = :type AND referenceId = :referenceId")
    suspend fun deleteRemindersByReference(type: String, referenceId: Long)

    @Query("DELETE FROM reminders")
    suspend fun clearAllReminders()
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsSync(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)

    @Query("DELETE FROM user_settings")
    suspend fun clearSettings()
}
