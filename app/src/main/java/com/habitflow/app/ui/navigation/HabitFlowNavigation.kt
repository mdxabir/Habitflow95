package com.habitflow.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.habitflow.app.ui.components.FloatingBottomNavBar
import com.habitflow.app.ui.components.TopLevelDestination
import com.habitflow.app.ui.screens.CalendarScreen
import com.habitflow.app.ui.screens.ConnectFitnessScreen
import com.habitflow.app.ui.screens.FitnessScreen
import com.habitflow.app.ui.screens.HabitsScreen
import com.habitflow.app.ui.screens.HomeScreen
import com.habitflow.app.ui.screens.InsightsScreen
import com.habitflow.app.ui.screens.JournalScreen
import com.habitflow.app.ui.screens.NotificationsScreen
import com.habitflow.app.ui.screens.SalahScreen
import com.habitflow.app.ui.screens.SettingsScreen
import com.habitflow.app.ui.screens.StudyOBSScreen
import com.habitflow.app.ui.screens.StudySEIScreen
import com.habitflow.app.ui.screens.StudyScreen
import com.habitflow.app.ui.screens.StudyTESScreen
import com.habitflow.app.ui.theme.HabitFlowTheme
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.viewmodel.FitnessViewModel
import com.habitflow.app.ui.viewmodel.HabitFlowViewModel
import com.habitflow.app.util.DateUtils

object HabitFlowRoutes {
    const val HOME = "home"
    const val HABITS = "habits"
    const val STUDY = "study"
    const val SALAH = "salah"
    const val INSIGHTS = "insights"

    const val FITNESS = "fitness"
    const val CONNECT_FITNESS = "connect_fitness"
    const val STUDY_TES = "study_tes"
    const val STUDY_OBS = "study_obs"
    const val STUDY_SEI = "study_sei"
    const val JOURNAL = "journal?date={date}"
    const val CALENDAR = "calendar"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"

    fun journalRoute(dateIso: String = DateUtils.todayIso()): String = "journal?date=$dateIso"

    val topLevelRoutes = setOf(HOME, HABITS, STUDY, SALAH, INSIGHTS)
}

