package com.habitflow.app.data.fitness

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessActivityType
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.FitnessAnalyticsHelper
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.reflect.KClass

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_OR_INSTALL_REQUIRED,
    UNAVAILABLE
}

data class HealthPermissionItem(
    val permission: String,
    val title: String,
    val description: String,
    val isOptional: Boolean = false
)

sealed class FitnessSyncOutcome {
    data class Success(
        val activities: List<FitnessActivityEntity>,
        val deletedHealthConnectIds: List<String>,
        val dailySummaries: List<DailyFitnessSummaryEntity>,
        val nextChangesToken: String?,
        val grantedPermissions: Set<String>,
        val hasAnyData: Boolean,
        val isIncremental: Boolean
    ) : FitnessSyncOutcome()

    data class PermissionRevoked(val grantedPermissions: Set<String>) : FitnessSyncOutcome()
    data class Unavailable(val availability: HealthConnectAvailability) : FitnessSyncOutcome()
    data class Error(val message: String) : FitnessSyncOutcome()
}

class HealthConnectManager(private val context: Context) {

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val PERM_READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val PERM_READ_DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
        val PERM_READ_ACTIVE_CALORIES = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        val PERM_READ_TOTAL_CALORIES = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val PERM_READ_EXERCISE = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val PERM_READ_HEART_RATE = HealthPermission.getReadPermission(HeartRateRecord::class)
        val PERM_READ_SPEED = HealthPermission.getReadPermission(SpeedRecord::class)
        val PERM_READ_BACKGROUND = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND

        /**
         * Strictly scoped read-only permissions matching displayed Fitness metrics.
         */
        val CORE_READ_PERMISSIONS: Set<String> = setOf(
            PERM_READ_STEPS,
            PERM_READ_DISTANCE,
            PERM_READ_ACTIVE_CALORIES,
            PERM_READ_TOTAL_CALORIES,
            PERM_READ_EXERCISE,
            PERM_READ_HEART_RATE,
            PERM_READ_SPEED
        )

