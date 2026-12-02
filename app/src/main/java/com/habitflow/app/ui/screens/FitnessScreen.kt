package com.habitflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.fitness.HealthConnectAvailability
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessActivityType
import com.habitflow.app.data.local.entity.FitnessSyncStatus
import com.habitflow.app.ui.components.BarChartPoint
import com.habitflow.app.ui.components.EmptyStateCard
import com.habitflow.app.ui.components.ForestBarChart
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.ProgressRing
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.FitnessUiState
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.FitnessAnalyticsHelper
import com.habitflow.app.util.FitnessDateRangeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitnessScreen(
    uiState: FitnessUiState,
    onBack: () -> Unit,
    onScreenOpened: () -> Unit,
    onRefresh: () -> Unit,
    onOpenConnectFitness: () -> Unit,
    onSelectDateRangeMode: (FitnessDateRangeMode) -> Unit,
    onSetCustomDateRange: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var distanceChartMode by remember { mutableIntStateOf(0) } // 0 = Walking km, 1 = Cycling km

    LaunchedEffect(Unit) {
        onScreenOpened()
    }

    val stats = uiState.periodStats
    val stepGoal = uiState.dailyStepGoal.coerceAtLeast(1)
    val dayCountInRange = remember(stats.startDateIso, stats.endDateIso) {
        val s = DateUtils.parseIso(stats.startDateIso)
        val e = DateUtils.parseIso(stats.endDateIso)
        (java.time.temporal.ChronoUnit.DAYS.between(s, e).toInt() + 1).coerceAtLeast(1)
    }
    val periodStepTarget = stepGoal.toLong() * dayCountInRange.toLong()
    val stepProgress = (stats.totalSteps.toFloat() / periodStepTarget.toFloat()).coerceIn(0f, 1f)

    val lastSyncFormatted = remember(uiState.syncState.lastSyncTimeMillis) {
        uiState.syncState.lastSyncTimeMillis?.let { millis ->
            val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            zdt.format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault()))
        } ?: "Not synced yet"
    }

    val chartDays = remember(stats.dailySeries) {
        stats.dailySeries.takeLast(7)
    }

    val stepsPoints = remember(chartDays) {
        chartDays.map { d ->
            val date = DateUtils.parseIso(d.date)
            BarChartPoint(
                label = DateUtils.dayShortLabel(date.dayOfWeek.value),
                value = d.totalSteps.toFloat(),
                highlight = d.date == DateUtils.todayIso()
            )
        }
    }

    val walkKmPoints = remember(chartDays) {
        chartDays.map { d ->
            val date = DateUtils.parseIso(d.date)
            BarChartPoint(
                label = DateUtils.dayShortLabel(date.dayOfWeek.value),
                value = (d.walkingDistanceMeters / 1000.0).toFloat(),
                highlight = d.date == DateUtils.todayIso()
            )
        }
    }

    val cycleKmPoints = remember(chartDays) {
        chartDays.map { d ->
            val date = DateUtils.parseIso(d.date)
            BarChartPoint(
                label = DateUtils.dayShortLabel(date.dayOfWeek.value),
                value = (d.cyclingDistanceMeters / 1000.0).toFloat(),
                highlight = d.date == DateUtils.todayIso()
            )
        }
    }

    val durationPoints = remember(chartDays) {
        chartDays.map { d ->
            val date = DateUtils.parseIso(d.date)
            BarChartPoint(
                label = DateUtils.dayShortLabel(date.dayOfWeek.value),
                value = d.totalExerciseDurationMinutes.toFloat(),
                highlight = d.date == DateUtils.todayIso()
            )
        }
    }

    val caloriesPoints = remember(chartDays) {
        chartDays.map { d ->
            val date = DateUtils.parseIso(d.date)
            val kcal = (d.activeCaloriesKcal ?: d.totalCaloriesKcal ?: 0.0).toFloat()
            BarChartPoint(
                label = DateUtils.dayShortLabel(date.dayOfWeek.value),
                value = kcal,
                highlight = d.date == DateUtils.todayIso()
            )
        }
    }

    val activitiesByType = remember(uiState.filteredActivities) {
        uiState.filteredActivities.groupBy { it.activityType }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("fitness_screen")
    ) {
        SubScreenTopBar(
            title = "Fitness",
            subtitle = "Synced via on-device Health Connect",
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshing,
                        modifier = Modifier.testTag("fitness_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh fitness data",
                            tint = tokens.vibrantAccent
                        )
                    }
                    IconButton(
                        onClick = onOpenConnectFitness,
                        modifier = Modifier.testTag("fitness_connect_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = "Connect Fitness Data",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        )

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Connection & Sync Status Card
                item {
                    HealthConnectStatusBanner(
                        uiState = uiState,
                        lastSyncText = lastSyncFormatted,
                        sources = stats.sources,
                        onOpenConnect = onOpenConnectFitness
                    )
                }

                // Period Filter Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitnessDateRangeMode.entries.forEach { mode ->
                            val selected = uiState.dateRangeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (mode == FitnessDateRangeMode.CUSTOM) {
                                        showCustomRangeDialog = true
                                    } else {
                                        onSelectDateRangeMode(mode)
                                    }
                                },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.navActivePill,
                                    selectedLabelColor = tokens.softAccent,
                                    containerColor = tokens.cardSurface,
                                    labelColor = tokens.mutedText
                                ),
                                modifier = Modifier.testTag("fitness_period_${mode.name.lowercase()}")
                            )
                        }
                    }
                    if (uiState.dateRangeMode == FitnessDateRangeMode.CUSTOM) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Range: ${DateUtils.formatShortDate(stats.startDateIso)} – ${DateUtils.formatShortDate(stats.endDateIso)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.softAccent
                        )
                    }
                }

                // Daily / Period Activity Overview Hero Card
                item {
                    SectionHeader(title = "Activity Overview")
                    Spacer(modifier = Modifier.height(8.dp))
                    ForestCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TOTAL STEPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.vibrantAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%,d", stats.totalSteps),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Goal: ${String.format(Locale.US, "%,d", periodStepTarget)} steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = tokens.softAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Exercise: ${DateUtils.formatDuration(stats.totalExerciseDurationMinutes)}",
                                        style = MonoMetricSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            ProgressRing(
                                progress = stepProgress,
                                centerLabel = "${(stepProgress * 100).toInt()}%",
                                centerSubLabel = "Steps",
                                size = 90.dp,
                                strokeWidth = 9.dp
                            )
                        }
                    }
                }

                // Distances (Walking, Cycling, Running — kept strictly separate!)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FitnessMetricTile(
                            label = "Walking",
                            value = FitnessAnalyticsHelper.formatDistanceKm(stats.walkingDistanceMeters),
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            modifier = Modifier.weight(1f)
                        )
                        FitnessMetricTile(
                            label = "Cycling",
                            value = FitnessAnalyticsHelper.formatDistanceKm(stats.cyclingDistanceMeters),
                            icon = Icons.AutoMirrored.Rounded.DirectionsBike,
                            modifier = Modifier.weight(1f)
                        )
                        FitnessMetricTile(
                            label = "Running",
                            value = FitnessAnalyticsHelper.formatDistanceKm(stats.runningDistanceMeters),
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calories, Heart Rate, and Heart Points (honest "Not available" when unsupported)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val calDisplay = when {
                            stats.activeCaloriesKcal != null ->
                                "${stats.activeCaloriesKcal.toInt()} kcal"
                            stats.totalCaloriesKcal != null ->
                                "${stats.totalCaloriesKcal.toInt()} kcal"
                            else -> "Not available"
                        }
                        val calSubtitle = when {
                            stats.activeCaloriesKcal != null && stats.totalCaloriesKcal != null ->
                                "Active • Total ${stats.totalCaloriesKcal.toInt()} kcal"
                            stats.activeCaloriesKcal != null -> "Active calories"
                            stats.totalCaloriesKcal != null -> "Total calories"
                            else -> "No calorie records"
                        }
                        FitnessMetricDetailCard(
                            title = "Calories Burned",
                            value = calDisplay,
                            subtitle = calSubtitle,
                            icon = Icons.Rounded.LocalFireDepartment,
                            modifier = Modifier.weight(1f)
                        )

                        val hrRange = if (stats.minHeartRateBpm != null && stats.maxHeartRateBpm != null) {
                            "Min ${stats.minHeartRateBpm} • Max ${stats.maxHeartRateBpm} bpm"
                        } else {
                            "No heart rate samples"
                        }
                        FitnessMetricDetailCard(
                            title = "Heart Rate",
                            value = FitnessAnalyticsHelper.formatHeartRate(stats.avgHeartRateBpm),
                            subtitle = hrRange,
                            icon = Icons.Rounded.MonitorHeart,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Heart Points Card — NEVER fabricated!
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.navActivePill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Heart Points",
                                        tint = tokens.softAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Heart Points", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (stats.heartPoints != null && !stats.heartPointsSource.isNullOrBlank()) {
                                            "Source: ${stats.heartPointsSource}"
                                        } else {
                                            "Google Fit-specific metric; not provided directly by Health Connect."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                }
                            }
                            Text(
                                text = stats.heartPoints?.let { "${it.toInt()} pts" } ?: "Not available",
                                style = MonoMetricSmall,
                                color = if (stats.heartPoints != null) tokens.vibrantAccent else tokens.mutedText,
                                modifier = Modifier.testTag("heart_points_value")
                            )
                        }
                    }
                }

                // Separate Charts Section (Units strictly separated)
                item {
                    SectionHeader(
                        title = "Fitness Charts",
                        subtitle = "Each unit plotted separately"
                    )
                }

                if (chartDays.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "No fitness history in this range",
                            description = if (uiState.isConnected) {
                                "Records written by Google Fit, wearables, or fitness apps into Health Connect will appear here automatically on refresh."
                            } else {
                                "Connect Health Connect to import your on-device steps, walking, cycling, running, and workout sessions."
                            },
                            actionLabel = if (uiState.isConnected) "Refresh Now" else "Connect Fitness Data",
                            onAction = if (uiState.isConnected) onRefresh else onOpenConnectFitness
                        )
                    }
                } else {
                    item {
                        ForestCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Daily Steps", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(10.dp))
                            ForestBarChart(points = stepsPoints, unitSuffix = "")
                        }
                    }
                    item {
                        ForestCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Distance (km)", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = distanceChartMode == 0,
                                        onClick = { distanceChartMode = 0 },
                                        label = { Text("Walking", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = distanceChartMode == 1,
                                        onClick = { distanceChartMode = 1 },
                                        label = { Text("Cycling", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ForestBarChart(
                                points = if (distanceChartMode == 0) walkKmPoints else cycleKmPoints,
                                unitSuffix = "km"
                            )
                        }
                    }
                    item {
                        ForestCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Exercise Duration (minutes)", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(10.dp))
                            ForestBarChart(points = durationPoints, unitSuffix = "m")
                        }
                    }
                    item {
                        ForestCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Calories Burned (kcal)", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(10.dp))
                            ForestBarChart(points = caloriesPoints, unitSuffix = "")
                        }
                    }
                }

                // 4 Separate Activity Categories
                item {
                    SectionHeader(
                        title = "Activity Categories",
                        subtitle = "Deduplicated across connected sources"
                    )
                }

                FitnessActivityType.allCategories.forEach { category ->
                    item(key = "cat_$category") {
                        val list = activitiesByType[category].orEmpty()
                        ActivityCategoryCard(
                            category = category,
                            activities = list
                        )
                    }
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        CustomDateRangeDialog(
            initialStart = uiState.customStartIso,
            initialEnd = uiState.customEndIso,
            onDismiss = { showCustomRangeDialog = false },
            onApply = { start, end ->
                onSetCustomDateRange(start, end)
                showCustomRangeDialog = false
            }
        )
    }
}

