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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.SalahPrayer
import com.habitflow.app.data.local.entity.SalahStatus
import com.habitflow.app.ui.components.DateNavigatorBar
import com.habitflow.app.ui.components.DonutSegment
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SegmentedDistributionBar
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalahScreen(
    uiState: HabitFlowUiState,
    onSaveSalah: (String, SalahPrayer, String, String) -> Unit,
    onClearSalah: (String, SalahPrayer) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    var selectedDateIso by remember { mutableStateOf(DateUtils.todayIso()) }
    var editingPrayer by remember { mutableStateOf<SalahPrayer?>(null) }

    val logsForDate = remember(uiState.salahLogs, selectedDateIso) {
        uiState.salahLogs.filter { it.date == selectedDateIso }.associateBy { it.prayerName }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("salah_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Salah Tracker",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Manually record your five daily prayers. Tap any prayer card to update.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
        }

        item {
            DateNavigatorBar(
                selectedDateIso = selectedDateIso,
                onDateChange = { selectedDateIso = it }
            )
        }

        // Five separate prayer cards
        items(SalahPrayer.entries, key = { it.key }) { prayer ->
            val log = logsForDate[prayer.key]
            SalahPrayerCard(
                prayer = prayer,
                log = log,
                onClick = { editingPrayer = prayer }
            )
        }

        // Statistics summary card
        item {
            Spacer(modifier = Modifier.height(4.dp))
            ForestCard(modifier = Modifier.fillMaxWidth()) {
                Text("Salah Statistics", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SalahPerfColumn("Daily", "${uiState.salahAnalytics.dailyPerformancePercent}%")
                    SalahPerfColumn("Weekly", "${uiState.salahAnalytics.weeklyPerformancePercent}%")
                    SalahPerfColumn("Monthly", "${uiState.salahAnalytics.monthlyPerformancePercent}%")
                }

                Spacer(modifier = Modifier.height(16.dp))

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
    }

    if (editingPrayer != null) {
        val prayer = editingPrayer!!
        val existingLog = logsForDate[prayer.key]
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var chosenStatus by remember(prayer, selectedDateIso) {
            mutableStateOf(existingLog?.status ?: SalahStatus.JAMAAT.key)
        }
        var noteText by remember(prayer, selectedDateIso) {
            mutableStateOf(existingLog?.note ?: "")
        }

        ModalBottomSheet(
            onDismissRequest = { editingPrayer = null },
            sheetState = sheetState,
            containerColor = tokens.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${prayer.displayName} • ${DateUtils.formatShortDate(selectedDateIso)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SalahStatus.entries.forEach { status ->
                        val active = chosenStatus == status.key
                        val statusColor = salahStatusColor(status.key)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) statusColor.copy(alpha = 0.16f) else tokens.elevatedSurface)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) statusColor else tokens.cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (uiState.preferences.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    chosenStatus = status.key
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("salah_option_${status.key.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = status.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) statusColor else MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (active) statusColor else tokens.cardBorder)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Optional Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (existingLog != null) {
                        OutlinedButton(
                            onClick = {
                                onClearSalah(selectedDateIso, prayer)
                                editingPrayer = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                    }
                    Button(
                        onClick = {
                            onSaveSalah(selectedDateIso, prayer, chosenStatus, noteText)
                            editingPrayer = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("salah_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                    ) {
                        Text("Save Status", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SalahPrayerCard(
    prayer: SalahPrayer,
    log: SalahLogEntity?,
    onClick: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val statusObj = SalahStatus.fromKey(log?.status)
    val badgeColor = if (statusObj != null) salahStatusColor(statusObj.key) else tokens.mutedText

    ForestCard(
        onClick = onClick,
        borderColor = if (statusObj != null) badgeColor.copy(alpha = 0.45f) else tokens.cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salah_card_${prayer.key.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = prayer.displayName,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prayer.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!log?.note.isNullOrBlank()) {
                    Text(
                        text = log!!.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = if (statusObj == null) "Tap to record status" else "Recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            StatusPillBadge(
                label = statusObj?.displayName ?: "Not Logged",
                color = badgeColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${prayer.displayName}",
                    tint = tokens.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SalahPerfColumn(label: String, value: String) {
    val tokens = HabitFlowThemeTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MonoMetricMedium, color = tokens.vibrantAccent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
    }
}

@Composable
fun salahStatusColor(statusKey: String): Color {
    val tokens = HabitFlowThemeTokens.colors
    return when (statusKey) {
        SalahStatus.JAMAAT.key -> tokens.jamaatColor
        SalahStatus.ALONE.key -> tokens.aloneColor
        SalahStatus.QAZA.key -> tokens.qazaColor
        SalahStatus.MISSED.key -> tokens.missedColor
        else -> tokens.mutedText
    }
}
