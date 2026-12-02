package com.habitflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.components.BarChartPoint
import com.habitflow.app.ui.components.DonutSegment
import com.habitflow.app.ui.components.ForestBarChart
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.SegmentedDistributionBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.FitnessUiState
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.FitnessAnalyticsHelper
import java.time.LocalDate

@Composable
fun InsightsScreen(
    uiState: HabitFlowUiState,
    fitnessUiState: FitnessUiState,
    onOpenFitness: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val today = remember { LocalDate.now() }
    val last7Dates = remember(today) { DateUtils.lastNDates(7, today) }

    val habitDailyCompletion = remember(uiState.habitStats) {
        if (uiState.habitStats.isEmpty()) 0
        else (uiState.habitStats.count { it.isCompletedToday } * 100) / uiState.habitStats.size
    }
    val habitWeeklyConsistency = remember(uiState.habitStats) {
        if (uiState.habitStats.isEmpty()) 0
        else uiState.habitStats.map { it.weeklyConsistencyPercent }.average().toInt()
    }
    val habitMonthlyConsistency = remember(uiState.habitStats) {
        if (uiState.habitStats.isEmpty()) 0
        else uiState.habitStats.map { it.monthlyConsistencyPercent }.average().toInt()
    }
    val longestStreak = remember(uiState.habitStats) {
        uiState.habitStats.maxOfOrNull { it.longestStreak } ?: 0
    }
    val bestHabits = remember(uiState.habitStats) {
        uiState.habitStats.sortedByDescending { it.weeklyConsistencyPercent }.take(4)
    }

    val habitBarPoints = remember(uiState.habitLogs, last7Dates) {
        val byDate = uiState.habitLogs.filter { it.completed }.groupBy { it.date }
        last7Dates.map { d ->
            val iso = DateUtils.toIso(d)
            BarChartPoint(
                label = DateUtils.dayShortLabel(d.dayOfWeek.value),
                value = (byDate[iso]?.size ?: 0).toFloat(),
                highlight = d == today
            )
        }
    }

    val tesBarPoints = remember(uiState.tesRecords, last7Dates) {
        val byDate = uiState.tesRecords.groupBy { it.date }
        last7Dates.map { d ->
            val iso = DateUtils.toIso(d)
            val mins = byDate[iso]?.sumOf { it.totalMinutes } ?: 0
            BarChartPoint(
                label = DateUtils.dayShortLabel(d.dayOfWeek.value),
                value = mins.toFloat(),
                highlight = d == today
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("insights_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Units kept distinct across habits, study, and Salah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Row {
                    IconButton(onClick = onOpenCalendar) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendar")
                    }
                    IconButton(onClick = onOpenJournal) {
                        Icon(Icons.Outlined.EditNote, contentDescription = "Journal")
                    }
                    IconButton(onClick = onOpenNotifications) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Reminders")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Habit Analytics
        item {
            SectionHeader(title = "Habit Analytics")
            Spacer(modifier = Modifier.height(8.dp))
            ForestCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightMetric("Daily", "$habitDailyCompletion%")
                    InsightMetric("Weekly", "$habitWeeklyConsistency%")
                    InsightMetric("Monthly", "$habitMonthlyConsistency%")
                    InsightMetric("Best Streak", "${longestStreak}d")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Completions — Last 7 Days",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(8.dp))
                ForestBarChart(points = habitBarPoints, unitSuffix = "")

                if (bestHabits.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "Top Performing Habits",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.mutedText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    bestHabits.forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(st.habit.name, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = tokens.vibrantAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    "${st.currentStreak}d • ${st.weeklyConsistencyPercent}%",
                                    style = MonoMetricSmall,
                                    color = tokens.softAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Study Analytics (TES, SLY, ETC, Quran, Hadis strictly separated by unit)
        item {
            SectionHeader(title = "Study Analytics")
            Spacer(modifier = Modifier.height(8.dp))
            ForestCard(modifier = Modifier.fillMaxWidth()) {
                Text("Textbook Study (TES — Time)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightMetric("Total", DateUtils.formatDuration(uiState.tesAnalytics.lifetimeMinutes))
                    InsightMetric("Weekly", DateUtils.formatDuration(uiState.tesAnalytics.weeklyMinutes))
                    InsightMetric("Monthly", DateUtils.formatDuration(uiState.tesAnalytics.monthlyMinutes))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Study Minutes — Last 7 Days",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(8.dp))
                ForestBarChart(points = tesBarPoints, unitSuffix = "m")
            }
        }

        // OBS: SLY & ETC separate cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ForestCard(modifier = Modifier.weight(1f)) {
                    Text("OBS — SLY", style = MaterialTheme.typography.labelMedium, color = tokens.vibrantAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${uiState.obsAnalytics.slySummary.totalPagesRead} pages", style = MonoMetricMedium)
                    Text(
                        "${uiState.obsAnalytics.slySummary.completedBooks} completed books",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                ForestCard(modifier = Modifier.weight(1f)) {
                    Text("OBS — ETC", style = MaterialTheme.typography.labelMedium, color = tokens.softAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${uiState.obsAnalytics.etcSummary.totalPagesRead} pages", style = MonoMetricMedium)
                    Text(
                        "${uiState.obsAnalytics.etcSummary.completedBooks} completed books",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
        }

        // SEI: Quran & Hadis separate cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ForestCard(modifier = Modifier.weight(1f)) {
                    Text("SEI — Quran", style = MaterialTheme.typography.labelMedium, color = tokens.vibrantAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${uiState.quranAnalytics.lifetimeCount} Ayat", style = MonoMetricMedium)
                    Text(
                        "W: ${uiState.quranAnalytics.weeklyCount} • M: ${uiState.quranAnalytics.monthlyCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                ForestCard(modifier = Modifier.weight(1f)) {
                    Text("SEI — Hadis", style = MaterialTheme.typography.labelMedium, color = tokens.softAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${uiState.hadithAnalytics.lifetimeCount} Hadith", style = MonoMetricMedium)
                    Text(
                        "W: ${uiState.hadithAnalytics.weeklyCount} • M: ${uiState.hadithAnalytics.monthlyCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
        }

        // Salah Analytics
        item {
            SectionHeader(title = "Salah Analytics")
            Spacer(modifier = Modifier.height(8.dp))
            ForestCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightMetric("Daily", "${uiState.salahAnalytics.dailyPerformancePercent}%")
                    InsightMetric("Weekly", "${uiState.salahAnalytics.weeklyPerformancePercent}%")
                    InsightMetric("Monthly", "${uiState.salahAnalytics.monthlyPerformancePercent}%")
                }
                Spacer(modifier = Modifier.height(14.dp))
                SegmentedDistributionBar(
                    segments = listOf(
                        DonutSegment("Jamaat", uiState.salahAnalytics.totalJamaat, tokens.jamaatColor),
                        DonutSegment("Alone", uiState.salahAnalytics.totalAlone, tokens.aloneColor),
                        DonutSegment("Qaza", uiState.salahAnalytics.totalQaza, tokens.qazaColor),
                        DonutSegment("Missed", uiState.salahAnalytics.totalMissed, tokens.missedColor)
                    )
                )
            }
        }

        // Fitness Analytics (Health Connect — separate units, taps into full Fitness screen)
        item {
            SectionHeader(
                title = "Fitness Analytics",
                actionLabel = "Open Fitness",
                onActionClick = onOpenFitness
            )
            Spacer(modifier = Modifier.height(8.dp))
            ForestCard(
                onClick = onOpenFitness,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_fitness_card")
            ) {
                val todayFitness = fitnessUiState.todaySummary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightMetric("Steps", (todayFitness?.totalSteps ?: 0L).toString())
                    InsightMetric(
                        "Walk",
                        FitnessAnalyticsHelper.formatDistanceKm(todayFitness?.walkingDistanceMeters ?: 0.0)
                    )
                    InsightMetric(
                        "Cycle",
                        FitnessAnalyticsHelper.formatDistanceKm(todayFitness?.cyclingDistanceMeters ?: 0.0)
                    )
                    InsightMetric(
                        "Exercise",
                        DateUtils.formatDuration(todayFitness?.totalExerciseDurationMinutes ?: 0)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (fitnessUiState.isConnected) {
                        "Synced via Health Connect • Tap for full charts, running, calories & activities"
                    } else {
                        "Connect Android Health Connect to view daily steps, distances, workouts & calories"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
        }
    }
}

@Composable
private fun InsightMetric(label: String, value: String) {
    val tokens = HabitFlowThemeTokens.colors
    Column {
        Text(value, style = MonoMetricMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
    }
}