@Composable
private fun HealthConnectStatusBanner(
    uiState: FitnessUiState,
    lastSyncText: String,
    sources: List<String>,
    onOpenConnect: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val statusBadgeLabel: String
    val statusColor = when {
        uiState.availability != HealthConnectAvailability.AVAILABLE -> {
            statusBadgeLabel = "Unavailable"
            tokens.qazaColor
        }
        uiState.syncState.lastSyncStatus == FitnessSyncStatus.PERMISSION_REVOKED -> {
            statusBadgeLabel = "Permission Needed"
            tokens.missedColor
        }
        uiState.isConnected -> {
            statusBadgeLabel = "Connected"
            tokens.vibrantAccent
        }
        else -> {
            statusBadgeLabel = "Not Connected"
            tokens.mutedText
        }
    }

    ForestCard(
        elevated = true,
        onClick = onOpenConnect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Health Connect", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPillBadge(label = statusBadgeLabel, color = statusColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                val detail = when {
                    uiState.availability == HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED ->
                        "Install or update Health Connect from Google Play to sync."
                    uiState.availability == HealthConnectAvailability.UNAVAILABLE ->
                        "Health Connect is not supported on this device."
                    !uiState.hasCorePermissions ->
                        "Tap to review and grant read-only fitness permissions."
                    !uiState.syncState.lastErrorMessage.isNullOrBlank() ->
                        uiState.syncState.lastErrorMessage!!
                    else -> "Last sync: $lastSyncText"
                }
                Text(detail, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                if (sources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sources: ${sources.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.softAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun FitnessMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(contentPadding = PaddingValues(12.dp), modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tokens.vibrantAccent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
    }
}

@Composable
private fun FitnessMetricDetailCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(contentPadding = PaddingValues(14.dp), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
            Icon(icon, contentDescription = null, tint = tokens.softAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, style = MonoMetricMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActivityCategoryCard(
    category: String,
    activities: List<FitnessActivityEntity>
) {
    val tokens = HabitFlowThemeTokens.colors
    val icon = when (category) {
        FitnessActivityType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
        FitnessActivityType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
        FitnessActivityType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
        else -> Icons.Rounded.FitnessCenter
    }
    val totalMin = activities.sumOf { it.durationMinutes }
    val totalDist = activities.mapNotNull { it.distanceMeters }.sum()
    val totalCals = activities.mapNotNull { it.caloriesKcal }.takeIf { it.isNotEmpty() }?.sum()

    ForestCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fitness_category_${category.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.navActivePill),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tokens.vibrantAccent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FitnessActivityType.displayName(category),
                    style = MaterialTheme.typography.titleMedium
                )
                val summary = if (activities.isEmpty()) {
                    "No recorded sessions in selected range"
                } else {
                    buildString {
                        append("${activities.size} session${if (activities.size == 1) "" else "s"}")
                        append(" • ${DateUtils.formatDuration(totalMin)}")
                        if (totalDist > 0.0) append(" • ${FitnessAnalyticsHelper.formatDistanceKm(totalDist)}")
                        if (totalCals != null) append(" • ${totalCals.toInt()} kcal")
                    }
                }
                Text(summary, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
        }

        if (activities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            activities.take(5).forEach { act ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.elevatedSurface)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = act.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPillBadge(
                            label = act.deviceName?.let { "${act.sourceName} ($it)" } ?: act.sourceName,
                            color = tokens.softAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val metricsLine = buildString {
                        append(DateUtils.formatShortDate(act.date))
                        append(" • ${DateUtils.formatDuration(act.durationMinutes)}")
                        act.distanceMeters?.takeIf { it > 0.0 }?.let {
                            append(" • ${FitnessAnalyticsHelper.formatDistanceKm(it)}")
                        }
                        act.caloriesKcal?.takeIf { it > 0.0 }?.let {
                            append(" • ${it.toInt()} kcal")
                        }
                    }
                    Text(metricsLine, style = MonoMetricSmall, color = tokens.mutedText)
                }
            }
        }
    }
}

@Composable
private fun CustomDateRangeDialog(
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onApply: (String, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var startText by remember { mutableStateOf(initialStart) }
    var endText by remember { mutableStateOf(initialEnd) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Custom Date Range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it },
                    label = { Text("Start Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(startText, endText) },
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) {
                Text("Apply", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
