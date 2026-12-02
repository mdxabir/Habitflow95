package com.habitflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.JournalMood
import com.habitflow.app.ui.components.DateNavigatorBar
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils

@Composable
fun JournalScreen(
    uiState: HabitFlowUiState,
    initialDateIso: String = DateUtils.todayIso(),
    onBack: () -> Unit,
    onSaveEntry: (JournalEntity) -> Unit,
    onDeleteEntry: (JournalEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var selectedDateIso by remember { mutableStateOf(initialDateIso) }

    val existingForDate = remember(uiState.journalEntries, selectedDateIso) {
        uiState.journalEntries.firstOrNull { it.date == selectedDateIso }
    }

    var achievements by remember { mutableStateOf("") }
    var whatILearned by remember { mutableStateOf("") }
    var whatToImprove by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("CALM") }
    var personalNotes by remember { mutableStateOf("") }

    LaunchedEffect(selectedDateIso, existingForDate) {
        achievements = existingForDate?.achievements ?: ""
        whatILearned = existingForDate?.whatILearned ?: ""
        whatToImprove = existingForDate?.whatToImprove ?: ""
        mood = existingForDate?.mood ?: "CALM"
        personalNotes = existingForDate?.personalNotes ?: ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("journal_screen")
    ) {
        SubScreenTopBar(
            title = "Daily Journal",
            subtitle = "Reflect on progress, learning, and growth",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateNavigatorBar(
                    selectedDateIso = selectedDateIso,
                    onDateChange = { selectedDateIso = it }
                )
            }

            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mood", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JournalMood.all.forEach { m ->
                            FilterChip(
                                selected = mood == m,
                                onClick = { mood = m },
                                label = { Text(JournalMood.label(m)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = achievements,
                        onValueChange = { achievements = it },
                        label = { Text("Today's Achievements") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("journal_achievements_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = whatILearned,
                        onValueChange = { whatILearned = it },
                        label = { Text("What I Learned") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = whatToImprove,
                        onValueChange = { whatToImprove = it },
                        label = { Text("What I Need to Improve") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = personalNotes,
                        onValueChange = { personalNotes = it },
                        label = { Text("Personal Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveEntry(
                                JournalEntity(
                                    id = existingForDate?.id ?: 0L,
                                    date = selectedDateIso,
                                    achievements = achievements.trim(),
                                    whatILearned = whatILearned.trim(),
                                    whatToImprove = whatToImprove.trim(),
                                    mood = mood,
                                    personalNotes = personalNotes.trim()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("journal_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                    ) {
                        Text(
                            text = if (existingForDate == null) "Save Journal Entry" else "Update Entry",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (uiState.journalEntries.isNotEmpty()) {
                item { SectionHeader(title = "Past Entries") }
                items(uiState.journalEntries, key = { it.id }) { entry ->
                    ForestCard(
                        onClick = { selectedDateIso = entry.date },
                        borderColor = if (entry.date == selectedDateIso) tokens.vibrantAccent else tokens.cardBorder,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        DateUtils.formatShortDate(entry.date),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                    StatusPillBadge(label = JournalMood.label(entry.mood), color = tokens.softAccent)
                                }
                                val preview = entry.achievements.ifBlank { entry.whatILearned.ifBlank { entry.personalNotes } }
                                if (preview.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete entry", tint = tokens.mutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}
