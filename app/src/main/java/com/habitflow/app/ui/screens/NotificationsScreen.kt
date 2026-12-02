package com.habitflow.app.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.ReminderType
import com.habitflow.app.data.local.entity.SalahPrayer
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.components.WeekdaySelectorRow
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils
import com.habitflow.app.worker.ReminderNotificationHelper

@Composable
fun NotificationsScreen(
    uiState: HabitFlowUiState,
    canScheduleExactAlarms: Boolean,
    onBack: () -> Unit,
    onSetMasterEnabled: (Boolean) -> Unit,
    onMarkPermissionPrompted: () -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onToggleReminder: (ReminderEntity, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tokens = HabitFlowThemeTokens.colors

    var hasPostPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostPermission = granted
        onMarkPermissionPrompted()
        if (granted) {
            permissionDeniedNote = false
            onSetMasterEnabled(true)
        } else {
            permissionDeniedNote = true
            onSetMasterEnabled(false)
        }
    }

    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var creatingType by remember { mutableStateOf<String?>(null) }

    val habitReminders = remember(uiState.reminders) {
        uiState.reminders.filter { it.type == ReminderType.HABIT }
    }
    val studyReminders = remember(uiState.reminders) {
        uiState.reminders.filter { it.type == ReminderType.STUDY }
    }
    val salahReminders = remember(uiState.reminders) {
        uiState.reminders.filter { it.type == ReminderType.SALAH }
    }
    val customReminders = remember(uiState.reminders) {
        uiState.reminders.filter { it.type == ReminderType.CUSTOM }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("notifications_screen")
    ) {
        SubScreenTopBar(
            title = "Notifications & Reminders",
            subtitle = "Optional reminders controlled by you",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Master Notification Toggle
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Master Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (uiState.preferences.masterNotificationsEnabled) {
                                    "Enabled reminders are scheduled locally."
                                } else {
                                    "Paused. Your reminder configurations are preserved."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Switch(
                            checked = uiState.preferences.masterNotificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (!wantEnable) {
                                    onSetMasterEnabled(false)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    if (!uiState.preferences.notificationPermissionPrompted) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        permissionDeniedNote = true
                                    }
                                } else {
                                    hasPostPermission = true
                                    permissionDeniedNote = false
                                    onSetMasterEnabled(true)
                                }
                            },
                            modifier = Modifier.testTag("master_notifications_switch")
                        )
                    }

                    if (permissionDeniedNote || (!hasPostPermission && uiState.preferences.notificationPermissionPrompted)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Notification permission is currently disabled in Android settings. You can enable it anytime in system settings without affecting offline tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.qazaColor
                        )
                    }
                }
            }

            // Scheduling Reliability & Exact Alarm Transparency Card (Section 8.7)
            item {
                ForestCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Delivery Timing & Reliability",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Standard reminders use WorkManager for battery-friendly delivery (approximate timing). Optional exact clock-time delivery uses AlarmManager when enabled per reminder and allowed by Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    )
                                }
                            }
                        ) {
                            Text("Allow Exact Alarms in System Settings")
                        }
                    }
                }
            }

            // 8.4 Salah Reminders (Manual per-prayer toggle & time — no location/API)
            item {
                SectionHeader(
                    title = "Salah Reminders",
                    subtitle = "Manual prayer times only — never auto-marks Salah"
                )
            }
            items(SalahPrayer.entries, key = { "salah_rem_${it.key}" }) { prayer ->
                val existing = salahReminders.firstOrNull { it.subType == prayer.key }
                val defaultHour = when (prayer) {
                    SalahPrayer.FAJR -> 5
                    SalahPrayer.DHUHR -> 13
                    SalahPrayer.ASR -> 16
                    SalahPrayer.MAGHRIB -> 18
                    SalahPrayer.ISHA -> 20
                }
                ForestCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prayer.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (existing != null) {
                                    "${DateUtils.formatTime12Hour(existing.hour, existing.minute)} • ${DateUtils.formatSelectedDays(existing.selectedDays)}"
                                } else {
                                    "Default ${DateUtils.formatTime12Hour(defaultHour, 0)} • Tap edit to customize"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        IconButton(onClick = {
                            editingReminder = existing ?: ReminderEntity(
                                type = ReminderType.SALAH,
                                subType = prayer.key,
                                title = "Salah Reminder",
                                message = "It is time to prepare for ${prayer.displayName} prayer.",
                                hour = defaultHour,
                                minute = 0,
                                selectedDays = "1,2,3,4,5,6,7",
                                enabled = true
                            )
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit ${prayer.displayName} reminder", tint = tokens.mutedText)
                        }
                        Switch(
                            checked = existing?.enabled == true,
                            onCheckedChange = { checked ->
                                val target = existing?.copy(enabled = checked) ?: ReminderEntity(
                                    type = ReminderType.SALAH,
                                    subType = prayer.key,
                                    title = "Salah Reminder",
                                    message = "It is time to prepare for ${prayer.displayName} prayer.",
                                    hour = defaultHour,
                                    minute = 0,
                                    selectedDays = "1,2,3,4,5,6,7",
                                    enabled = checked
                                )
                                onSaveReminder(target)
                            }
                        )
                    }
                }
            }

            // 8.3 Study Reminders (TES / OBS / SEI)
            item {
                SectionHeader(
                    title = "Study Reminders",
                    subtitle = "TES, OBS, and SEI session reminders",
                    actionLabel = "Add",
                    onActionClick = { creatingType = ReminderType.STUDY }
                )
            }
            if (studyReminders.isEmpty()) {
                item {
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No study reminders configured. Add reminders for TES, OBS, or SEI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
            } else {
                items(studyReminders, key = { "study_rem_${it.id}" }) { rem ->
                    ReminderRowCard(
                        reminder = rem,
                        onToggle = { onToggleReminder(rem, it) },
                        onEdit = { editingReminder = rem },
                        onDelete = { onDeleteReminder(rem.id) }
                    )
                }
            }

            // 8.2 Habit Reminders
            item {
                SectionHeader(
                    title = "Habit Reminders",
                    actionLabel = "Add",
                    onActionClick = { creatingType = ReminderType.HABIT }
                )
            }
            if (habitReminders.isEmpty()) {
                item {
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No habit reminders yet. Add reminders here or when creating a habit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
            } else {
                items(habitReminders, key = { "habit_rem_${it.id}" }) { rem ->
                    ReminderRowCard(
                        reminder = rem,
                        onToggle = { onToggleReminder(rem, it) },
                        onEdit = { editingReminder = rem },
                        onDelete = { onDeleteReminder(rem.id) }
                    )
                }
            }

            // 8.5 Custom Reminders
            item {
                SectionHeader(
                    title = "Custom Reminders",
                    actionLabel = "Add",
                    onActionClick = { creatingType = ReminderType.CUSTOM }
                )
            }
            if (customReminders.isEmpty()) {
                item {
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Create custom personal reminders with your own title, message, time, and weekdays.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
            } else {
                items(customReminders, key = { "custom_rem_${it.id}" }) { rem ->
                    ReminderRowCard(
                        reminder = rem,
                        onToggle = { onToggleReminder(rem, it) },
                        onEdit = { editingReminder = rem },
                        onDelete = { onDeleteReminder(rem.id) }
                    )
                }
            }
        }
    }

    if (creatingType != null || editingReminder != null) {
        val type = editingReminder?.type ?: creatingType ?: ReminderType.CUSTOM
        ReminderEditorDialog(
            type = type,
            initialReminder = editingReminder,
            habits = uiState.habits.map { it.id to it.name },
            onDismiss = {
                creatingType = null
                editingReminder = null
            },
            onSave = { rem ->
                onSaveReminder(rem)
                creatingType = null
                editingReminder = null
            }
        )
    }
}

