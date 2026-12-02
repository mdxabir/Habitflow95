package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import com.habitflow.app.HabitFlowApplication
import com.habitflow.app.ui.navigation.HabitFlowApp
import com.habitflow.app.ui.viewmodel.FitnessViewModel
import com.habitflow.app.ui.viewmodel.HabitFlowViewModel
import com.habitflow.app.worker.ReminderNotificationHelper

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingDeepLinkRoute = intent?.getStringExtra(ReminderNotificationHelper.EXTRA_TARGET_ROUTE)

        val app = application as HabitFlowApplication
        val viewModel = ViewModelProvider(
            this,
            HabitFlowViewModel.Factory(app.repository, app.reminderScheduler)
        )[HabitFlowViewModel::class.java]

        val fitnessViewModel = ViewModelProvider(
            this,
            FitnessViewModel.Factory(
                repository = app.repository,
                healthConnectManager = app.healthConnectManager,
                fitnessSyncScheduler = app.fitnessSyncScheduler,
                googleAuthManager = app.googleAuthManager
            )
        )[FitnessViewModel::class.java]

        setContent {
            HabitFlowApp(
                viewModel = viewModel,
                fitnessViewModel = fitnessViewModel,
                deepLinkRoute = pendingDeepLinkRoute,
                onDeepLinkConsumed = { pendingDeepLinkRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkRoute = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TARGET_ROUTE)
    }
}
