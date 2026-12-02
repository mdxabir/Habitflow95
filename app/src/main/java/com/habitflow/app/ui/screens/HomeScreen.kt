package com.habitflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.components.EmptyStateCard
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.ProgressRing
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.FitnessUiState
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.AnalyticsCalculator
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.FitnessAnalyticsHelper
import java.time.LocalDate

private data class RecentActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val timestamp: Long,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    uiState: HabitFlowUiState,
    fitnessUiState: FitnessUiState,
    onNavigateToHabits: () -> Unit,
    onNavigateToStudy: () -> Unit,
    onNavigateToSalah: () -> Unit,
    onNavigateToFitness: () -> Unit,
    onNavigateToJournal: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onQuickAddTES: (String, String, String, Int, Int, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { DateUtils.toIso(today) }
    var showQuickStudyDialog by remember { mutableStateOf(false) }

    val scheduledTodayHabits = remember(uiState.habits, today) {
        uiState.habits.filter { AnalyticsCalculator.isHabitScheduledForDate(it, today) }
    }
    val completedTodayHabits = remember(uiState.habitStats, scheduledTodayHabits) {
        val scheduledIds = scheduledTodayHabits.map { it.id }.toSet()
        uiState.habitStats.count { it.habit.id in scheduledIds && it.isCompletedToday }
    }
    val habitProgress = if (scheduledTodayHabits.isEmpty()) 0f
    else completedTodayHabits.toFloat() / scheduledTodayHabits.size.toFloat()

    val studyGoalProgress = if (uiState.preferences.dailyStudyGoalMinutes <= 0) 0f
    else (uiState.tesAnalytics.todayMinutes.toFloat() / uiState.preferences.dailyStudyGoalMinutes.toFloat()).coerceIn(0f, 1f)

    val salahProgress = uiState.salahAnalytics.dailyPerformancePercent / 100f
    val overallProgress = ((habitProgress + studyGoalProgress + salahProgress) / 3f).coerceIn(0f, 1f)

    val todayWeekday = today.dayOfWeek.value
    val todaysReminders = remember(uiState.reminders, todayWeekday) {
        uiState.reminders
            .filter { it.enabled && todayWeekday in DateUtils.parseSelectedDays(it.selectedDays) }
            .sortedWith(compareBy({ it.hour }, { it.minute }))
    }

    val recentActivity = remember(
        uiState.habitLogs,
        uiState.habits,
        uiState.tesRecords,
        uiState.slyLogs,
        uiState.etcLogs,
        uiState.quranRecords,
        uiState.hadithRecords,
        uiState.salahLogs,
        uiState.journalEntries
    ) {
        val habitNames = uiState.habits.associate { it.id to it.name }
        val slyNames = uiState.slyBooks.associate { it.id to it.bookName }
        val etcNames = uiState.etcBooks.associate { it.id to it.bookName }

        buildList {
            uiState.habitLogs.take(5).forEach { log ->
                add(
                    RecentActivityItem(
                        id = "h_${log.id}",
                        title = habitNames[log.habitId] ?: "Habit Completed",
                        subtitle = DateUtils.formatShortDate(log.date),
                        badge = "Habit",
                        timestamp = log.updatedAt,
                        icon = Icons.Rounded.CheckCircle
                    )
                )
            }
            uiState.tesRecords.take(5).forEach { rec ->
                add(
                    RecentActivityItem(
                        id = "tes_${rec.id}",
                        title = rec.subjectName,
                        subtitle = "${DateUtils.formatDuration(rec.totalMinutes)} • ${DateUtils.formatShortDate(rec.date)}",
                        badge = "TES",
                        timestamp = rec.createdAt,
                        icon = Icons.Rounded.School
                    )
                )
            }
            uiState.slyLogs.take(4).forEach { log ->
                add(
                    RecentActivityItem(
                        id = "sly_${log.id}",
                        title = slyNames[log.bookId] ?: "Syllabus Book",
                        subtitle = "${log.pagesRead} pages • ${DateUtils.formatShortDate(log.date)}",
                        badge = "SLY",
                        timestamp = log.createdAt,
                        icon = Icons.Rounded.Book
                    )
                )
            }
            uiState.etcLogs.take(4).forEach { log ->
                add(
                    RecentActivityItem(
                        id = "etc_${log.id}",
                        title = etcNames[log.bookId] ?: "Other Book",
                        subtitle = "${log.pagesRead} pages • ${DateUtils.formatShortDate(log.date)}",
                        badge = "ETC",
                        timestamp = log.createdAt,
                        icon = Icons.Rounded.Book
                    )
                )
            }
            uiState.quranRecords.take(4).forEach { q ->
                add(
                    RecentActivityItem(
                        id = "q_${q.id}",
                        title = q.surahName,
                        subtitle = "${q.totalAyat} Ayat • ${DateUtils.formatShortDate(q.date)}",
                        badge = "Quran",
                        timestamp = q.createdAt,
                        icon = Icons.Rounded.AutoStories
                    )
                )
            }
            uiState.hadithRecords.take(4).forEach { h ->
                add(
                    RecentActivityItem(
                        id = "hd_${h.id}",
                        title = h.bookName,
                        subtitle = "${h.hadithCount} Hadith • ${DateUtils.formatShortDate(h.date)}",
                        badge = "Hadis",
                        timestamp = h.createdAt,
                        icon = Icons.Rounded.MenuBook
                    )
                )
            }
            uiState.salahLogs.take(5).forEach { s ->
                add(
                    RecentActivityItem(
                        id = "s_${s.id}",
                        title = "${s.prayerName.lowercase().replaceFirstChar { it.uppercase() }} Prayer",
                        subtitle = "${s.status.lowercase().replaceFirstChar { it.uppercase() }} • ${DateUtils.formatShortDate(s.date)}",
                        badge = "Salah",
                        timestamp = s.updatedAt,
                        icon = Icons.Rounded.Mosque
                    )
                )
            }
            uiState.journalEntries.take(3).forEach { j ->
                add(
                    RecentActivityItem(
                        id = "j_${j.id}",
                        title = "Daily Journal",
                        subtitle = DateUtils.formatShortDate(j.date),
                        badge = "Journal",
                        timestamp = j.updatedAt,
                        icon = Icons.Rounded.EditNote
                    )
                )
            }
        }.sortedByDescending { it.timestamp }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokens.navActivePill)
                            .border(1.dp, tokens.cardBorder, CircleShape)
                            .clickable(onClick = onNavigateToSettings)
                            .testTag("home_profile_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = uiState.preferences.profileName.firstOrNull()?.uppercaseChar()
                        if (initial != null) {
                            Text(
                                text = initial.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.softAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profile",
                                tint = tokens.softAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${DateUtils.timeBasedGreeting()}, ${uiState.preferences.profileName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateUtils.formatDisplayDate(today),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateToCalendar,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Open calendar",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = if (uiState.preferences.masterNotificationsEnabled) {
                                    Icons.Outlined.Notifications
                                } else {
                                    Icons.Outlined.NotificationsOff
                                },
                                contentDescription = "Reminders and notifications",
                                tint = if (uiState.preferences.masterNotificationsEnabled) {
                                    tokens.vibrantAccent
                                } else {
                                    tokens.mutedText
                                }
                            )
                            if (uiState.preferences.masterNotificationsEnabled && todaysReminders.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tokens.vibrantAccent)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Daily Overview Hero Card
        item {
            ForestCard(
                elevated = false,
                cornerRadius = 24.dp,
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
                            text = "DAILY OVERVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.vibrantAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (scheduledTodayHabits.isEmpty()) {
                                "Ready to start"
                            } else {
                                "$completedTodayHabits / ${scheduledTodayHabits.size} habits done"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HomeOverviewMiniRow(
                            label = "Study today",
                            value = "${DateUtils.formatDuration(uiState.tesAnalytics.todayMinutes)} / ${DateUtils.formatDuration(uiState.preferences.dailyStudyGoalMinutes)}"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        HomeOverviewMiniRow(
                            label = "Salah today",
                            value = "${uiState.salahAnalytics.todayRecordedCount} / 5 logged (${uiState.salahAnalytics.dailyPerformancePercent}%)"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ProgressRing(
                        progress = overallProgress,
                        centerLabel = "${(overallProgress * 100).toInt()}%",
                        centerSubLabel = "Today",
                        size = 92.dp,
                        strokeWidth = 9.dp
                    )
                }
            }
        }

        // Quick Actions (4 working actions)
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionChip(
                    icon = Icons.Rounded.School,
                    label = "Add Study",
                    testTag = "quick_add_study",
                    modifier = Modifier.weight(1f),
                    onClick = { showQuickStudyDialog = true }
                )
                QuickActionChip(
                    icon = Icons.Rounded.Mosque,
                    label = "Log Salah",
                    testTag = "quick_log_salah",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSalah
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionChip(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Habits",
                    testTag = "quick_complete_habit",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToHabits
                )
                QuickActionChip(
                    icon = Icons.Rounded.EditNote,
                    label = "Journal",
                    testTag = "quick_add_journal",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToJournal
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuickActionChip(
                icon = Icons.Rounded.FitnessCenter,
                label = if (fitnessUiState.isConnected) {
                    "Fitness • ${(fitnessUiState.todaySummary?.totalSteps ?: 0L)} steps"
                } else {
                    "Fitness & Health Connect"
                },
                testTag = "quick_open_fitness",
                modifier = Modifier.fillMaxWidth(),
                onClick = onNavigateToFitness
            )
        }

        // 5 Daily Summary Cards
        item {
            SectionHeader(title = "Daily Summary")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "Habits",
                    primaryValue = "$completedTodayHabits/${scheduledTodayHabits.size}",
                    subtitle = "Best streak ${uiState.habitStats.maxOfOrNull { it.currentStreak } ?: 0}d",
                    icon = Icons.Rounded.CheckCircle,
                    progress = habitProgress,
                    onClick = onNavigateToHabits,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "TES Study",
                    primaryValue = DateUtils.formatDuration(uiState.tesAnalytics.todayMinutes),
                    subtitle = "Week ${DateUtils.formatDuration(uiState.tesAnalytics.weeklyMinutes)}",
                    icon = Icons.Rounded.School,
                    progress = studyGoalProgress,
                    onClick = onNavigateToStudy,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "OBS Books",
                    primaryValue = "${uiState.obsAnalytics.totalPagesRead} pg",
                    subtitle = "${uiState.obsAnalytics.completedBooks}/${uiState.obsAnalytics.totalBooks} completed",
                    icon = Icons.Rounded.Book,
                    progress = if (uiState.obsAnalytics.totalBooks > 0) {
                        uiState.obsAnalytics.completedBooks.toFloat() / uiState.obsAnalytics.totalBooks.toFloat()
                    } else 0f,
                    onClick = onNavigateToStudy,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "SEI Quran & Hadis",
                    primaryValue = "${uiState.quranAnalytics.todayCount} Ayat",
                    subtitle = "${uiState.hadithAnalytics.todayCount} Hadith today",
                    icon = Icons.Rounded.AutoStories,
                    progress = if (uiState.quranAnalytics.todayCount > 0 || uiState.hadithAnalytics.todayCount > 0) 1f else 0f,
                    onClick = onNavigateToStudy,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            ForestCard(
                onClick = onNavigateToSalah,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.navActivePill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = tokens.softAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Salah Performance",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Jamaat ${uiState.salahAnalytics.totalJamaat} • Alone ${uiState.salahAnalytics.totalAlone} • Qaza ${uiState.salahAnalytics.totalQaza}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    Text(
                        text = "${uiState.salahAnalytics.dailyPerformancePercent}%",
                        style = MonoMetricMedium,
                        color = tokens.vibrantAccent
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            val todayFitness = fitnessUiState.todaySummary
            val stepProgress = ((todayFitness?.totalSteps ?: 0L).toFloat() / fitnessUiState.dailyStepGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            ForestCard(
                onClick = onNavigateToFitness,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_fitness_card")
            ) {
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
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = tokens.softAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Fitness Today",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (todayFitness != null) {
                                    "Walk ${FitnessAnalyticsHelper.formatDistanceKm(todayFitness.walkingDistanceMeters)} • Cycle ${FitnessAnalyticsHelper.formatDistanceKm(todayFitness.cyclingDistanceMeters)} • ${DateUtils.formatDuration(todayFitness.totalExerciseDurationMinutes)}"
                                } else if (fitnessUiState.isConnected) {
                                    "Connected • Pull to refresh in Fitness"
                                } else {
                                    "Connect Health Connect to track steps & workouts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${todayFitness?.totalSteps ?: 0L}",
                            style = MonoMetricMedium,
                            color = tokens.vibrantAccent
                        )
                        Text(
                            text = "steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { stepProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = tokens.vibrantAccent,
                    trackColor = tokens.cardBorder,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Today's Reminders
        item {
            SectionHeader(
                title = "Today's Reminders",
                actionLabel = "Manage",
                onActionClick = onNavigateToNotifications
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (!uiState.preferences.masterNotificationsEnabled) {
                ForestCard(
                    onClick = onNavigateToNotifications,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = tokens.mutedText
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminders are off",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to configure optional Habit, Study, Salah, or Custom reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                }
            } else if (todaysReminders.isEmpty()) {
                ForestCard(
                    onClick = onNavigateToNotifications,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No reminders scheduled for today. Tap Manage to add one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            } else {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    todaysReminders.take(4).forEachIndexed { idx, rem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = tokens.vibrantAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = rem.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = rem.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = DateUtils.formatTime12Hour(rem.hour, rem.minute),
                                style = MonoMetricSmall,
                                color = tokens.softAccent
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            SectionHeader(title = "Recent Activity")
        }

        if (recentActivity.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "No activity recorded yet",
                    description = "Start by adding a habit, recording a study session, logging a prayer, or writing in your daily journal."
                )
            }
        } else {
            items(recentActivity, key = { it.id }) { item ->
                ForestCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.elevatedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = tokens.vibrantAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPillBadge(label = item.badge, color = tokens.vibrantAccent)
                    }
                }
            }
        }
    }

    if (showQuickStudyDialog) {
        AddTESRecordDialog(
            initialDate = todayIso,
            onDismiss = { showQuickStudyDialog = false },
            onSave = { subject, chapter, date, hours, mins, notes ->
                onQuickAddTES(subject, chapter, date, hours, mins, notes)
                showQuickStudyDialog = false
            }
        )
    }
}

@Composable
private fun HomeOverviewMiniRow(label: String, value: String) {
    val tokens = HabitFlowThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Text(
            text = value,
            style = MonoMetricSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(
        elevated = true,
        cornerRadius = 16.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.vibrantAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    primaryValue: String,
    subtitle: String,
    icon: ImageVector,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.softAccent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = primaryValue,
            style = MonoMetricMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = tokens.vibrantAccent,
            trackColor = tokens.cardBorder,
            strokeCap = StrokeCap.Round
        )
    }
}
