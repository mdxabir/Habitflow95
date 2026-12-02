package com.habitflow.app.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.habitflow.app.data.fitness.HealthConnectAvailability
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.data.preferences.ThemeMode
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.viewmodel.FitnessUiState
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: HabitFlowUiState,
    fitnessUiState: FitnessUiState,
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenConnectFitness: () -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateHapticFeedback: (Boolean) -> Unit,
    onUpdateStudyGoals: (Int, Int) -> Unit,
    onUpdateFirstDayOfWeek: (Int) -> Unit,
    onSignInGoogle: (Context) -> Unit,
    onDisconnectGoogle: (Context) -> Unit,
    onSetFitnessAutoRefresh: (Boolean) -> Unit,
    onSetFitnessBackgroundRefresh: (Boolean) -> Unit,
    onUpdateDailyStepGoal: (Int) -> Unit,
    onDeleteLocalFitnessData: () -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onGenerateStudyCsv: suspend () -> String,
    onClearAllData: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = HabitFlowThemeTokens.colors
    val prefs = uiState.preferences

    var profileInput by remember(prefs.profileName) { mutableStateOf(prefs.profileName) }
    var dailyGoalInput by remember(prefs.dailyStudyGoalMinutes) { mutableStateOf(prefs.dailyStudyGoalMinutes.toString()) }
    var weeklyGoalInput by remember(prefs.weeklyStudyGoalMinutes) { mutableStateOf(prefs.weeklyStudyGoalMinutes.toString()) }
    var stepGoalInput by remember(fitnessUiState.dailyStepGoal) { mutableStateOf(fitnessUiState.dailyStepGoal.toString()) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteFitnessConfirm by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onGenerateBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    exportStatus = "JSON backup saved successfully."
                }.onFailure {
                    exportStatus = "Export failed: ${it.message}"
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Could not read file")
                    }
                }.onSuccess { content ->
                    onRestoreBackupJson(content)
                    exportStatus = "Restore request processed."
                }.onFailure {
                    exportStatus = "Could not open backup: ${it.message}"
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = onGenerateStudyCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    exportStatus = "Study CSV exported successfully."
                }.onFailure {
                    exportStatus = "CSV export failed: ${it.message}"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("settings_screen")
    ) {
        SubScreenTopBar(
            title = "Settings",
            subtitle = "Appearance, goals, reminders & data",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile
            item {
                SectionHeader(title = "Profile")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = profileInput,
                            onValueChange = { profileInput = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_profile_input")
                        )
                        Button(
                            onClick = { onUpdateProfileName(profileInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Text("Save", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            // Optional Google Account Sign-In (strictly separate from Health Connect)
            item {
                SectionHeader(title = "Google Account (Optional)")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_google_account_card")
                ) {
                    val account = fitnessUiState.googleAccount
                    if (account != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!account.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = account.photoUrl,
                                    contentDescription = "Google profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, tokens.cardBorder, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(tokens.navActivePill)
                                        .border(1.dp, tokens.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = account.displayName.firstOrNull()?.uppercase() ?: "G",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.softAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = account.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPillBadge(label = "Signed In", color = tokens.vibrantAccent)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { onDisconnectGoogle(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_disconnect_button")
                        ) {
                            Text("Disconnect Account")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = tokens.softAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sign in with Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Optional profile identity via Android Credential Manager. HabitFlow works fully offline without signing in.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onSignInGoogle(context) },
                            enabled = !fitnessUiState.isGoogleAuthBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_signin_button")
                        ) {
                            if (fitnessUiState.isGoogleAuthBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Signing in…", color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Continue with Google", color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                        if (!fitnessUiState.googleSignInConfigured) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Setup note: Set GOOGLE_WEB_CLIENT_ID in AI Studio Secrets (OAuth 2.0 Web Client ID) to activate Google Sign-In.",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.qazaColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Google Sign-In is for account identity only. It does not grant Health Connect fitness permissions, and HabitFlow never stores passwords or raw OAuth/ID tokens.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }

            // Fitness & Health Connect Settings
            item {
                val coreGranted = fitnessUiState.grantedPermissions.count { it in HealthConnectManager.CORE_READ_PERMISSIONS }
                val coreTotal = HealthConnectManager.CORE_READ_PERMISSIONS.size
                val hcBadge = when {
                    fitnessUiState.isConnected -> "Connected" to tokens.vibrantAccent
                    fitnessUiState.availability == HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED -> "Install Needed" to tokens.qazaColor
                    fitnessUiState.availability == HealthConnectAvailability.UNAVAILABLE -> "Unsupported" to tokens.missedColor
                    else -> "Not Connected" to tokens.mutedText
                }
                val lastSyncLabel = remember(fitnessUiState.syncState.lastSyncTimeMillis) {
                    fitnessUiState.syncState.lastSyncTimeMillis?.let { millis ->
                        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                        "Last sync: " + zdt.format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault()))
                    } ?: "Not synced yet"
                }

                SectionHeader(title = "Fitness & Health Connect")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(
                    onClick = onOpenConnectFitness,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_health_connect_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = tokens.vibrantAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Connect / Manage Health Connect", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "$coreGranted/$coreTotal read permissions • $lastSyncLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPillBadge(label = hcBadge.first, color = hcBadge.second)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Manage Health Connect",
                            tint = tokens.mutedText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Refresh Fitness on Open", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Refresh Health Connect records when opening the Fitness screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Switch(
                            checked = fitnessUiState.autoRefreshEnabled,
                            onCheckedChange = onSetFitnessAutoRefresh,
                            modifier = Modifier.testTag("fitness_auto_refresh_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Periodic Background Refresh", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Optional best-effort WorkManager refresh (every 6h). Requires Health Connect Background Read permission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Switch(
                            checked = fitnessUiState.backgroundRefreshEnabled,
                            onCheckedChange = onSetFitnessBackgroundRefresh,
                            modifier = Modifier.testTag("fitness_background_refresh_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = stepGoalInput,
                            onValueChange = { stepGoalInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("Daily Step Goal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_step_goal_input")
                        )
                        Button(
                            onClick = {
                                val goal = stepGoalInput.toIntOrNull() ?: 8000
                                onUpdateDailyStepGoal(goal)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent),
                            modifier = Modifier.testTag("settings_step_goal_save")
                        ) {
                            Text("Save", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showDeleteFitnessConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_local_fitness_data_button")
                    ) {
                        Text("Delete Local Fitness Data", color = tokens.missedColor)
                    }
                }
            }

            // Appearance & Haptics
            item {
                SectionHeader(title = "Appearance & Feedback")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Theme", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.key.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic Feedback", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Subtle tactile confirmation for navigation and check-ins.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Switch(
                            checked = prefs.hapticFeedbackEnabled,
                            onCheckedChange = onUpdateHapticFeedback
                        )
                    }
                }
            }

            // Notifications shortcut
            item {
                ForestCard(onClick = onOpenNotifications, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifications & Reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (prefs.masterNotificationsEnabled) "Active (${uiState.reminders.count { it.enabled }} enabled)" else "Currently off",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open reminders", tint = tokens.mutedText)
                    }
                }
            }

            // Study Goals & First Day of Week
            item {
                SectionHeader(title = "Study Goals & Calendar")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = dailyGoalInput,
                            onValueChange = { dailyGoalInput = it.filter(Char::isDigit).take(4) },
                            label = { Text("Daily Goal (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weeklyGoalInput,
                            onValueChange = { weeklyGoalInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Weekly Goal (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val d = dailyGoalInput.toIntOrNull() ?: 120
                            val w = weeklyGoalInput.toIntOrNull() ?: 840
                            onUpdateStudyGoals(d, w)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                    ) {
                        Text("Save Study Goals", color = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("First Day of Week", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Monday", 7 to "Sunday", 6 to "Saturday").forEach { (dow, label) ->
                            FilterChip(
                                selected = prefs.firstDayOfWeek == dow,
                                onClick = { onUpdateFirstDayOfWeek(dow) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Data Backup, Restore & Export (Zero-permission SAF)
            item {
                SectionHeader(title = "Data Backup & Export")
                Spacer(modifier = Modifier.height(8.dp))
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                exportJsonLauncher.launch("habitflow_backup_${DateUtils.todayIso()}.json")
                            },
                            modifier = Modifier.weight(1f).testTag("export_json_button")
                        ) {
                            Text("Backup JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            modifier = Modifier.weight(1f).testTag("restore_json_button")
                        ) {
                            Text("Restore JSON")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            exportCsvLauncher.launch("habitflow_study_${DateUtils.todayIso()}.csv")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_csv_button")
                    ) {
                        Text("Export Study History (CSV)")
                    }
                    if (exportStatus != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(exportStatus!!, style = MaterialTheme.typography.bodySmall, color = tokens.vibrantAccent)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                    ) {
                        Text("Clear All Data", color = MaterialTheme.colorScheme.onError)
                    }
                }
            }

            // About Section
            item {
                ForestCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "HabitFlow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "A personal habit, study, Salah, and productivity tracker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "100% offline-first • Local Room storage • No ads or trackers",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.softAccent
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = tokens.cardSurface,
            title = { Text("Clear All HabitFlow Data?") },
            text = {
                Text("This permanently deletes all habits, study logs, books, Salah records, journal entries, and reminders from this device. Export a JSON backup first if you want to keep a copy.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteFitnessConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteFitnessConfirm = false },
            containerColor = tokens.cardSurface,
            title = { Text("Delete Local Fitness Data?") },
            text = {
                Text("This removes locally imported fitness activities and daily summaries from HabitFlow only. Your original records inside Android Health Connect and other fitness apps will not be deleted or modified.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLocalFitnessData()
                        showDeleteFitnessConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                ) {
                    Text("Delete Local Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFitnessConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
