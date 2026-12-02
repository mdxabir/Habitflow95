package com.habitflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.TESRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // --- TES (Textbook Study) ---
    @Query("SELECT * FROM tes_records ORDER BY date DESC, createdAt DESC")
    fun observeAllTESRecords(): Flow<List<TESRecordEntity>>

    @Query("SELECT * FROM tes_records ORDER BY date DESC, createdAt DESC")
    suspend fun getAllTESRecordsSync(): List<TESRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTESRecord(record: TESRecordEntity): Long

    @Update
    suspend fun updateTESRecord(record: TESRecordEntity)

    @Delete
    suspend fun deleteTESRecord(record: TESRecordEntity)

    @Query("DELETE FROM tes_records")
    suspend fun clearAllTESRecords()

    // --- OBS: SLY (From Syllabus) ---
    @Query("SELECT * FROM sly_books ORDER BY status ASC, createdAt DESC")
    fun observeAllSLYBooks(): Flow<List<SLYBookEntity>>

    @Query("SELECT * FROM sly_books ORDER BY createdAt DESC")
    suspend fun getAllSLYBooksSync(): List<SLYBookEntity>

    @Query("SELECT * FROM sly_books WHERE id = :id LIMIT 1")
    suspend fun getSLYBookById(id: Long): SLYBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSLYBook(book: SLYBookEntity): Long

    @Update
    suspend fun updateSLYBook(book: SLYBookEntity)

    @Delete
    suspend fun deleteSLYBook(book: SLYBookEntity)

    @Query("SELECT * FROM sly_reading_logs ORDER BY date DESC, createdAt DESC")
    fun observeAllSLYLogs(): Flow<List<SLYReadingLogEntity>>

    @Query("SELECT * FROM sly_reading_logs ORDER BY date DESC, createdAt DESC")
    suspend fun getAllSLYLogsSync(): List<SLYReadingLogEntity>

    @Query("SELECT * FROM sly_reading_logs WHERE bookId = :bookId ORDER BY date DESC, createdAt DESC")
    suspend fun getSLYLogsForBookSync(bookId: Long): List<SLYReadingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSLYLog(log: SLYReadingLogEntity): Long

    @Delete
    suspend fun deleteSLYLog(log: SLYReadingLogEntity)

    @Query("DELETE FROM sly_reading_logs")
    suspend fun clearAllSLYLogs()

    @Query("DELETE FROM sly_books")
    suspend fun clearAllSLYBooks()

    // --- OBS: ETC (Other Books) ---
    @Query("SELECT * FROM etc_books ORDER BY status ASC, createdAt DESC")
    fun observeAllETCBooks(): Flow<List<ETCBookEntity>>

    @Query("SELECT * FROM etc_books ORDER BY createdAt DESC")
    suspend fun getAllETCBooksSync(): List<ETCBookEntity>

    @Query("SELECT * FROM etc_books WHERE id = :id LIMIT 1")
    suspend fun getETCBookById(id: Long): ETCBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertETCBook(book: ETCBookEntity): Long

    @Update
    suspend fun updateETCBook(book: ETCBookEntity)

    @Delete
    suspend fun deleteETCBook(book: ETCBookEntity)

    @Query("SELECT * FROM etc_reading_logs ORDER BY date DESC, createdAt DESC")
    fun observeAllETCLogs(): Flow<List<ETCReadingLogEntity>>

    @Query("SELECT * FROM etc_reading_logs ORDER BY date DESC, createdAt DESC")
    suspend fun getAllETCLogsSync(): List<ETCReadingLogEntity>

    @Query("SELECT * FROM etc_reading_logs WHERE bookId = :bookId ORDER BY date DESC, createdAt DESC")
    suspend fun getETCLogsForBookSync(bookId: Long): List<ETCReadingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertETCLog(log: ETCReadingLogEntity): Long

    @Delete
    suspend fun deleteETCLog(log: ETCReadingLogEntity)

    @Query("DELETE FROM etc_reading_logs")
    suspend fun clearAllETCLogs()

    @Query("DELETE FROM etc_books")
    suspend fun clearAllETCBooks()

    // --- SEI: Quran ---
    @Query("SELECT * FROM quran_records ORDER BY date DESC, createdAt DESC")
    fun observeAllQuranRecords(): Flow<List<QuranRecordEntity>>

    @Query("SELECT * FROM quran_records ORDER BY date DESC, createdAt DESC")
    suspend fun getAllQuranRecordsSync(): List<QuranRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranRecord(record: QuranRecordEntity): Long

    @Update
    suspend fun updateQuranRecord(record: QuranRecordEntity)

    @Delete
    suspend fun deleteQuranRecord(record: QuranRecordEntity)

    @Query("DELETE FROM quran_records")
    suspend fun clearAllQuranRecords()

    // --- SEI: Hadith ---
    @Query("SELECT * FROM hadith_records ORDER BY date DESC, createdAt DESC")
    fun observeAllHadithRecords(): Flow<List<HadithRecordEntity>>

    @Query("SELECT * FROM hadith_records ORDER BY date DESC, createdAt DESC")
    suspend fun getAllHadithRecordsSync(): List<HadithRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadithRecord(record: HadithRecordEntity): Long

    @Update
    suspend fun updateHadithRecord(record: HadithRecordEntity)

    @Delete
    suspend fun deleteHadithRecord(record: HadithRecordEntity)

    @Query("DELETE FROM hadith_records")
    suspend fun clearAllHadithRecords()
}
