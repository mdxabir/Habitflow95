package com.habitflow.app.util

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessActivityType
import java.time.LocalDate
import java.util.Locale

enum class FitnessDateRangeMode(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom")
}

data class FitnessPeriodStats(
    val startDateIso: String,
    val endDateIso: String,
    val totalSteps: Long,
    val walkingDistanceMeters: Double,
    val cyclingDistanceMeters: Double,
    val runningDistanceMeters: Double,
    val totalExerciseDurationMinutes: Int,
    val activeCaloriesKcal: Double?,
    val totalCaloriesKcal: Double?,
    val avgHeartRateBpm: Double?,
    val minHeartRateBpm: Long?,
    val maxHeartRateBpm: Long?,
    val heartPoints: Double?,
    val heartPointsSource: String?,
    val sources: List<String>,
    val dailySeries: List<DailyFitnessSummaryEntity>
)

object FitnessAnalyticsHelper {

    /**
     * Maps official Health Connect ExerciseSessionRecord types into HabitFlow's 4 categories.
     */
    fun mapExerciseType(hcExerciseType: Int): Pair<String, String> = when (hcExerciseType) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING ->
            FitnessActivityType.WALKING to "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING ->
            FitnessActivityType.WALKING to "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING ->
            FitnessActivityType.CYCLING to "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY ->
            FitnessActivityType.CYCLING to "Stationary Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING ->
            FitnessActivityType.RUNNING to "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL ->
            FitnessActivityType.RUNNING to "Treadmill Running"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING ->
            FitnessActivityType.OTHER to "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA ->
            FitnessActivityType.OTHER to "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER ->
            FitnessActivityType.OTHER to "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING ->
            FitnessActivityType.OTHER to "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS ->
            FitnessActivityType.OTHER to "Calisthenics"
        ExerciseSessionRecord.EXERCISE_TYPE_SOCCER ->
            FitnessActivityType.OTHER to "Football / Soccer"
        ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON ->
            FitnessActivityType.OTHER to "Badminton"
        else ->
            FitnessActivityType.OTHER to "Exercise"
    }

    /**
     * Resolves well-known fitness source package names into clean human-readable names.
     */
    fun friendlySourceName(packageName: String, fallbackAppLabel: String? = null): String {
        val pkg = packageName.trim().lowercase(Locale.US)
        return when {
            pkg == "com.google.android.apps.fitness" -> "Google Fit"
            pkg == "com.sec.android.app.shealth" -> "Samsung Health"
            pkg == "com.fitbit.fitbitmobile" -> "Fitbit"
            pkg.contains("garmin") -> "Garmin Connect"
            pkg.contains("strava") -> "Strava"
            pkg.contains("nike") -> "Nike Run Club"
            pkg.contains("mi.health") || pkg.contains("xiaomi") || pkg.contains("zepp") -> "Mi Fitness / Zepp"
            pkg.contains("huawei.health") -> "Huawei Health"
            pkg.contains("polar") -> "Polar Flow"
            pkg.contains("suunto") -> "Suunto"
            pkg.contains("whoop") -> "WHOOP"
            pkg.contains("oura") -> "Oura"
            pkg == "com.google.android.apps.healthdata" -> "Health Connect"
            !fallbackAppLabel.isNullOrBlank() -> fallbackAppLabel
            packageName.isNotBlank() -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            else -> "Health Connect Source"
        }
    }

    /**
     * Deduplicates overlapping exercise sessions originating from different sources
     * (e.g., phone + wearable or Google Fit + another app) to prevent double-counting.
     *
     * Two records of the same activityType with >= 70% overlap of the shorter duration
     * are merged by keeping the richer record (more telemetry fields or wearable device metadata).
     */
    fun deduplicateActivities(activities: List<FitnessActivityEntity>): List<FitnessActivityEntity> {
        if (activities.size <= 1) return activities

        // First collapse identical Health Connect IDs
        val uniqueById = activities.associateBy { it.healthConnectId }.values
            .sortedBy { it.startTimeMillis }

        val kept = mutableListOf<FitnessActivityEntity>()
        for (candidate in uniqueById) {
            val overlapIndex = kept.indexOfFirst { existing ->
                existing.activityType == candidate.activityType &&
                    overlapRatio(
                        existing.startTimeMillis, existing.endTimeMillis,
                        candidate.startTimeMillis, candidate.endTimeMillis
                    ) >= 0.70
            }
            if (overlapIndex == -1) {
                kept.add(candidate)
            } else {
                val existing = kept[overlapIndex]
                if (richnessScore(candidate) > richnessScore(existing)) {
                    kept[overlapIndex] = candidate
                }
            }
        }
        return kept.sortedByDescending { it.startTimeMillis }
    }

    private fun overlapRatio(startA: Long, endA: Long, startB: Long, endB: Long): Double {
        val overlapStart = maxOf(startA, startB)
        val overlapEnd = minOf(endA, endB)
        val overlap = (overlapEnd - overlapStart).coerceAtLeast(0L)
        if (overlap == 0L) return 0.0
        val minDuration = minOf(
            (endA - startA).coerceAtLeast(1L),
            (endB - startB).coerceAtLeast(1L)
        )
        return overlap.toDouble() / minDuration.toDouble()
    }

    private fun richnessScore(item: FitnessActivityEntity): Int {
        var score = 0
        if (item.distanceMeters != null && item.distanceMeters > 0) score += 3
        if (item.caloriesKcal != null && item.caloriesKcal > 0) score += 2
        if (item.avgHeartRateBpm != null && item.avgHeartRateBpm > 0) score += 3
        if (item.avgSpeedMps != null && item.avgSpeedMps > 0) score += 1
        if (!item.deviceName.isNullOrBlank()) score += 2
        return score
    }

    /**
     * Resolves date range bounds for Today, This Week, This Month, or Custom Date Range.
     */
    fun resolveDateBounds(
        mode: FitnessDateRangeMode,
        customStartIso: String,
        customEndIso: String,
        today: LocalDate = LocalDate.now(),
        firstDayOfWeek: Int = 1
    ): Pair<LocalDate, LocalDate> {
        return when (mode) {
            FitnessDateRangeMode.TODAY -> today to today
            FitnessDateRangeMode.THIS_WEEK -> {
                val start = DateUtils.startOfWeek(today, firstDayOfWeek)
                start to today
            }
            FitnessDateRangeMode.THIS_MONTH -> {
                today.withDayOfMonth(1) to today
            }
            FitnessDateRangeMode.CUSTOM -> {
                val s = DateUtils.parseIso(customStartIso)
                val e = DateUtils.parseIso(customEndIso)
                if (s.isAfter(e)) e to s else s to e
            }
        }
    }

    /**
     * Computes aggregated period metrics while keeping every measurement unit strictly separate.
     */
    fun aggregatePeriodStats(
        summaries: List<DailyFitnessSummaryEntity>,
        startDate: LocalDate,
        endDate: LocalDate
    ): FitnessPeriodStats {
        val startIso = DateUtils.toIso(startDate)
        val endIso = DateUtils.toIso(endDate)
        val inRange = summaries
            .filter { it.date in startIso..endIso }
            .sortedBy { it.date }

        val activeCals = inRange.mapNotNull { it.activeCaloriesKcal }
        val totalCals = inRange.mapNotNull { it.totalCaloriesKcal }
        val avgHrs = inRange.mapNotNull { it.avgHeartRateBpm }
        val minHrs = inRange.mapNotNull { it.minHeartRateBpm }
        val maxHrs = inRange.mapNotNull { it.maxHeartRateBpm }
        val hpList = inRange.mapNotNull { it.heartPoints }
        val hpSource = inRange.firstOrNull { !it.heartPointsSource.isNullOrBlank() }?.heartPointsSource

        val sources = inRange
            .map { it.primarySourceName }
            .filter { it.isNotBlank() }
            .distinct()

        return FitnessPeriodStats(
            startDateIso = startIso,
            endDateIso = endIso,
            totalSteps = inRange.sumOf { it.totalSteps },
            walkingDistanceMeters = inRange.sumOf { it.walkingDistanceMeters },
            cyclingDistanceMeters = inRange.sumOf { it.cyclingDistanceMeters },
            runningDistanceMeters = inRange.sumOf { it.runningDistanceMeters },
            totalExerciseDurationMinutes = inRange.sumOf { it.totalExerciseDurationMinutes },
            activeCaloriesKcal = if (activeCals.isEmpty()) null else activeCals.sum(),
            totalCaloriesKcal = if (totalCals.isEmpty()) null else totalCals.sum(),
            avgHeartRateBpm = if (avgHrs.isEmpty()) null else avgHrs.average(),
            minHeartRateBpm = minHrs.minOrNull(),
            maxHeartRateBpm = maxHrs.maxOrNull(),
            heartPoints = if (hpList.isEmpty()) null else hpList.sum(),
            heartPointsSource = hpSource,
            sources = sources,
            dailySeries = inRange
        )
    }

    fun formatDistanceKm(meters: Double?): String {
        if (meters == null || meters <= 0.0) return "0.00 km"
        val km = meters / 1000.0
        return String.format(Locale.US, "%.2f km", km)
    }

    fun formatCalories(kcal: Double?): String {
        if (kcal == null || kcal <= 0.0) return "—"
        return "${kcal.toInt()} kcal"
    }

    fun formatHeartRate(bpm: Double?): String {
        if (bpm == null || bpm <= 0.0) return "Not available"
        return "${bpm.toInt()} bpm"
    }
}
