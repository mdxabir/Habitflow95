package com.habitflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.HabitCategory
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HabitFrequency
import com.habitflow.app.data.local.entity.HabitLogEntity
import com.habitflow.app.ui.components.DateNavigatorBar
import com.habitflow.app.ui.components.EmptyStateCard
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.HabitIcons
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.WeekdaySelectorRow
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.AnalyticsCalculator
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.HabitStats

@Composable
fun HabitsScreen(
    uiState: HabitFlowUiState,
    onSaveHabit: (HabitEntity, Boolean, Int, Int, String, String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onToggleCompletion: (Long, String, Boolean, Int?, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    var selectedDateIso by remember { mutableStateOf(DateUtils.todayIso()) }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var habitToDelete by remember { mutableStateOf<HabitEntity?>(null) }
    var logDetailHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val selectedDate = remember(selectedDateIso) { DateUtils.parseIso(selectedDateIso) }
    val logsForSelectedDate = remember(uiState.habitLogs, selectedDateIso) {
        uiState.habitLogs.filter { it.date == selectedDateIso }.associateBy { it.habitId }
    }
    val logsByHabit = remember(uiState.habitLogs) {
        uiState.habitLogs.groupBy { it.habitId }
    }

    val filteredStats = remember(uiState.habitStats, selectedCategory) {
        if (selectedCategory == "All") uiState.habitStats
        else uiState.habitStats.filter { it.habit.category == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("habits_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Habits",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val doneCount = filteredStats.count { logsForSelectedDate[it.habit.id]?.completed == true }
                        Text(
                            text = "$doneCount of ${filteredStats.size} completed on ${DateUtils.formatShortDate(selectedDateIso)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
            }

            item {
                DateNavigatorBar(
                    selectedDateIso = selectedDateIso,
                    onDateChange = { selectedDateIso = it }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + HabitCategory.all).forEach { cat ->
                        val active = selectedCategory == cat
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.navActivePill,
                                selectedLabelColor = tokens.softAccent,
                                containerColor = tokens.cardSurface,
                                labelColor = tokens.mutedText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = tokens.cardBorder,
                                selectedBorderColor = tokens.vibrantAccent
                            )
                        )
                    }
                }
            }

            if (filteredStats.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "No habits yet",
                        description = "Create a custom habit with daily, selected weekdays, or weekly frequency and optional reminders.",
                        actionLabel = "Add Habit",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filteredStats, key = { it.habit.id }) { stats ->
                    val log = logsForSelectedDate[stats.habit.id]
                    val isDone = log?.completed == true
                    val isScheduled = AnalyticsCalculator.isHabitScheduledForDate(stats.habit, selectedDate)
                    HabitCard(
                        stats = stats,
                        isDoneOnDate = isDone,
                        actualValue = log?.actualValue,
                        isScheduledOnDate = isScheduled,
                        recentLogs = logsByHabit[stats.habit.id].orEmpty(),
                        referenceDateIso = selectedDateIso,
                        onToggle = {
                            if (uiState.preferences.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onToggleCompletion(stats.habit.id, selectedDateIso, !isDone, log?.actualValue, log?.note ?: "")
                        },
                        onLogQuantity = { logDetailHabit = stats.habit },
                        onEdit = { editingHabit = stats.habit },
                        onDelete = { habitToDelete = stats.habit }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = tokens.vibrantAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("add_habit_fab")
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Habit")
        }
    }

    if (showCreateDialog || editingHabit != null) {
        HabitEditorDialog(
            initialHabit = editingHabit,
            onDismiss = {
                showCreateDialog = false
                editingHabit = null
            },
            onSave = { habit, withReminder, hour, min, days, msg ->
                onSaveHabit(habit, withReminder, hour, min, days, msg)
                showCreateDialog = false
                editingHabit = null
            }
        )
    }

    if (habitToDelete != null) {
        val target = habitToDelete!!
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            containerColor = tokens.cardSurface,
            title = { Text("Delete Habit?") },
            text = { Text("Remove \"${target.name}\" and all of its completion history? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHabit(target.id)
                        habitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (logDetailHabit != null) {
        val habit = logDetailHabit!!
        val existingLog = logsForSelectedDate[habit.id]
        HabitQuantityLogDialog(
            habit = habit,
            dateIso = selectedDateIso,
            existingLog = existingLog,
            onDismiss = { logDetailHabit = null },
            onSave = { completed, value, note ->
                onToggleCompletion(habit.id, selectedDateIso, completed, value, note)
                logDetailHabit = null
            }
        )
    }
}

@Composable
private fun HabitCard(
    stats: HabitStats,
    isDoneOnDate: Boolean,
    actualValue: Int?,
    isScheduledOnDate: Boolean,
    recentLogs: List<HabitLogEntity>,
    referenceDateIso: String,
    onToggle: () -> Unit,
    onLogQuantity: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val completedDatesSet = remember(recentLogs) {
        recentLogs.filter { it.completed }.map { it.date }.toSet()
    }
    val last7 = remember(referenceDateIso) {
        DateUtils.lastNDates(7, DateUtils.parseIso(referenceDateIso))
    }

    ForestCard(
        borderColor = if (isDoneOnDate) tokens.vibrantAccent.copy(alpha = 0.55f) else tokens.cardBorder,
        onClick = onLogQuantity,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${stats.habit.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isDoneOnDate) tokens.vibrantAccent else tokens.elevatedSurface)
                    .border(
                        width = 1.5.dp,
                        color = if (isDoneOnDate) tokens.vibrantAccent else tokens.cardBorder,
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggle)
                    .testTag("habit_toggle_${stats.habit.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (isDoneOnDate) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Mark incomplete",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = HabitIcons.resolve(stats.habit.iconKey),
                        contentDescription = "Mark complete",
                        tint = tokens.softAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stats.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isScheduledOnDate) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPillBadge(label = "Rest", color = tokens.mutedText)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val targetText = if (stats.habit.targetValue != null) {
                    val unit = stats.habit.targetUnit.ifBlank { "units" }
                    val logged = actualValue?.let { "$it/" } ?: ""
                    " • $logged${stats.habit.targetValue} $unit"
                } else ""
                Text(
                    text = "${stats.habit.category}$targetText",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit habit",
                    tint = tokens.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete habit",
                    tint = tokens.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (stats.habit.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stats.habit.description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                last7.forEach { d ->
                    val iso = DateUtils.toIso(d)
                    val done = iso in completedDatesSet
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (done) tokens.vibrantAccent else tokens.elevatedSurface)
                                .border(1.dp, if (done) tokens.vibrantAccent else tokens.cardBorder, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DateUtils.dayShortLabel(d.dayOfWeek.value),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (stats.currentStreak > 0) tokens.vibrantAccent else tokens.mutedText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${stats.currentStreak}d • ${stats.weeklyConsistencyPercent}%",
                    style = MonoMetricSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HabitEditorDialog(
    initialHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity, Boolean, Int, Int, String, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var name by remember { mutableStateOf(initialHabit?.name ?: "") }
    var iconKey by remember { mutableStateOf(initialHabit?.iconKey ?: "check_circle") }
    var category by remember { mutableStateOf(initialHabit?.category ?: HabitCategory.all.first()) }
    var description by remember { mutableStateOf(initialHabit?.description ?: "") }
    var frequency by remember { mutableStateOf(initialHabit?.frequency ?: HabitFrequency.DAILY) }
    var selectedDays by remember {
        mutableStateOf(DateUtils.parseSelectedDays(initialHabit?.selectedDays ?: "1,2,3,4,5,6,7"))
    }
    var weeklyTarget by remember { mutableStateOf((initialHabit?.weeklyTargetCount ?: 5).toString()) }
    var targetValueText by remember { mutableStateOf(initialHabit?.targetValue?.toString() ?: "") }
    var targetUnit by remember { mutableStateOf(initialHabit?.targetUnit ?: "") }
    var startDate by remember { mutableStateOf(initialHabit?.startDate ?: DateUtils.todayIso()) }

    var addReminder by remember { mutableStateOf(false) }
    var reminderHour by remember { mutableIntStateOf(8) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var reminderMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = {
            Text(
                text = if (initialHabit == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_name_input")
                )

                Text("Icon", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitIcons.entries.forEach { (key, vec) ->
                        val active = iconKey == key
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (active) tokens.navActivePill else tokens.elevatedSurface)
                                .border(
                                    1.dp,
                                    if (active) tokens.vibrantAccent else tokens.cardBorder,
                                    CircleShape
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = vec,
                                contentDescription = key,
                                tint = if (active) tokens.vibrantAccent else tokens.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitCategory.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Frequency", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        HabitFrequency.DAILY to "Daily",
                        HabitFrequency.SELECTED_DAYS to "Selected Days",
                        HabitFrequency.WEEKLY to "Weekly"
                    ).forEach { (freq, label) ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (frequency == HabitFrequency.SELECTED_DAYS) {
                    WeekdaySelectorRow(
                        selectedDays = selectedDays,
                        onToggleDay = { day ->
                            selectedDays = if (day in selectedDays && selectedDays.size > 1) {
                                selectedDays - day
                            } else {
                                selectedDays + day
                            }
                        }
                    )
                } else if (frequency == HabitFrequency.WEEKLY) {
                    OutlinedTextField(
                        value = weeklyTarget,
                        onValueChange = { weeklyTarget = it.filter(Char::isDigit).take(1) },
                        label = { Text("Days per week (1-7)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetValueText,
                        onValueChange = { targetValueText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Target (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetUnit,
                        onValueChange = { targetUnit = it },
                        label = { Text("Unit (e.g. min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initialHabit == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Add Optional Reminder", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = addReminder, onCheckedChange = { addReminder = it })
                    }

                    if (addReminder) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = reminderHour.toString(),
                                onValueChange = {
                                    reminderHour = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 23) ?: 0
                                },
                                label = { Text("Hour (0-23)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = reminderMinute.toString(),
                                onValueChange = {
                                    reminderMinute = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 59) ?: 0
                                },
                                label = { Text("Min (0-59)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = reminderMessage,
                            onValueChange = { reminderMessage = it },
                            label = { Text("Custom message (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) return@Button
                    val daysCsv = if (frequency == HabitFrequency.SELECTED_DAYS) {
                        selectedDays.sorted().joinToString(",")
                    } else "1,2,3,4,5,6,7"
                    val parsedDate = DateUtils.toIso(DateUtils.parseIso(startDate))
                    val entity = HabitEntity(
                        id = initialHabit?.id ?: 0L,
                        name = trimmed,
                        iconKey = iconKey,
                        category = category,
                        description = description.trim(),
                        frequency = frequency,
                        selectedDays = daysCsv,
                        weeklyTargetCount = weeklyTarget.toIntOrNull()?.coerceIn(1, 7) ?: 5,
                        targetValue = targetValueText.toIntOrNull()?.takeIf { it > 0 },
                        targetUnit = targetUnit.trim(),
                        startDate = parsedDate,
                        createdAt = initialHabit?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(entity, addReminder, reminderHour, reminderMinute, daysCsv, reminderMessage)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent),
                modifier = Modifier.testTag("save_habit_button")
            ) {
                Text("Save", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HabitQuantityLogDialog(
    habit: HabitEntity,
    dateIso: String,
    existingLog: HabitLogEntity?,
    onDismiss: () -> Unit,
    onSave: (Boolean, Int?, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var completed by remember { mutableStateOf(existingLog?.completed ?: true) }
    var valueText by remember {
        mutableStateOf((existingLog?.actualValue ?: habit.targetValue)?.toString() ?: "")
    }
    var note by remember { mutableStateOf(existingLog?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text(habit.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Date: ${DateUtils.formatShortDate(dateIso)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Completed", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = completed, onCheckedChange = { completed = it })
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter(Char::isDigit).take(6) },
                    label = {
                        val unit = habit.targetUnit.ifBlank { "duration / quantity" }
                        Text("Optional $unit")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(completed, valueText.toIntOrNull(), note) },
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) {
                Text("Update", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
