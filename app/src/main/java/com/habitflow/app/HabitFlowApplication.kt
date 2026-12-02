package com.habitflow.app

import android.app.Application
import com.habitflow.app.data.auth.GoogleAuthManager
import com.habitflow.app.data.fitness.HealthConnectManager
import com.habitflow.app.data.local.HabitFlowDatabase
import com.habitflow.app.data.preferences.UserPreferencesManager
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.worker.FitnessSyncScheduler
import com.habitflow.app.worker.ReminderNotificationHelper
import com.habitflow.app.worker.ReminderScheduler

class HabitFlowApplication : Application() {
    lateinit var database: HabitFlowDatabase
        private set
    lateinit var preferencesManager: UserPreferencesManager
        private set
    lateinit var repository: HabitFlowRepository
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set
    lateinit var healthConnectManager: HealthConnectManager
        private set
    lateinit var fitnessSyncScheduler: FitnessSyncScheduler
        private set
    lateinit var googleAuthManager: GoogleAuthManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = HabitFlowDatabase.getInstance(this)
        preferencesManager = UserPreferencesManager(this)
        repository = HabitFlowRepository(database, preferencesManager)
        reminderScheduler = ReminderScheduler(this)
        healthConnectManager = HealthConnectManager(this)
        fitnessSyncScheduler = FitnessSyncScheduler(this)
        googleAuthManager = GoogleAuthManager()
        ReminderNotificationHelper.createNotificationChannels(this)
    }
}
