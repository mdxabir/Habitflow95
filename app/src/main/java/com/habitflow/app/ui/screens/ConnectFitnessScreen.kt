package com.habitflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.habitflow.app.data.fitness.HealthConnectAvailability
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.viewmodel.FitnessUiState

@Composable
fun ConnectFitnessScreen(
    uiState: FitnessUiState,
    onBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onPermissionsResult: (Set<String>) -> Unit,
    onSyncNow: () -> Unit,
    onInstallOrUpdateHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onDisconnect: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var showDisconnectConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshStatus()
    }

    val permissionContract = remember {
        PermissionController.createRequestPermissionResultContract()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = permissionContract
    ) { granted ->
        onPermissionsResult(granted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("connect_fitness_screen")
    ) {
        SubScreenTopBar(
            title = "Connect Fitness Data",
            subtitle = "On-device Android Health Connect",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Health Connect Availability Card
            item {
                val (badgeLabel, badgeColor, explanation) = when (uiState.availability) {
                    HealthConnectAvailability.AVAILABLE -> Triple(
                        "Available",
                        tokens.vibrantAccent,
                        "Health Connect is ready on this device. Grant only the read permissions you want HabitFlow to display."
                    )
                    HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED -> Triple(
                        "Install / Update",
                        tokens.qazaColor,
                        "Health Connect is required to read local fitness data from Google Fit, wearables, and compatible fitness apps."
                    )
                    HealthConnectAvailability.UNAVAILABLE -> Triple(
                        "Unsupported",
                        tokens.missedColor,
                        "Health Connect is not available on this Android device."
                    )
                }

                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Health Connect Status", style = MaterialTheme.typography.titleMedium)
                        StatusPillBadge(label = badgeLabel, color = badgeColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(explanation, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)

                    if (uiState.availability == HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onInstallOrUpdateHealthConnect,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("install_health_connect_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Text("Install or Update Health Connect", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            // Important On-Device Clarification Card
            item {
                ForestCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Text("On-Device Privacy Note", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Health Connect is an on-device data-sharing platform — it is completely separate from Google Account Sign-In. HabitFlow reads local records from Health Connect without requiring internet connectivity; new data appears whenever your connected apps (such as Google Fit or a wearable companion app) sync into Health Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }

            // 2. Required Data Permissions Review
            item {
                SectionHeader(
                    title = "Read-Only Data Permissions",
                    subtitle = "HabitFlow never writes to or modifies Health Connect"
                )
            }

            items(HealthConnectManager.PERMISSION_ITEMS, key = { it.permission }) { item ->
                val isGranted = item.permission in uiState.grantedPermissions
                ForestCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (item.isOptional) "${item.title} (Optional)" else item.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPillBadge(
                            label = if (isGranted) "Granted" else "Not Granted",
                            color = if (isGranted) tokens.vibrantAccent else tokens.mutedText
                        )
                    }
                }
            }

            // 3. Actions: Grant, Optional Background Read, Sync, System Settings, Disconnect
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            permissionLauncher.launch(HealthConnectManager.CORE_READ_PERMISSIONS)
                        },
                        enabled = uiState.availability == HealthConnectAvailability.AVAILABLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("grant_health_permissions_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                    ) {
                        Text(
                            text = if (uiState.hasCorePermissions) "Review / Grant Permissions" else "Grant Health Connect Permissions",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (uiState.availability == HealthConnectAvailability.AVAILABLE &&
                        uiState.backgroundReadSupported &&
                        uiState.hasCorePermissions &&
                        !uiState.hasBackgroundPermission
                    ) {
                        OutlinedButton(
                            onClick = {
                                permissionLauncher.launch(setOf(HealthConnectManager.PERM_READ_BACKGROUND))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_background_read_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Grant Optional Background Read Permission")
                        }
                    }

                    if (uiState.hasCorePermissions) {
                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sync_fitness_now_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (uiState.isRefreshing) "Refreshing…" else "Refresh Fitness Data Now")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenHealthConnectSettings,
                        enabled = uiState.availability == HealthConnectAvailability.AVAILABLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_health_connect_settings_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Manage or Revoke in System Settings")
                    }

                    if (uiState.isConnected || uiState.hasCorePermissions) {
                        Button(
                            onClick = { showDisconnectConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("disconnect_health_connect_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                        ) {
                            Text("Disconnect Integration", color = MaterialTheme.colorScheme.onError)
                        }
                    }
                }
            }
        }
    }

    if (showDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirm = false },
            containerColor = tokens.cardSurface,
            title = { Text("Disconnect Health Connect?") },
            text = {
                Text("HabitFlow will stop refreshing fitness data and cancel any scheduled background sync. Your Health Connect records remain untouched. To revoke OS-level permissions, use 'Manage or Revoke in System Settings'.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDisconnect()
                        showDisconnectConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.missedColor)
                ) {
                    Text("Disconnect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
