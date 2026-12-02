package com.habitflow.app

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessActivityType
import com.habitflow.app.util.FitnessAnalyticsHelper
import com.habitflow.app.util.FitnessDateRangeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FitnessFeatureTest {

    @Test
    fun `exercise session types map accurately into four fitness categories`() {
        assertEquals(
            FitnessActivityType.WALKING to "Walking",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_WALKING)
        )
        assertEquals(
            FitnessActivityType.WALKING to "Hiking",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_HIKING)
        )
        assertEquals(
            FitnessActivityType.CYCLING to "Cycling",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_BIKING)
        )
        assertEquals(
            FitnessActivityType.RUNNING to "Running",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING)
        )
        assertEquals(
            FitnessActivityType.OTHER to "Yoga",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_YOGA)
        )
        assertEquals(
            FitnessActivityType.OTHER to "Strength Training",
            FitnessAnalyticsHelper.mapExerciseType(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING)
        )
    }

    @Test
    fun `friendly source name resolves Google Fit, Samsung Health, Fitbit, and wearables`() {
        assertEquals("Google Fit", FitnessAnalyticsHelper.friendlySourceName("com.google.android.apps.fitness"))
        assertEquals("Samsung Health", FitnessAnalyticsHelper.friendlySourceName("com.sec.android.app.shealth"))
        assertEquals("Fitbit", FitnessAnalyticsHelper.friendlySourceName("com.fitbit.fitbitmobile"))
        assertEquals("Garmin Connect", FitnessAnalyticsHelper.friendlySourceName("com.garmin.android.apps.connectmobile"))
        assertEquals("Strava", FitnessAnalyticsHelper.friendlySourceName("com.strava"))
        assertEquals("Health Connect", FitnessAnalyticsHelper.friendlySourceName("com.google.android.apps.healthdata"))
    }

    @Test
    fun `deduplicateActivities prevents cross-source double counting and keeps richer wearable record`() {
        val start = 1_750_000_000_000L
        val end = start + 30 * 60_000L

        val phoneWalk = FitnessActivityEntity(
            healthConnectId = "hc_phone_1",
            activityType = FitnessActivityType.WALKING,
            title = "Walking",
            date = "2026-06-15",
            startTimeMillis = start,
            endTimeMillis = end,
            durationMinutes = 30,
            distanceMeters = 2400.0,
            caloriesKcal = null,
            avgHeartRateBpm = null,
            sourcePackage = "com.google.android.apps.fitness",
            sourceName = "Google Fit"
        )
        val watchWalk = FitnessActivityEntity(
            healthConnectId = "hc_watch_1",
            activityType = FitnessActivityType.WALKING,
            title = "Walking",
            date = "2026-06-15",
            startTimeMillis = start + 60_000L, // 29/30 min overlap (>= 70%)
            endTimeMillis = end,
            durationMinutes = 29,
            distanceMeters = 2450.0,
            caloriesKcal = 155.0,
            avgHeartRateBpm = 108.0,
            sourcePackage = "com.sec.android.app.shealth",
            sourceName = "Samsung Health",
            deviceName = "Galaxy Watch"
        )
        val separateCycle = FitnessActivityEntity(
            healthConnectId = "hc_cycle_1",
            activityType = FitnessActivityType.CYCLING,
            title = "Cycling",
            date = "2026-06-15",
            startTimeMillis = end + 3_600_000L,
            endTimeMillis = end + 5_400_000L,
            durationMinutes = 30,
            distanceMeters = 8500.0,
            caloriesKcal = 240.0,
            sourcePackage = "com.strava",
            sourceName = "Strava"
        )
        val duplicateSameId = separateCycle.copy(id = 99L)

        val result = FitnessAnalyticsHelper.deduplicateActivities(
            listOf(phoneWalk, watchWalk, separateCycle, duplicateSameId)
        )

        assertEquals(2, result.size)
        val keptWalk = result.first { it.activityType == FitnessActivityType.WALKING }
        assertEquals("hc_watch_1", keptWalk.healthConnectId)
        assertEquals("Galaxy Watch", keptWalk.deviceName)
        assertEquals(1, result.count { it.activityType == FitnessActivityType.CYCLING })
    }

    @Test
    fun `resolveDateBounds supports Today, This Week, This Month, and reversed Custom dates`() {
        val wednesday = LocalDate.of(2026, 6, 17) // Wednesday

        val todayBounds = FitnessAnalyticsHelper.resolveDateBounds(
            FitnessDateRangeMode.TODAY, "2026-06-01", "2026-06-10", today = wednesday
        )
        assertEquals(wednesday to wednesday, todayBounds)

        val weekBounds = FitnessAnalyticsHelper.resolveDateBounds(
            FitnessDateRangeMode.THIS_WEEK, "2026-06-01", "2026-06-10", today = wednesday, firstDayOfWeek = 1
        )
        assertEquals(LocalDate.of(2026, 6, 15) to wednesday, weekBounds)

        val monthBounds = FitnessAnalyticsHelper.resolveDateBounds(
            FitnessDateRangeMode.THIS_MONTH, "2026-06-01", "2026-06-10", today = wednesday
        )
        assertEquals(LocalDate.of(2026, 6, 1) to wednesday, monthBounds)

        // Swapped custom start/end auto-normalizes without crashing
        val customBounds = FitnessAnalyticsHelper.resolveDateBounds(
            FitnessDateRangeMode.CUSTOM, "2026-06-12", "2026-06-05", today = wednesday
        )
        assertEquals(LocalDate.of(2026, 6, 5) to LocalDate.of(2026, 6, 12), customBounds)
    }

    @Test
    fun `aggregatePeriodStats preserves separate units and never fabricates Heart Points`() {
        val summaries = listOf(
            DailyFitnessSummaryEntity(
                date = "2026-06-15",
                totalSteps = 6500L,
                walkingDistanceMeters = 4200.0,
                cyclingDistanceMeters = 10000.0,
                runningDistanceMeters = 0.0,
                totalExerciseDurationMinutes = 45,
                activeCaloriesKcal = 320.0,
                totalCaloriesKcal = 1950.0,
                avgHeartRateBpm = 72.0,
                minHeartRateBpm = 56L,
                maxHeartRateBpm = 148L,
                heartPoints = null,
                primarySourceName = "Google Fit"
            ),
            DailyFitnessSummaryEntity(
                date = "2026-06-16",
                totalSteps = 9200L,
                walkingDistanceMeters = 5100.0,
                cyclingDistanceMeters = 0.0,
                runningDistanceMeters = 3500.0,
                totalExerciseDurationMinutes = 60,
                activeCaloriesKcal = 480.0,
                totalCaloriesKcal = 2150.0,
                avgHeartRateBpm = 78.0,
                minHeartRateBpm = 54L,
                maxHeartRateBpm = 166L,
                heartPoints = null,
                primarySourceName = "Samsung Health"
            ),
            // Out-of-range record must be excluded
            DailyFitnessSummaryEntity(
                date = "2026-06-01",
                totalSteps = 20000L,
                walkingDistanceMeters = 15000.0
            )
        )

        val stats = FitnessAnalyticsHelper.aggregatePeriodStats(
            summaries = summaries,
            startDate = LocalDate.of(2026, 6, 15),
            endDate = LocalDate.of(2026, 6, 16)
        )

        assertEquals(15700L, stats.totalSteps)
        assertEquals(9300.0, stats.walkingDistanceMeters, 0.01)
        assertEquals(10000.0, stats.cyclingDistanceMeters, 0.01)
        assertEquals(3500.0, stats.runningDistanceMeters, 0.01)
        assertEquals(105, stats.totalExerciseDurationMinutes)
        assertEquals(800.0, stats.activeCaloriesKcal!!, 0.01)
        assertEquals(4100.0, stats.totalCaloriesKcal!!, 0.01)
        assertEquals(75.0, stats.avgHeartRateBpm!!, 0.01)
        assertEquals(54L, stats.minHeartRateBpm)
        assertEquals(166L, stats.maxHeartRateBpm)
        // Heart Points must stay null when unsupported by Health Connect
        assertNull(stats.heartPoints)
        assertEquals(listOf("Google Fit", "Samsung Health"), stats.sources)
    }

    @Test
    fun `Health Connect permissions are strictly read-only and least-privilege`() {
        val core = HealthConnectManager.CORE_READ_PERMISSIONS
        assertEquals(7, core.size)
        assertTrue(core.all { it.contains(".READ_") })
        assertFalse(core.any { it.contains(".WRITE_") })
        assertNotNull(HealthConnectManager.PERM_READ_BACKGROUND)
        assertFalse(core.contains(HealthConnectManager.PERM_READ_BACKGROUND))
    }
}
