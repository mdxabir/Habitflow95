package com.habitflow.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.habitFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "habitflow_preferences"
)

enum class ThemeMode(val key: String, val label: String) {
    DARK("DARK", "Dark"),
    LIGHT("LIGHT", "Light"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DARK
    }
}

data class GoogleAccountProfile(
    val displayName: String,
    val email: String,
    val photoUrl: String? = null
)

data class UserPreferences(
    val profileName: String = "Learner",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hapticFeedbackEnabled: Boolean = true,
    val masterNotificationsEnabled: Boolean = false,
    val notificationPermissionPrompted: Boolean = false,
    val dailyStudyGoalMinutes: Int = 120,
    val weeklyStudyGoalMinutes: Int = 840,
    val firstDayOfWeek: Int = 1, // 1 = Monday, 6 = Saturday, 7 = Sunday
    // Fitness preferences
    val fitnessAutoRefreshEnabled: Boolean = true,
    val fitnessBackgroundRefreshEnabled: Boolean = false,
    val dailyStepGoal: Int = 8000,
    // Optional Google Sign-In display metadata ONLY (never passwords or OAuth tokens)
    val googleAccount: GoogleAccountProfile? = null
)

class UserPreferencesManager(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val MASTER_NOTIFICATIONS = booleanPreferencesKey("master_notifications")
        val NOTIFICATION_PROMPTED = booleanPreferencesKey("notification_prompted")
        val DAILY_STUDY_GOAL_MIN = intPreferencesKey("daily_study_goal_min")
        val WEEKLY_STUDY_GOAL_MIN = intPreferencesKey("weekly_study_goal_min")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val FITNESS_AUTO_REFRESH = booleanPreferencesKey("fitness_auto_refresh")
        val FITNESS_BG_REFRESH = booleanPreferencesKey("fitness_bg_refresh")
        val DAILY_STEP_GOAL = intPreferencesKey("daily_step_goal")
        val GOOGLE_ACCOUNT_NAME = stringPreferencesKey("google_account_name")
        val GOOGLE_ACCOUNT_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_ACCOUNT_PHOTO = stringPreferencesKey("google_account_photo")
    }

    val preferencesFlow: Flow<UserPreferences> = context.habitFlowDataStore.data.map { prefs ->
        val email = prefs[Keys.GOOGLE_ACCOUNT_EMAIL]
        val googleProfile = if (!email.isNullOrBlank()) {
            GoogleAccountProfile(
                displayName = prefs[Keys.GOOGLE_ACCOUNT_NAME] ?: email.substringBefore("@"),
                email = email,
                photoUrl = prefs[Keys.GOOGLE_ACCOUNT_PHOTO]
            )
        } else null

        UserPreferences(
            profileName = prefs[Keys.PROFILE_NAME] ?: "Learner",
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            masterNotificationsEnabled = prefs[Keys.MASTER_NOTIFICATIONS] ?: false,
            notificationPermissionPrompted = prefs[Keys.NOTIFICATION_PROMPTED] ?: false,
            dailyStudyGoalMinutes = prefs[Keys.DAILY_STUDY_GOAL_MIN] ?: 120,
            weeklyStudyGoalMinutes = prefs[Keys.WEEKLY_STUDY_GOAL_MIN] ?: 840,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK] ?: 1,
            fitnessAutoRefreshEnabled = prefs[Keys.FITNESS_AUTO_REFRESH] ?: true,
            fitnessBackgroundRefreshEnabled = prefs[Keys.FITNESS_BG_REFRESH] ?: false,
            dailyStepGoal = prefs[Keys.DAILY_STEP_GOAL] ?: 8000,
            googleAccount = googleProfile
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun updateProfileName(name: String) {
        context.habitFlowDataStore.edit { it[Keys.PROFILE_NAME] = name.trim().ifEmpty { "Learner" } }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.habitFlowDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.habitFlowDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun updateMasterNotifications(enabled: Boolean) {
        context.habitFlowDataStore.edit { it[Keys.MASTER_NOTIFICATIONS] = enabled }
    }

    suspend fun markNotificationPermissionPrompted() {
        context.habitFlowDataStore.edit { it[Keys.NOTIFICATION_PROMPTED] = true }
    }

    suspend fun updateStudyGoals(dailyMinutes: Int, weeklyMinutes: Int) {
        context.habitFlowDataStore.edit {
            it[Keys.DAILY_STUDY_GOAL_MIN] = dailyMinutes.coerceAtLeast(15)
            it[Keys.WEEKLY_STUDY_GOAL_MIN] = weeklyMinutes.coerceAtLeast(60)
        }
    }

    suspend fun updateFirstDayOfWeek(dayOfWeek: Int) {
        context.habitFlowDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = dayOfWeek }
    }

    suspend fun updateFitnessAutoRefresh(enabled: Boolean) {
        context.habitFlowDataStore.edit { it[Keys.FITNESS_AUTO_REFRESH] = enabled }
    }

    suspend fun updateFitnessBackgroundRefresh(enabled: Boolean) {
        context.habitFlowDataStore.edit { it[Keys.FITNESS_BG_REFRESH] = enabled }
    }

    suspend fun updateDailyStepGoal(steps: Int) {
        context.habitFlowDataStore.edit { it[Keys.DAILY_STEP_GOAL] = steps.coerceIn(1000, 100000) }
    }

    suspend fun saveGoogleAccountProfile(profile: GoogleAccountProfile) {
        context.habitFlowDataStore.edit {
            it[Keys.GOOGLE_ACCOUNT_NAME] = profile.displayName
            it[Keys.GOOGLE_ACCOUNT_EMAIL] = profile.email
            if (!profile.photoUrl.isNullOrBlank()) {
                it[Keys.GOOGLE_ACCOUNT_PHOTO] = profile.photoUrl
            } else {
                it.remove(Keys.GOOGLE_ACCOUNT_PHOTO)
            }
        }
    }

    suspend fun clearGoogleAccountProfile() {
        context.habitFlowDataStore.edit {
            it.remove(Keys.GOOGLE_ACCOUNT_NAME)
            it.remove(Keys.GOOGLE_ACCOUNT_EMAIL)
            it.remove(Keys.GOOGLE_ACCOUNT_PHOTO)
        }
    }

    suspend fun applyPreferences(prefs: UserPreferences) {
        context.habitFlowDataStore.edit {
            it[Keys.PROFILE_NAME] = prefs.profileName
            it[Keys.THEME_MODE] = prefs.themeMode.key
            it[Keys.HAPTIC_ENABLED] = prefs.hapticFeedbackEnabled
            it[Keys.MASTER_NOTIFICATIONS] = prefs.masterNotificationsEnabled
            it[Keys.DAILY_STUDY_GOAL_MIN] = prefs.dailyStudyGoalMinutes
            it[Keys.WEEKLY_STUDY_GOAL_MIN] = prefs.weeklyStudyGoalMinutes
            it[Keys.FIRST_DAY_OF_WEEK] = prefs.firstDayOfWeek
        }
    }

    suspend fun resetAll() {
        context.habitFlowDataStore.edit { it.clear() }
    }
}
