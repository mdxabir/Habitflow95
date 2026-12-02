package com.habitflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object FitnessActivityType {
    const val WALKING = "WALKING"
    const val CYCLING = "CYCLING"
    const val RUNNING = "RUNNING"
    const val OTHER = "OTHER"

    val allCategories = listOf(WALKING, CYCLING, RUNNING, OTHER)

    fun displayName(type: String): String = when (type) {
        WALKING -> "Walking"
        CYCLING -> "Cycling"
        RUNNING -> "Running"
        else -> "Other Exercises"
    }
}

object FitnessSyncStatus {
    const val IDLE = "IDLE"
    const val SYNCING = "SYNCING"
    const val SUCCESS = "SUCCESS"
    const val NO_DATA = "NO_DATA"
    const val PERMISSION_REVOKED = "PERMISSION_REVOKED"
    const val UNAVAILABLE = "UNAVAILABLE"
    const val ERROR = "ERROR"
}

@Entity(
    tableName = "fitness_activities",
    indices = [
        Index(value = ["healthConnectId"], unique = true),
        Index(value = ["date"]),
        Index(value = ["activityType"]),
        Index(value = ["startTimeMillis"])
    ]
)
data class FitnessActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val healthConnectId: String,
    val activityType: String, // WALKING, CYCLING, RUNNING, OTHER
    val title: String,
    val date: String, // yyyy-MM-dd
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMinutes: Int,
    val distanceMeters: Double? = null,
    val caloriesKcal: Double? = null,
    val avgHeartRateBpm: Double? = null,
    val avgSpeedMps: Double? = null,
    val sourcePackage: String = "",
    val sourceName: String = "Health Connect",
    val deviceName: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_fitness_summaries")
data class DailyFitnessSummaryEntity(
    @PrimaryKey val date: String, // yyyy-MM-dd
    val totalSteps: Long = 0L,
    val walkingDistanceMeters: Double = 0.0,
    val cyclingDistanceMeters: Double = 0.0,
    val runningDistanceMeters: Double = 0.0,
    val totalDistanceMeters: Double = 0.0,
    val totalExerciseDurationMinutes: Int = 0,
    val activeCaloriesKcal: Double? = null,
    val totalCaloriesKcal: Double? = null,
    val avgHeartRateBpm: Double? = null,
    val minHeartRateBpm: Long? = null,
    val maxHeartRateBpm: Long? = null,
    // Heart Points are Google Fit-specific; keep null unless explicitly provided by a supported source.
    val heartPoints: Double? = null,
    val heartPointsSource: String? = null,
    val primarySourceName: String = "",
    val sourcePackagesCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fitness_sync_state")
data class FitnessSyncStateEntity(
    @PrimaryKey val id: Int = 1,
    val isConnected: Boolean = false,
    val changesToken: String? = null,
    val lastSyncTimeMillis: Long? = null,
    val lastSyncStatus: String = FitnessSyncStatus.IDLE,
    val lastErrorMessage: String? = null,
    val grantedPermissionsCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
