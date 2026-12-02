package com.habitflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessSyncStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessDao {
    // --- Fitness Activities ---
    @Query("SELECT * FROM fitness_activities ORDER BY startTimeMillis DESC")
    fun observeAllActivities(): Flow<List<FitnessActivityEntity>>

    @Query("SELECT * FROM fitness_activities ORDER BY startTimeMillis DESC")
    suspend fun getAllActivitiesSync(): List<FitnessActivityEntity>

    @Query("SELECT * FROM fitness_activities WHERE date BETWEEN :startDate AND :endDate ORDER BY startTimeMillis DESC")
    suspend fun getActivitiesInRangeSync(startDate: String, endDate: String): List<FitnessActivityEntity>

    @Query("SELECT * FROM fitness_activities WHERE healthConnectId = :hcId LIMIT 1")
    suspend fun getActivityByHealthConnectId(hcId: String): FitnessActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: FitnessActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivities(activities: List<FitnessActivityEntity>)

    @Query("DELETE FROM fitness_activities WHERE healthConnectId = :hcId")
    suspend fun deleteActivityByHealthConnectId(hcId: String)

    @Query("DELETE FROM fitness_activities WHERE date BETWEEN :startDate AND :endDate")
    suspend fun deleteActivitiesInDateRange(startDate: String, endDate: String)

    @Query("DELETE FROM fitness_activities")
    suspend fun clearAllActivities()

    // --- Daily Fitness Summaries ---
    @Query("SELECT * FROM daily_fitness_summaries ORDER BY date DESC")
    fun observeAllDailySummaries(): Flow<List<DailyFitnessSummaryEntity>>

    @Query("SELECT * FROM daily_fitness_summaries ORDER BY date DESC")
    suspend fun getAllDailySummariesSync(): List<DailyFitnessSummaryEntity>

    @Query("SELECT * FROM daily_fitness_summaries WHERE date = :date LIMIT 1")
    suspend fun getDailySummaryByDate(date: String): DailyFitnessSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySummary(summary: DailyFitnessSummaryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySummaries(summaries: List<DailyFitnessSummaryEntity>)

    @Query("DELETE FROM daily_fitness_summaries WHERE date = :date")
    suspend fun deleteDailySummary(date: String)

    @Query("DELETE FROM daily_fitness_summaries")
    suspend fun clearAllDailySummaries()

    // --- Sync State ---
    @Query("SELECT * FROM fitness_sync_state WHERE id = 1 LIMIT 1")
    fun observeSyncState(): Flow<FitnessSyncStateEntity?>

    @Query("SELECT * FROM fitness_sync_state WHERE id = 1 LIMIT 1")
    suspend fun getSyncStateSync(): FitnessSyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncState(state: FitnessSyncStateEntity)

    @Query("DELETE FROM fitness_sync_state")
    suspend fun clearSyncState()
}
