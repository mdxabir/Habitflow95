package com.habitflow.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitflow.app.data.auth.GoogleAuthManager
import com.habitflow.app.data.auth.GoogleSignInResult
import com.habitflow.app.data.fitness.FitnessSyncOutcome
import com.habitflow.app.data.fitness.HealthConnectAvailability
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessSyncStateEntity
import com.habitflow.app.data.local.entity.FitnessSyncStatus
import com.habitflow.app.data.preferences.GoogleAccountProfile
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.util.DateUtils
import com.habitflow.app.util.FitnessAnalyticsHelper
import com.habitflow.app.util.FitnessDateRangeMode
import com.habitflow.app.util.FitnessPeriodStats
import com.habitflow.app.worker.FitnessSyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FitnessUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet(),
    val backgroundReadSupported: Boolean = false,
    val isRefreshing: Boolean = false,
    val isGoogleAuthBusy: Boolean = false,
    val googleSignInConfigured: Boolean = false,
    val googleAccount: GoogleAccountProfile? = null,
    val autoRefreshEnabled: Boolean = true,
    val backgroundRefreshEnabled: Boolean = false,
    val dailyStepGoal: Int = 8000,
    val syncState: FitnessSyncStateEntity = FitnessSyncStateEntity(),
    val dateRangeMode: FitnessDateRangeMode = FitnessDateRangeMode.TODAY,
    val customStartIso: String = DateUtils.toIso(LocalDate.now().minusDays(6)),
    val customEndIso: String = DateUtils.todayIso(),
    val todaySummary: DailyFitnessSummaryEntity? = null,
    val periodStats: FitnessPeriodStats = FitnessAnalyticsHelper.aggregatePeriodStats(
        emptyList(), LocalDate.now(), LocalDate.now()
    ),
    val allActivities: List<FitnessActivityEntity> = emptyList(),
    val filteredActivities: List<FitnessActivityEntity> = emptyList()
) {
    val hasCorePermissions: Boolean
        get() = grantedPermissions.any { it in HealthConnectManager.CORE_READ_PERMISSIONS }

    val hasBackgroundPermission: Boolean
        get() = HealthConnectManager.PERM_READ_BACKGROUND in grantedPermissions

    val isConnected: Boolean
        get() = availability == HealthConnectAvailability.AVAILABLE &&
            hasCorePermissions &&
            syncState.isConnected
}

private data class FitnessControlsState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet(),
    val backgroundReadSupported: Boolean = false,
    val isRefreshing: Boolean = false,
    val isGoogleAuthBusy: Boolean = false,
    val dateRangeMode: FitnessDateRangeMode = FitnessDateRangeMode.TODAY,
    val customStartIso: String = DateUtils.toIso(LocalDate.now().minusDays(6)),
    val customEndIso: String = DateUtils.todayIso()
)

