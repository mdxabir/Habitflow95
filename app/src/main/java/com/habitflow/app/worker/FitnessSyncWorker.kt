package com.habitflow.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.habitflow.app.data.fitness.FitnessSyncOutcome
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.data.local.HabitFlowDatabase
import com.habitflow.app.data.preferences.UserPreferencesManager
import com.habitflow.app.data.repository.HabitFlowRepository
import java.util.concurrent.TimeUnit

class FitnessSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesManager(applicationContext).getSnapshot()
        if (!prefs.fitnessBackgroundRefreshEnabled) return Result.success()

        val hcManager = HealthConnectManager(applicationContext)
        val granted = hcManager.getGrantedPermissions()
        // Background read strictly requires Health Connect background read permission
        if (!hcManager.hasBackgroundReadPermission(granted) || !hcManager.hasAnyCorePermission(granted)) {
            return Result.success()
        }

        val db = HabitFlowDatabase.getInstance(applicationContext)
        val repository = HabitFlowRepository(db, UserPreferencesManager(applicationContext))
        val existingState = repository.getFitnessSyncStateSync()

        val outcome = hcManager.syncFitnessData(
            existingChangesToken = existingState?.changesToken,
            daysBack = 14
        )
        repository.applyFitnessSyncOutcome(outcome)

        return when (outcome) {
            is FitnessSyncOutcome.Error -> Result.retry()
            else -> Result.success()
        }
    }
}

class FitnessSyncScheduler(private val context: Context) {

    companion object {
        const val UNIQUE_BG_SYNC_WORK = "habitflow_fitness_background_sync"
    }

    /**
     * Schedules best-effort periodic WorkManager refresh (every 6 hours; Android WorkManager
     * minimum interval is 15 minutes and does not guarantee exact real-time execution).
     */
    fun schedulePeriodicRefresh(enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(UNIQUE_BG_SYNC_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<FitnessSyncWorker>(6, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            UNIQUE_BG_SYNC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicRefresh() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_BG_SYNC_WORK)
    }
}