        val PERMISSION_ITEMS: List<HealthPermissionItem> = listOf(
            HealthPermissionItem(PERM_READ_STEPS, "Steps", "Daily step counts and weekly/monthly trends"),
            HealthPermissionItem(PERM_READ_DISTANCE, "Distance", "Walking, cycling, and running distances"),
            HealthPermissionItem(PERM_READ_ACTIVE_CALORIES, "Active Calories", "Active energy burned during workouts"),
            HealthPermissionItem(PERM_READ_TOTAL_CALORIES, "Total Calories", "Total daily calories burned when available"),
            HealthPermissionItem(PERM_READ_EXERCISE, "Exercise Sessions", "Walking, cycling, running, and other workouts"),
            HealthPermissionItem(PERM_READ_HEART_RATE, "Heart Rate", "Average and min/max heart rate when recorded"),
            HealthPermissionItem(PERM_READ_SPEED, "Speed", "Average movement speed during workouts when available", isOptional = true),
            HealthPermissionItem(PERM_READ_BACKGROUND, "Background Read", "Optional periodic background refresh via WorkManager", isOptional = true)
        )
    }

    fun checkAvailability(): HealthConnectAvailability {
        return runCatching {
            when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        }.getOrDefault(HealthConnectAvailability.UNAVAILABLE)
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    }

    fun isBackgroundReadSupported(): Boolean {
        val client = getClientOrNull() ?: return false
        return runCatching {
            client.features.getFeatureStatus(
                HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
            ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())
    }

    fun hasAnyCorePermission(granted: Set<String>): Boolean =
        granted.any { it in CORE_READ_PERMISSIONS }

    fun hasBackgroundReadPermission(granted: Set<String>): Boolean =
        PERM_READ_BACKGROUND in granted

    fun buildOpenHealthConnectSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        } else {
            context.packageManager.getLaunchIntentForPackage(PROVIDER_PACKAGE_NAME)
                ?: Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildInstallHealthConnectIntent(): Intent {
        val uriString =
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openHealthConnectSettings(): Boolean {
        return runCatching {
            context.startActivity(buildOpenHealthConnectSettingsIntent())
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    fun openInstallHealthConnect(): Boolean {
        return runCatching {
            context.startActivity(buildInstallHealthConnectIntent())
            true
        }.getOrElse {
            runCatching {
                val web = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(web)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Synchronizes fitness data from on-device Health Connect storage.
     * Supports incremental change tokens when available, handles deletions/updates,
     * uses official aggregate() APIs for cumulative metrics to avoid cross-source double-counting,
     * and never invents records when no data exists.
     */
    suspend fun syncFitnessData(
        existingChangesToken: String?,
        daysBack: Int = 30
    ): FitnessSyncOutcome {
        val availability = checkAvailability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return FitnessSyncOutcome.Unavailable(availability)
        }
        val client = getClientOrNull()
            ?: return FitnessSyncOutcome.Unavailable(HealthConnectAvailability.UNAVAILABLE)

        val granted = getGrantedPermissions()
        if (!hasAnyCorePermission(granted)) {
            return FitnessSyncOutcome.PermissionRevoked(granted)
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        return try {
            val deletedIds = mutableListOf<String>()
            val affectedDates = mutableSetOf<LocalDate>()
            var useFullRefresh = existingChangesToken.isNullOrBlank()
            var nextToken: String? = existingChangesToken

            // Attempt incremental Changes API when we have a prior token
            if (!useFullRefresh && existingChangesToken != null) {
                var currentToken: String? = existingChangesToken
                var hasMore = true
                while (hasMore) {
                    val tokenToFetch = currentToken ?: break
                    val response = client.getChanges(tokenToFetch)
                    if (response.changesTokenExpired) {
                        useFullRefresh = true
                        affectedDates.clear()
                        deletedIds.clear()
                        break
                    }
                    response.changes.forEach { change ->
                        when (change) {
                            is DeletionChange -> {
                                deletedIds.add(change.recordId)
                                // Refresh recent 7 days to ensure deleted record totals update
                                (0..6).forEach { affectedDates.add(today.minusDays(it.toLong())) }
                            }
                            is UpsertionChange -> {
                                extractRecordDate(change.record, zone)?.let { affectedDates.add(it) }
                            }
                        }
                    }
                    currentToken = response.nextChangesToken
                    hasMore = response.hasMore && !currentToken.isNullOrBlank()
                }
                if (!useFullRefresh) {
                    nextToken = currentToken
                    // Always include today so ongoing step/distance changes stay fresh
                    affectedDates.add(today)
                }
            }

            if (useFullRefresh) {
                val safeDays = daysBack.coerceIn(1, 30)
                for (offset in 0 until safeDays) {
                    affectedDates.add(today.minusDays(offset.toLong()))
                }
                nextToken = requestFreshChangesToken(client, granted)
            }

            // Read & enrich exercise sessions across the affected date window
            val minDate = affectedDates.minOrNull() ?: today
            val maxDate = affectedDates.maxOrNull() ?: today
            val rangeStart = minDate.atStartOfDay(zone).toInstant()
            val rangeEnd = maxDate.plusDays(1).atStartOfDay(zone).toInstant()

            val rawActivities = if (PERM_READ_EXERCISE in granted) {
                readExerciseSessions(client, granted, rangeStart, rangeEnd, zone)
            } else {
                emptyList()
            }
            val deduplicatedActivities = FitnessAnalyticsHelper.deduplicateActivities(rawActivities)
            val activitiesByDate = deduplicatedActivities.groupBy { it.date }

            // Compute daily summaries using official Health Connect aggregate() for cumulative metrics
            val summaries = mutableListOf<DailyFitnessSummaryEntity>()
            for (date in affectedDates.sorted()) {
                val summary = readDailySummary(
                    client = client,
                    granted = granted,
                    date = date,
                    zone = zone,
                    dayActivities = activitiesByDate[DateUtils.toIso(date)].orEmpty()
                )
                if (summary != null) {
                    summaries.add(summary)
                }
            }

            val hasAnyData = deduplicatedActivities.isNotEmpty() || summaries.isNotEmpty()
            FitnessSyncOutcome.Success(
                activities = deduplicatedActivities,
                deletedHealthConnectIds = deletedIds.distinct(),
                dailySummaries = summaries,
                nextChangesToken = nextToken,
                grantedPermissions = granted,
                hasAnyData = hasAnyData,
                isIncremental = !useFullRefresh
            )
        } catch (e: SecurityException) {
            FitnessSyncOutcome.PermissionRevoked(getGrantedPermissions())
        } catch (e: RemoteException) {
            FitnessSyncOutcome.Error("Health Connect service communication failed. Please try again.")
        } catch (e: IOException) {
            FitnessSyncOutcome.Error("Unable to read local Health Connect storage right now.")
        } catch (e: IllegalStateException) {
            FitnessSyncOutcome.Error(e.message ?: "Health Connect is currently unavailable.")
        } catch (e: Exception) {
            FitnessSyncOutcome.Error(e.message ?: "Unexpected error while refreshing fitness data.")
        }
    }

    private suspend fun requestFreshChangesToken(
        client: HealthConnectClient,
        granted: Set<String>
    ): String? {
        val types = mutableSetOf<KClass<out Record>>()
        if (PERM_READ_STEPS in granted) types.add(StepsRecord::class)
        if (PERM_READ_DISTANCE in granted) types.add(DistanceRecord::class)
        if (PERM_READ_ACTIVE_CALORIES in granted) types.add(ActiveCaloriesBurnedRecord::class)
        if (PERM_READ_TOTAL_CALORIES in granted) types.add(TotalCaloriesBurnedRecord::class)
        if (PERM_READ_EXERCISE in granted) types.add(ExerciseSessionRecord::class)
        if (PERM_READ_HEART_RATE in granted) types.add(HeartRateRecord::class)
        if (PERM_READ_SPEED in granted) types.add(SpeedRecord::class)
        if (types.isEmpty()) return null
        return runCatching {
            client.getChangesToken(ChangesTokenRequest(recordTypes = types))
        }.getOrNull()
    }

    private fun extractRecordDate(record: Record, zone: ZoneId): LocalDate? {
        val instant: Instant = when (record) {
            is StepsRecord -> record.startTime
            is DistanceRecord -> record.startTime
            is ActiveCaloriesBurnedRecord -> record.startTime
            is TotalCaloriesBurnedRecord -> record.startTime
            is ExerciseSessionRecord -> record.startTime
            is HeartRateRecord -> record.startTime
            is SpeedRecord -> record.startTime
            else -> return null
        }
        return instant.atZone(zone).toLocalDate()
    }

    private suspend fun readExerciseSessions(
        client: HealthConnectClient,
        granted: Set<String>,
        startInstant: Instant,
        endInstant: Instant,
        zone: ZoneId
    ): List<FitnessActivityEntity> {
        val results = mutableListOf<FitnessActivityEntity>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant),
                    pageToken = pageToken
                )
            )
            for (session in response.records) {
                val (category, defaultTitle) = FitnessAnalyticsHelper.mapExerciseType(session.exerciseType)
                val durationMin = Duration.between(session.startTime, session.endTime)
                    .toMinutes().toInt().coerceAtLeast(1)

                // Query aggregated telemetry within the session window when permissions exist
                val sessionFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                var sessionDistance: Double? = null
                var sessionCalories: Double? = null
                var sessionAvgHr: Double? = null
                var sessionAvgSpeed: Double? = null

                val sessionMetrics = buildSet {
                    if (PERM_READ_DISTANCE in granted) add(DistanceRecord.DISTANCE_TOTAL)
                    if (PERM_READ_ACTIVE_CALORIES in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                    if (PERM_READ_HEART_RATE in granted) add(HeartRateRecord.BPM_AVG)
                    if (PERM_READ_SPEED in granted) add(SpeedRecord.SPEED_AVG)
                }
                if (sessionMetrics.isNotEmpty()) {
                    runCatching {
                        val agg = client.aggregate(
                            AggregateRequest(
                                metrics = sessionMetrics,
                                timeRangeFilter = sessionFilter
                            )
                        )
                        sessionDistance = agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters
                        sessionCalories = agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
                        sessionAvgHr = agg[HeartRateRecord.BPM_AVG]?.toDouble()
                        sessionAvgSpeed = agg[SpeedRecord.SPEED_AVG]?.inMetersPerSecond
                    }
                }

                val pkg = session.metadata.dataOrigin.packageName
                val appLabel = resolveAppLabel(pkg)
                val device = session.metadata.device?.let { dev ->
                    listOfNotNull(dev.manufacturer, dev.model)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { null }
                }

                results.add(
                    FitnessActivityEntity(
                        healthConnectId = session.metadata.id,
                        activityType = category,
                        title = session.title?.takeIf { it.isNotBlank() } ?: defaultTitle,
                        date = DateUtils.toIso(session.startTime.atZone(zone).toLocalDate()),
                        startTimeMillis = session.startTime.toEpochMilli(),
                        endTimeMillis = session.endTime.toEpochMilli(),
                        durationMinutes = durationMin,
                        distanceMeters = sessionDistance,
                        caloriesKcal = sessionCalories,
                        avgHeartRateBpm = sessionAvgHr,
                        avgSpeedMps = sessionAvgSpeed,
                        sourcePackage = pkg,
                        sourceName = FitnessAnalyticsHelper.friendlySourceName(pkg, appLabel),
                        deviceName = device,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            pageToken = response.pageToken
        } while (!pageToken.isNullOrEmpty())

        return results
    }

    private suspend fun readDailySummary(
        client: HealthConnectClient,
        granted: Set<String>,
        date: LocalDate,
        zone: ZoneId,
        dayActivities: List<FitnessActivityEntity>
    ): DailyFitnessSummaryEntity? {
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        val filter = TimeRangeFilter.between(start, end)

        val metrics = buildSet {
            if (PERM_READ_STEPS in granted) add(StepsRecord.COUNT_TOTAL)
            if (PERM_READ_DISTANCE in granted) add(DistanceRecord.DISTANCE_TOTAL)
            if (PERM_READ_ACTIVE_CALORIES in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (PERM_READ_TOTAL_CALORIES in granted) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            if (PERM_READ_HEART_RATE in granted) {
                add(HeartRateRecord.BPM_AVG)
                add(HeartRateRecord.BPM_MIN)
                add(HeartRateRecord.BPM_MAX)
            }
        }

        var steps = 0L
        var totalDistanceMeters = 0.0
        var activeCalories: Double? = null
        var totalCalories: Double? = null
        var avgHr: Double? = null
        var minHr: Long? = null
        var maxHr: Long? = null
        val originPackages = linkedSetOf<String>()

        if (metrics.isNotEmpty()) {
            val agg = client.aggregate(AggregateRequest(metrics = metrics, timeRangeFilter = filter))
            steps = agg[StepsRecord.COUNT_TOTAL] ?: 0L
            totalDistanceMeters = agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
            activeCalories = agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
            totalCalories = agg[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories
            avgHr = agg[HeartRateRecord.BPM_AVG]?.toDouble()
            minHr = agg[HeartRateRecord.BPM_MIN]
            maxHr = agg[HeartRateRecord.BPM_MAX]
            agg.dataOrigins.forEach { originPackages.add(it.packageName) }
        }

        dayActivities.forEach { if (it.sourcePackage.isNotBlank()) originPackages.add(it.sourcePackage) }

        val cyclingDist = dayActivities
            .filter { it.activityType == FitnessActivityType.CYCLING }
            .sumOf { it.distanceMeters ?: 0.0 }
        val runningDist = dayActivities
            .filter { it.activityType == FitnessActivityType.RUNNING }
            .sumOf { it.distanceMeters ?: 0.0 }
        val sessionWalkDist = dayActivities
            .filter { it.activityType == FitnessActivityType.WALKING }
            .sumOf { it.distanceMeters ?: 0.0 }

        // Ambient daily distance minus cycling & running sessions represents walking distance,
        // never falling below explicit walking session distance.
        val ambientWalk = (totalDistanceMeters - cyclingDist - runningDist).coerceAtLeast(0.0)
        val walkingDist = maxOf(sessionWalkDist, ambientWalk)
        val exerciseDurationMin = dayActivities.sumOf { it.durationMinutes }

        val hasAnyMetric = steps > 0L ||
            totalDistanceMeters > 0.0 ||
            exerciseDurationMin > 0 ||
            (activeCalories ?: 0.0) > 0.0 ||
            (totalCalories ?: 0.0) > 0.0 ||
            avgHr != null

        if (!hasAnyMetric) return null

        val primaryPkg = originPackages.firstOrNull().orEmpty()
        val primarySource = if (primaryPkg.isNotBlank()) {
            FitnessAnalyticsHelper.friendlySourceName(primaryPkg, resolveAppLabel(primaryPkg))
        } else {
            dayActivities.firstOrNull()?.sourceName ?: "Health Connect"
        }

        return DailyFitnessSummaryEntity(
            date = DateUtils.toIso(date),
            totalSteps = steps,
            walkingDistanceMeters = walkingDist,
            cyclingDistanceMeters = cyclingDist,
            runningDistanceMeters = runningDist,
            totalDistanceMeters = maxOf(totalDistanceMeters, walkingDist + cyclingDist + runningDist),
            totalExerciseDurationMinutes = exerciseDurationMin,
            activeCaloriesKcal = activeCalories,
            totalCaloriesKcal = totalCalories,
            avgHeartRateBpm = avgHr,
            minHeartRateBpm = minHr,
            maxHeartRateBpm = maxHr,
            // Heart Points are Google Fit-specific and NOT provided by Health Connect; never fabricate.
            heartPoints = null,
            heartPointsSource = null,
            primarySourceName = primarySource,
            sourcePackagesCsv = originPackages.joinToString(","),
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun resolveAppLabel(packageName: String): String? {
        if (packageName.isBlank()) return null
        return runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrNull()
    }
}