@Composable
fun HabitFlowApp(
    viewModel: HabitFlowViewModel,
    fitnessViewModel: FitnessViewModel,
    deepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val fitnessUiState by fitnessViewModel.uiState.collectAsStateWithLifecycle()
    val fitnessStatusMessage by fitnessViewModel.statusMessage.collectAsStateWithLifecycle()

    HabitFlowTheme(themeMode = uiState.preferences.themeMode) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: HabitFlowRoutes.HOME
        val isTopLevel = currentRoute in HabitFlowRoutes.topLevelRoutes
        val snackbarHostState = remember { SnackbarHostState() }
        val tokens = HabitFlowThemeTokens.colors

        LaunchedEffect(statusMessage) {
            val msg = statusMessage
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearStatusMessage()
            }
        }

        LaunchedEffect(fitnessStatusMessage) {
            val msg = fitnessStatusMessage
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                fitnessViewModel.clearStatusMessage()
            }
        }

        LaunchedEffect(deepLinkRoute) {
            if (!deepLinkRoute.isNullOrBlank()) {
                val target = when (deepLinkRoute) {
                    "habits" -> HabitFlowRoutes.HABITS
                    "study" -> HabitFlowRoutes.STUDY
                    "salah" -> HabitFlowRoutes.SALAH
                    "insights" -> HabitFlowRoutes.INSIGHTS
                    "fitness" -> HabitFlowRoutes.FITNESS
                    "notifications" -> HabitFlowRoutes.NOTIFICATIONS
                    else -> HabitFlowRoutes.HOME
                }
                navController.navigate(target) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                onDeepLinkConsumed()
            }
        }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useNavigationRail = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && isTopLevel) {
                    NavigationRail(
                        containerColor = tokens.navCapsuleBackground,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TopLevelDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = tokens.navActiveIcon,
                                    selectedTextColor = tokens.navActiveIcon,
                                    indicatorColor = tokens.navActivePill,
                                    unselectedIconColor = tokens.navInactiveIcon,
                                    unselectedTextColor = tokens.navInactiveIcon
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = HabitFlowRoutes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(HabitFlowRoutes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                fitnessUiState = fitnessUiState,
                                onNavigateToHabits = { navigateTopLevel(HabitFlowRoutes.HABITS) },
                                onNavigateToStudy = { navigateTopLevel(HabitFlowRoutes.STUDY) },
                                onNavigateToSalah = { navigateTopLevel(HabitFlowRoutes.SALAH) },
                                onNavigateToFitness = { navController.navigate(HabitFlowRoutes.FITNESS) },
                                onNavigateToJournal = { navController.navigate(HabitFlowRoutes.journalRoute()) },
                                onNavigateToCalendar = { navController.navigate(HabitFlowRoutes.CALENDAR) },
                                onNavigateToNotifications = { navController.navigate(HabitFlowRoutes.NOTIFICATIONS) },
                                onNavigateToSettings = { navController.navigate(HabitFlowRoutes.SETTINGS) },
                                onQuickAddTES = viewModel::saveTESRecord
                            )
                        }

                        composable(HabitFlowRoutes.HABITS) {
                            HabitsScreen(
                                uiState = uiState,
                                onSaveHabit = viewModel::saveHabit,
                                onDeleteHabit = viewModel::deleteHabit,
                                onToggleCompletion = viewModel::toggleHabitCompletion
                            )
                        }

                        composable(HabitFlowRoutes.STUDY) {
                            StudyScreen(
                                uiState = uiState,
                                onOpenTES = { navController.navigate(HabitFlowRoutes.STUDY_TES) },
                                onOpenOBS = { navController.navigate(HabitFlowRoutes.STUDY_OBS) },
                                onOpenSEI = { navController.navigate(HabitFlowRoutes.STUDY_SEI) }
                            )
                        }

                        composable(HabitFlowRoutes.STUDY_TES) {
                            StudyTESScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onAddTESRecord = viewModel::saveTESRecord,
                                onDeleteTESRecord = viewModel::deleteTESRecord
                            )
                        }

                        composable(HabitFlowRoutes.STUDY_OBS) {
                            StudyOBSScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onAddSLYBook = { name, pages -> viewModel.saveSLYBook(name, pages) },
                                onDeleteSLYBook = viewModel::deleteSLYBook,
                                onAddSLYLog = viewModel::addSLYReadingLog,
                                onDeleteSLYLog = viewModel::deleteSLYReadingLog,
                                onCompleteSLYBook = viewModel::markSLYBookCompleted,
                                onReopenSLYBook = viewModel::reopenSLYBook,
                                onAddETCBook = { name, pages -> viewModel.saveETCBook(name, pages) },
                                onDeleteETCBook = viewModel::deleteETCBook,
                                onAddETCLog = viewModel::addETCReadingLog,
                                onDeleteETCLog = viewModel::deleteETCReadingLog,
                                onCompleteETCBook = viewModel::markETCBookCompleted,
                                onReopenETCBook = viewModel::reopenETCBook
                            )
                        }

                        composable(HabitFlowRoutes.STUDY_SEI) {
                            StudySEIScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onAddQuran = viewModel::saveQuranRecord,
                                onDeleteQuran = viewModel::deleteQuranRecord,
                                onAddHadith = viewModel::saveHadithRecord,
                                onDeleteHadith = viewModel::deleteHadithRecord
                            )
                        }

                        composable(HabitFlowRoutes.SALAH) {
                            SalahScreen(
                                uiState = uiState,
                                onSaveSalah = viewModel::saveSalahStatus,
                                onClearSalah = viewModel::clearSalahStatus
                            )
                        }

                        composable(HabitFlowRoutes.INSIGHTS) {
                            InsightsScreen(
                                uiState = uiState,
                                fitnessUiState = fitnessUiState,
                                onOpenFitness = { navController.navigate(HabitFlowRoutes.FITNESS) },
                                onOpenCalendar = { navController.navigate(HabitFlowRoutes.CALENDAR) },
                                onOpenJournal = { navController.navigate(HabitFlowRoutes.journalRoute()) },
                                onOpenNotifications = { navController.navigate(HabitFlowRoutes.NOTIFICATIONS) },
                                onOpenSettings = { navController.navigate(HabitFlowRoutes.SETTINGS) }
                            )
                        }

                        composable(HabitFlowRoutes.FITNESS) {
                            FitnessScreen(
                                uiState = fitnessUiState,
                                onBack = { navController.popBackStack() },
                                onScreenOpened = fitnessViewModel::onFitnessScreenOpened,
                                onRefresh = { fitnessViewModel.syncFitnessData(forceFullRefresh = false) },
                                onOpenConnectFitness = { navController.navigate(HabitFlowRoutes.CONNECT_FITNESS) },
                                onSelectDateRangeMode = fitnessViewModel::setDateRangeMode,
                                onSetCustomDateRange = fitnessViewModel::setCustomDateRange
                            )
                        }

                        composable(HabitFlowRoutes.CONNECT_FITNESS) {
                            ConnectFitnessScreen(
                                uiState = fitnessUiState,
                                onBack = { navController.popBackStack() },
                                onRefreshStatus = fitnessViewModel::refreshHealthConnectStatus,
                                onPermissionsResult = fitnessViewModel::onPermissionsResult,
                                onSyncNow = { fitnessViewModel.syncFitnessData(forceFullRefresh = true) },
                                onInstallOrUpdateHealthConnect = fitnessViewModel::openInstallHealthConnect,
                                onOpenHealthConnectSettings = fitnessViewModel::openHealthConnectSettings,
                                onDisconnect = fitnessViewModel::disconnectHealthConnect
                            )
                        }

                        composable(
                            route = HabitFlowRoutes.JOURNAL,
                            arguments = listOf(
                                navArgument("date") {
                                    type = NavType.StringType
                                    defaultValue = DateUtils.todayIso()
                                }
                            )
                        ) { backStackEntry ->
                            val dateArg = backStackEntry.arguments?.getString("date") ?: DateUtils.todayIso()
                            JournalScreen(
                                uiState = uiState,
                                initialDateIso = dateArg,
                                onBack = { navController.popBackStack() },
                                onSaveEntry = viewModel::saveJournalEntry,
                                onDeleteEntry = viewModel::deleteJournalEntry
                            )
                        }

                        composable(HabitFlowRoutes.CALENDAR) {
                            CalendarScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onToggleHabitOnDate = { habitId, date, done ->
                                    viewModel.toggleHabitCompletion(habitId, date, done)
                                },
                                onCycleSalahStatus = { date, prayer, status ->
                                    viewModel.saveSalahStatus(date, prayer, status, "")
                                },
                                onOpenJournalForDate = { date ->
                                    navController.navigate(HabitFlowRoutes.journalRoute(date))
                                }
                            )
                        }

                        composable(HabitFlowRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                uiState = uiState,
                                canScheduleExactAlarms = viewModel.canScheduleExactAlarms(),
                                onBack = { navController.popBackStack() },
                                onSetMasterEnabled = viewModel::setMasterNotificationsEnabled,
                                onMarkPermissionPrompted = viewModel::markNotificationPermissionPrompted,
                                onSaveReminder = viewModel::saveReminder,
                                onToggleReminder = viewModel::toggleReminder,
                                onDeleteReminder = viewModel::deleteReminder
                            )
                        }

                        composable(HabitFlowRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                fitnessUiState = fitnessUiState,
                                onBack = { navController.popBackStack() },
                                onOpenNotifications = { navController.navigate(HabitFlowRoutes.NOTIFICATIONS) },
                                onOpenConnectFitness = { navController.navigate(HabitFlowRoutes.CONNECT_FITNESS) },
                                onUpdateProfileName = viewModel::updateProfileName,
                                onUpdateThemeMode = viewModel::updateThemeMode,
                                onUpdateHapticFeedback = viewModel::updateHapticFeedback,
                                onUpdateStudyGoals = viewModel::updateStudyGoals,
                                onUpdateFirstDayOfWeek = viewModel::updateFirstDayOfWeek,
                                onSignInGoogle = fitnessViewModel::signInWithGoogle,
                                onDisconnectGoogle = fitnessViewModel::disconnectGoogleAccount,
                                onSetFitnessAutoRefresh = fitnessViewModel::setAutoRefreshEnabled,
                                onSetFitnessBackgroundRefresh = fitnessViewModel::setBackgroundRefreshEnabled,
                                onUpdateDailyStepGoal = fitnessViewModel::updateDailyStepGoal,
                                onDeleteLocalFitnessData = fitnessViewModel::deleteLocalFitnessData,
                                onGenerateBackupJson = viewModel::generateBackupJson,
                                onRestoreBackupJson = viewModel::restoreBackupJson,
                                onGenerateStudyCsv = viewModel::generateStudyCsv,
                                onClearAllData = viewModel::clearAllData
                            )
                        }
                    }

                    // Floating Capsule Bottom Navigation (Spendly design)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isTopLevel && !useNavigationRail,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        FloatingBottomNavBar(
                            currentRoute = currentRoute,
                            hapticEnabled = uiState.preferences.hapticFeedbackEnabled,
                            onSelect = { dest -> navigateTopLevel(dest.route) }
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = if (isTopLevel && !useNavigationRail) 100.dp else 20.dp
                            )
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = tokens.elevatedSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
