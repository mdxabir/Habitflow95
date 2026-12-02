package com.habitflow.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils

/**
 * Study Tracker overview showing exactly three main categories:
 * 1. Textbook Study (TES)
 * 2. Organizational Book Study (OBS)
 * 3. Self Improvement (SEI)
 */
@Composable
fun StudyScreen(
    uiState: HabitFlowUiState,
    onOpenTES: () -> Unit,
    onOpenOBS: () -> Unit,
    onOpenSEI: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("study_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Study Tracker",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Track academic hours, syllabus & other books, and spiritual growth separately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
        }

        // 1. Textbook Study (TES)
        item {
            StudyCategoryCard(
                code = "TES",
                title = "Textbook Study",
                description = "Record manual academic textbook study sessions, subjects, and daily/weekly targets.",
                icon = Icons.Rounded.School,
                testTag = "study_card_tes",
                metrics = listOf(
                    "Today" to DateUtils.formatDuration(uiState.tesAnalytics.todayMinutes),
                    "This Week" to DateUtils.formatDuration(uiState.tesAnalytics.weeklyMinutes),
                    "This Month" to DateUtils.formatDuration(uiState.tesAnalytics.monthlyMinutes)
                ),
                onClick = onOpenTES
            )
        }

        // 2. Organizational Book Study (OBS)
        item {
            StudyCategoryCard(
                code = "OBS",
                title = "Organizational Book Study",
                description = "Separate tracking for From Syllabus (SLY) and Other (ETC) books with page logs and completion.",
                icon = Icons.Rounded.Book,
                testTag = "study_card_obs",
                metrics = listOf(
                    "Pages Read" to "${uiState.obsAnalytics.totalPagesRead}",
                    "SLY Books" to "${uiState.obsAnalytics.slySummary.completedBooks}/${uiState.obsAnalytics.slySummary.totalBooks}",
                    "ETC Books" to "${uiState.obsAnalytics.etcSummary.completedBooks}/${uiState.obsAnalytics.etcSummary.totalBooks}"
                ),
                onClick = onOpenOBS
            )
        }

        // 3. Self Improvement (SEI)
        item {
            StudyCategoryCard(
                code = "SEI",
                title = "Self Improvement",
                description = "Dedicated daily, weekly, monthly, and lifetime tracking for Quran Ayat and Hadith studies.",
                icon = Icons.Rounded.AutoStories,
                testTag = "study_card_sei",
                metrics = listOf(
                    "Quran Today" to "${uiState.quranAnalytics.todayCount} Ayat",
                    "Hadis Today" to "${uiState.hadithAnalytics.todayCount} Hadith",
                    "Lifetime" to "${uiState.quranAnalytics.lifetimeCount}A / ${uiState.hadithAnalytics.lifetimeCount}H"
                ),
                onClick = onOpenSEI
            )
        }
    }
}

@Composable
private fun StudyCategoryCard(
    code: String,
    title: String,
    description: String,
    icon: ImageVector,
    testTag: String,
    metrics: List<Pair<String, String>>,
    onClick: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(
        onClick = onClick,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.navActivePill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tokens.vibrantAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPillBadge(label = code, color = tokens.vibrantAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = tokens.mutedText
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.elevatedSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            metrics.forEach { (label, value) ->
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                    Text(
                        text = value,
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