class FitnessViewModel(
    private val repository: HabitFlowRepository,
    private val healthConnectManager: HealthConnectManager,
    private val fitnessSyncScheduler: FitnessSyncScheduler,
    private val googleAuthManager: GoogleAuthManager
) : ViewModel() {

    private val _controls = MutableStateFlow(FitnessControlsState())
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val uiState: StateFlow<FitnessUiState> = combine(
        repository.fitnessActivitiesFlow,
        repository.dailyFitnessSummariesFlow,
        repository.fitnessSyncStateFlow,
        repository.preferencesFlow,
        _controls
    ) { activities, summaries, syncStateOpt, prefs, controls ->
        val syncState = syncStateOpt ?: FitnessSyncStateEntity()
        val today = LocalDate.now()
        val todayIso = DateUtils.toIso(today)
        val todaySummary = summaries.firstOrNull { it.date == todayIso }

        val (startDate, endDate) = FitnessAnalyticsHelper.resolveDateBounds(
            mode = controls.dateRangeMode,
            customStartIso = controls.customStartIso,
            customEndIso = controls.customEndIso,
            today = today,
            firstDayOfWeek = prefs.firstDayOfWeek
        )
        val periodStats = FitnessAnalyticsHelper.aggregatePeriodStats(
            summaries = summaries,
            startDate = startDate,
            endDate = endDate
        )
        val filteredActs = activities.filter { it.date in periodStats.startDateIso..periodStats.endDateIso }

        FitnessUiState(
            availability = controls.availability,
            grantedPermissions = controls.grantedPermissions,
            backgroundReadSupported = controls.backgroundReadSupported,
            isRefreshing = controls.isRefreshing,
            isGoogleAuthBusy = controls.isGoogleAuthBusy,
            googleSignInConfigured = googleAuthManager.isConfigured(),
            googleAccount = prefs.googleAccount,
            autoRefreshEnabled = prefs.fitnessAutoRefreshEnabled,
            backgroundRefreshEnabled = prefs.fitnessBackgroundRefreshEnabled,
            dailyStepGoal = prefs.dailyStepGoal,
            syncState = syncState,
            dateRangeMode = controls.dateRangeMode,
            customStartIso = controls.customStartIso,
            customEndIso = controls.customEndIso,
            todaySummary = todaySummary,
            periodStats = periodStats,
            allActivities = activities,
            filteredActivities = filteredActs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FitnessUiState(googleSignInConfigured = googleAuthManager.isConfigured())
    )

    init {
        refreshHealthConnectStatus()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val availability = healthConnectManager.checkAvailability()
            val granted = if (availability == HealthConnectAvailability.AVAILABLE) {
                healthConnectManager.getGrantedPermissions()
            } else emptySet()
            val bgSupported = if (availability == HealthConnectAvailability.AVAILABLE) {
                healthConnectManager.isBackgroundReadSupported()
            } else false

            _controls.value = _controls.value.copy(
                availability = availability,
                grantedPermissions = granted,
                backgroundReadSupported = bgSupported
            )

            // Detect revocation if previously connected
            val currentSync = repository.getFitnessSyncStateSync()
            if (currentSync?.isConnected == true && !healthConnectManager.hasAnyCorePermission(granted)) {
                repository.applyFitnessSyncOutcome(FitnessSyncOutcome.PermissionRevoked(granted))
                fitnessSyncScheduler.cancelPeriodicRefresh()
            }
        }
    }

    fun onPermissionsResult(granted: Set<String>) {
        viewModelScope.launch {
            val availability = healthConnectManager.checkAvailability()
            val actualGranted = if (availability == HealthConnectAvailability.AVAILABLE) {
                healthConnectManager.getGrantedPermissions().ifEmpty { granted }
            } else granted

            _controls.value = _controls.value.copy(
                availability = availability,
                grantedPermissions = actualGranted
            )

            if (healthConnectManager.hasAnyCorePermission(actualGranted)) {
                postMessage("Health Connect permissions granted. Importing fitness data…")
                syncFitnessData(forceFullRefresh = true)
            } else {
                repository.applyFitnessSyncOutcome(FitnessSyncOutcome.PermissionRevoked(actualGranted))
                postMessage("No Health Connect read permissions granted.")
            }
        }
    }

    fun onFitnessScreenOpened() {
        viewModelScope.launch {
            refreshHealthConnectStatus()
            val prefs = repository.getPreferencesSnapshot()
            val availability = healthConnectManager.checkAvailability()
            if (availability != HealthConnectAvailability.AVAILABLE) return@launch
            val granted = healthConnectManager.getGrantedPermissions()
            if (prefs.fitnessAutoRefreshEnabled && healthConnectManager.hasAnyCorePermission(granted)) {
                syncFitnessData(forceFullRefresh = false)
            }
        }
    }

    fun syncFitnessData(forceFullRefresh: Boolean = false) {
        if (_controls.value.isRefreshing) return
        viewModelScope.launch {
            _controls.value = _controls.value.copy(isRefreshing = true)
            try {
                val existing = repository.getFitnessSyncStateSync()
                val token = if (forceFullRefresh) null else existing?.changesToken
                val outcome = healthConnectManager.syncFitnessData(
                    existingChangesToken = token,
                    daysBack = 30
                )
                repository.applyFitnessSyncOutcome(outcome)

                val availability = healthConnectManager.checkAvailability()
                val granted = if (availability == HealthConnectAvailability.AVAILABLE) {
                    healthConnectManager.getGrantedPermissions()
                } else emptySet()
                _controls.value = _controls.value.copy(
                    availability = availability,
                    grantedPermissions = granted
                )

                when (outcome) {
                    is FitnessSyncOutcome.Success -> {
                        if (outcome.hasAnyData) {
                            postMessage("Fitness data refreshed")
                        } else {
                            postMessage("Connected — no fitness records found in Health Connect yet")
                        }
                    }
                    is FitnessSyncOutcome.PermissionRevoked -> {
                        fitnessSyncScheduler.cancelPeriodicRefresh()
                        postMessage("Health Connect permissions missing or revoked")
                    }
                    is FitnessSyncOutcome.Unavailable -> {
                        postMessage("Health Connect is unavailable on this device")
                    }
                    is FitnessSyncOutcome.Error -> {
                        postMessage(outcome.message)
                    }
                }
            } finally {
                _controls.value = _controls.value.copy(isRefreshing = false)
            }
        }
    }

    fun setDateRangeMode(mode: FitnessDateRangeMode) {
        _controls.value = _controls.value.copy(dateRangeMode = mode)
    }

    fun setCustomDateRange(startIso: String, endIso: String) {
        val safeStart = DateUtils.toIso(DateUtils.parseIso(startIso))
        val safeEnd = DateUtils.toIso(DateUtils.parseIso(endIso))
        _controls.value = _controls.value.copy(
            dateRangeMode = FitnessDateRangeMode.CUSTOM,
            customStartIso = safeStart,
            customEndIso = safeEnd
        )
    }

    fun openHealthConnectSettings() {
        val opened = healthConnectManager.openHealthConnectSettings()
        if (!opened) postMessage("Could not open Health Connect settings")
    }

    fun openInstallHealthConnect() {
        val opened = healthConnectManager.openInstallHealthConnect()
        if (!opened) postMessage("Could not open Play Store for Health Connect")
    }

    fun disconnectHealthConnect() {
        viewModelScope.launch {
            fitnessSyncScheduler.cancelPeriodicRefresh()
            repository.disconnectHealthConnect()
            postMessage("Disconnected from Health Connect. You can also revoke system permissions in Health Connect settings.")
        }
    }

    fun deleteLocalFitnessData() {
        viewModelScope.launch {
            repository.clearLocalFitnessData()
            postMessage("Local fitness records deleted (Health Connect data untouched)")
        }
    }

    fun setAutoRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateFitnessAutoRefresh(enabled)
        }
    }

    fun setBackgroundRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val granted = healthConnectManager.getGrantedPermissions()
                if (!healthConnectManager.isBackgroundReadSupported()) {
                    postMessage("Background Health Connect reads are not supported on this device.")
                    return@launch
                }
                if (!healthConnectManager.hasBackgroundReadPermission(granted)) {
                    postMessage("Grant the optional Background Read permission in Connect Fitness Data first.")
                    return@launch
                }
            }
            repository.updateFitnessBackgroundRefresh(enabled)
            fitnessSyncScheduler.schedulePeriodicRefresh(enabled)
            postMessage(
                if (enabled) "Best-effort periodic background refresh enabled"
                else "Background fitness refresh disabled"
            )
        }
    }

    fun updateDailyStepGoal(steps: Int) {
        viewModelScope.launch {
            repository.updateDailyStepGoal(steps)
            postMessage("Daily step goal updated")
        }
    }

    // --- Optional Google Account Sign-In (strictly separate from Health Connect) ---
    fun signInWithGoogle(activityContext: Context) {
        if (_controls.value.isGoogleAuthBusy) return
        viewModelScope.launch {
            _controls.value = _controls.value.copy(isGoogleAuthBusy = true)
            try {
                when (val result = googleAuthManager.signIn(activityContext)) {
                    is GoogleSignInResult.Success -> {
                        repository.saveGoogleAccountProfile(result.profile)
                        postMessage("Connected Google account: ${result.profile.email}")
                    }
                    GoogleSignInResult.Cancelled -> {
                        // User cancelled silently
                    }
                    GoogleSignInResult.NotConfigured -> {
                        postMessage("Configure GOOGLE_WEB_CLIENT_ID in AI Studio Secrets to enable Google Sign-In.")
                    }
                    is GoogleSignInResult.Error -> {
                        postMessage(result.message)
                    }
                }
            } finally {
                _controls.value = _controls.value.copy(isGoogleAuthBusy = false)
            }
        }
    }

    fun disconnectGoogleAccount(context: Context) {
        viewModelScope.launch {
            googleAuthManager.signOut(context)
            repository.clearGoogleAccountProfile()
            postMessage("Google account disconnected")
        }
    }

    class Factory(
        private val repository: HabitFlowRepository,
        private val healthConnectManager: HealthConnectManager,
        private val fitnessSyncScheduler: FitnessSyncScheduler,
        private val googleAuthManager: GoogleAuthManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FitnessViewModel(
                repository = repository,
                healthConnectManager = healthConnectManager,
                fitnessSyncScheduler = fitnessSyncScheduler,
                googleAuthManager = googleAuthManager
            ) as T
        }
    }
}
