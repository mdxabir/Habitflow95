package com.habitflow.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.SalahPrayer
import com.habitflow.app.data.local.entity.SalahStatus
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    uiState: HabitFlowUiState,
    onBack: () -> Unit,
    onToggleHabitOnDate: (Long, String, Boolean) -> Unit,
    onCycleSalahStatus: (String, SalahPrayer, String) -> Unit,
    onOpenJournalForDate: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDateIso by remember { mutableStateOf(DateUtils.todayIso()) }

    val habitDates = remember(uiState.habitLogs) {
        uiState.habitLogs.filter { it.completed }.map { it.date }.toSet()
    }
    val studyDates = remember(
        uiState.tesRecords, uiState.slyLogs, uiState.etcLogs,
        uiState.quranRecords, uiState.hadithRecords
    ) {
        buildSet {
            uiState.tesRecords.forEach { add(it.date) }
            uiState.slyLogs.forEach { add(it.date) }
            uiState.etcLogs.forEach { add(it.date) }
            uiState.quranRecords.forEach { add(it.date) }
            uiState.hadithRecords.forEach { add(it.date) }
        }
    }
    val salahDates = remember(uiState.salahLogs) {
        uiState.salahLogs.map { it.date }.toSet()
    }
    val journalDates = remember(uiState.journalEntries) {
        uiState.journalEntries.map { it.date }.toSet()
    }

    val firstDay = uiState.preferences.firstDayOfWeek.coerceIn(1, 7)
    val dayHeaders = remember(firstDay) {
        (0..6).map { offset -> ((firstDay - 1 + offset) % 7) + 1 }
    }
    val monthGridCells = remember(currentMonth, firstDay) {
        val firstOfMonth = currentMonth.atDay(1)
        val leadingBlanks = (firstOfMonth.dayOfWeek.value - firstDay + 7) % 7
        val daysCount = currentMonth.lengthOfMonth()
        val cells = mutableListOf<LocalDate?>()
        repeat(leadingBlanks) { cells.add(null) }
        for (d in 1..daysCount) cells.add(currentMonth.atDay(d))
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    // Selected Day Data
    val selectedHabitsDone = remember(uiState.habitLogs, selectedDateIso) {
        uiState.habitLogs.filter { it.date == selectedDateIso && it.completed }.map { it.habitId }.toSet()
    }
    val selectedTesMins = remember(uiState.tesRecords, selectedDateIso) {
        uiState.tesRecords.filter { it.date == selectedDateIso }.sumOf { it.totalMinutes }
    }
    val selectedSlyPages = remember(uiState.slyLogs, selectedDateIso) {
        uiState.slyLogs.filter { it.date == selectedDateIso }.sumOf { it.pagesRead }
    }
    val selectedEtcPages = remember(uiState.etcLogs, selectedDateIso) {
        uiState.etcLogs.filter { it.date == selectedDateIso }.sumOf { it.pagesRead }
    }
    val selectedQuranAyat = remember(uiState.quranRecords, selectedDateIso) {
        uiState.quranRecords.filter { it.date == selectedDateIso }.sumOf { it.totalAyat }
    }
    val selectedHadithCount = remember(uiState.hadithRecords, selectedDateIso) {
        uiState.hadithRecords.filter { it.date == selectedDateIso }.sumOf { it.hadithCount }
    }
    val selectedSalahMap = remember(uiState.salahLogs, selectedDateIso) {
        uiState.salahLogs.filter { it.date == selectedDateIso }.associateBy { it.prayerName }
    }
    val selectedJournal = remember(uiState.journalEntries, selectedDateIso) {
        uiState.journalEntries.firstOrNull { it.date == selectedDateIso }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("calendar_screen")
    ) {
        SubScreenTopBar(
            title = "Calendar",
            subtitle = "Monthly overview & historical editing",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = DateUtils.formatMonthYear(currentMonth),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEach { d ->
                            Text(
                                text = DateUtils.dayShortLabel(d),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    monthGridCells.chunked(7).forEach { weekRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekRow.forEach { date ->
                                if (date == null) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val iso = DateUtils.toIso(date)
                                    val isSelected = iso == selectedDateIso
                                    val isToday = date == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> tokens.navActivePill
                                                    isToday -> tokens.elevatedSurface
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = when {
                                                    isSelected -> tokens.vibrantAccent
                                                    isToday -> tokens.softAccent.copy(alpha = 0.5f)
                                                    else -> tokens.cardBorder.copy(alpha = 0.4f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedDateIso = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) tokens.vibrantAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (iso in habitDates) IndicatorDot(tokens.vibrantAccent)
                                                if (iso in studyDates) IndicatorDot(tokens.softAccent)
                                                if (iso in salahDates) IndicatorDot(tokens.aloneColor)
                                                if (iso in journalDates) IndicatorDot(tokens.qazaColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem("Habits", tokens.vibrantAccent)
                        LegendItem("Study", tokens.softAccent)
                        LegendItem("Salah", tokens.aloneColor)
                        LegendItem("Journal", tokens.qazaColor)
                    }
                }
            }

            // Complete Daily Summary for Selected Date
            item {
                SectionHeader(
                    title = "Summary • ${DateUtils.formatShortDate(selectedDateIso)}",
                    actionLabel = "Edit Journal",
                    onActionClick = { onOpenJournalForDate(selectedDateIso) }
                )
            }

            // Study summary on date
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Study Activity", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "TES: ${DateUtils.formatDuration(selectedTesMins)} • SLY: $selectedSlyPages pg • ETC: $selectedEtcPages pg",
                        style = MonoMetricSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Quran: $selectedQuranAyat Ayat • Hadis: $selectedHadithCount Hadith",
                        style = MonoMetricSmall,
                        color = tokens.softAccent
                    )
                }
            }

            // Habits on selected date (inline historical editing)
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Habits (tap to toggle)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (uiState.habits.isEmpty()) {
                        Text("No habits created yet.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    } else {
                        uiState.habits.forEach { habit ->
                            val done = habit.id in selectedHabitsDone
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleHabitOnDate(habit.id, selectedDateIso, !done) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(habit.name, style = MaterialTheme.typography.bodyMedium)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (done) tokens.vibrantAccent else tokens.elevatedSurface)
                                        .border(1.dp, if (done) tokens.vibrantAccent else tokens.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Done",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Salah on selected date (tap to cycle status for quick historical edit)
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Salah (tap to cycle status)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    SalahPrayer.entries.forEach { prayer ->
                        val existing = selectedSalahMap[prayer.key]
                        val status = SalahStatus.fromKey(existing?.status)
                        val nextStatus = when (status) {
                            null -> SalahStatus.JAMAAT.key
                            SalahStatus.JAMAAT -> SalahStatus.ALONE.key
                            SalahStatus.ALONE -> SalahStatus.QAZA.key
                            SalahStatus.QAZA -> SalahStatus.MISSED.key
                            SalahStatus.MISSED -> SalahStatus.JAMAAT.key
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onCycleSalahStatus(selectedDateIso, prayer, nextStatus) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(prayer.displayName, style = MaterialTheme.typography.bodyMedium)
                            StatusPillBadge(
                                label = status?.displayName ?: "Not Logged",
                                color = if (status != null) salahStatusColor(status.key) else tokens.mutedText
                            )
                        }
                    }
                }
            }

            // Journal preview on date
            item {
                ForestCard(
                    onClick = { onOpenJournalForDate(selectedDateIso) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Daily Journal", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (selectedJournal == null) {
                        Text("No journal entry for this date. Tap to write.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    } else {
                        Text(
                            selectedJournal.achievements.ifBlank { selectedJournal.personalNotes.ifBlank { "Entry recorded" } },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorDot(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendItem(label: String, color: androidx.compose.ui.graphics.Color) {
    val tokens = HabitFlowThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
    }
}