@Composable
private fun ReminderRowCard(
    reminder: ReminderEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(reminder.title, style = MaterialTheme.typography.titleSmall)
                    if (reminder.subType.isNotBlank()) {
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        StatusPillBadge(label = reminder.subType, color = tokens.softAccent)
                    }
                }
                Text(reminder.message, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                Text(
                    "${DateUtils.formatTime12Hour(reminder.hour, reminder.minute)} • ${DateUtils.formatSelectedDays(reminder.selectedDays)}",
                    style = MonoMetricSmall,
                    color = tokens.vibrantAccent
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit reminder", tint = tokens.mutedText)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete reminder", tint = tokens.mutedText)
            }
            Switch(checked = reminder.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun ReminderEditorDialog(
    type: String,
    initialReminder: ReminderEntity?,
    habits: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var title by remember {
        mutableStateOf(
            initialReminder?.title ?: when (type) {
                ReminderType.HABIT -> "Habit Reminder"
                ReminderType.STUDY -> "Study Time"
                ReminderType.SALAH -> "Salah Reminder"
                else -> ""
            }
        )
    }
    var message by remember {
        mutableStateOf(
            initialReminder?.message ?: when (type) {
                ReminderType.HABIT -> "Time to complete your daily habit."
                ReminderType.STUDY -> "Take some time for your studies today."
                ReminderType.SALAH -> "It is time to prepare for your prayer."
                else -> ""
            }
        )
    }
    var subType by remember {
        mutableStateOf(
            initialReminder?.subType ?: if (type == ReminderType.STUDY) "TES" else ""
        )
    }
    var refHabitId by remember {
        mutableStateOf(initialReminder?.referenceId ?: habits.firstOrNull()?.first)
    }
    var hour by remember { mutableIntStateOf(initialReminder?.hour ?: 9) }
    var minute by remember { mutableIntStateOf(initialReminder?.minute ?: 0) }
    var selectedDays by remember {
        mutableStateOf(DateUtils.parseSelectedDays(initialReminder?.selectedDays ?: "1,2,3,4,5,6,7"))
    }
    var useExactAlarm by remember { mutableStateOf(initialReminder?.useExactAlarm ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text(if (initialReminder == null) "Add Reminder" else "Edit Reminder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (type == ReminderType.STUDY) {
                    Text("Study Category", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TES", "OBS", "SEI").forEach { code ->
                            FilterChip(
                                selected = subType == code,
                                onClick = { subType = code },
                                label = { Text(code) }
                            )
                        }
                    }
                }
                if (type == ReminderType.HABIT && habits.isNotEmpty()) {
                    Text("Select Habit", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    habits.take(5).forEach { (id, name) ->
                        FilterChip(
                            selected = refHabitId == id,
                            onClick = {
                                refHabitId = id
                                message = "Time to complete your $name habit."
                            },
                            label = { Text(name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message *") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = { hour = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 23) ?: 0 },
                        label = { Text("Hour (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minute.toString(),
                        onValueChange = { minute = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 59) ?: 0 },
                        label = { Text("Minute (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "Preview: ${DateUtils.formatTime12Hour(hour, minute)}",
                    style = MonoMetricSmall,
                    color = tokens.vibrantAccent
                )
                Text("Weekdays", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Use Exact Clock Time", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Uses AlarmManager when permitted; otherwise falls back to WorkManager.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Switch(checked = useExactAlarm, onCheckedChange = { useExactAlarm = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ReminderEntity(
                            id = initialReminder?.id ?: 0L,
                            type = type,
                            subType = subType,
                            referenceId = if (type == ReminderType.HABIT) refHabitId else null,
                            title = title.trim(),
                            message = message.trim(),
                            hour = hour,
                            minute = minute,
                            selectedDays = selectedDays.sorted().joinToString(","),
                            enabled = initialReminder?.enabled ?: true,
                            useExactAlarm = useExactAlarm
                        )
                    )
                },
                enabled = title.isNotBlank() && message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) {
                Text("Save", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
