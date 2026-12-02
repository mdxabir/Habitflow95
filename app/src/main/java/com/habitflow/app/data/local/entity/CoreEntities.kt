package com.habitflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "salah_logs",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "prayerName"], unique = true)
    ]
)
data class SalahLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // yyyy-MM-dd
    val prayerName: String, // FAJR, DHUHR, ASR, MAGHRIB, ISHA
    val status: String, // JAMAAT, ALONE, QAZA, MISSED
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["date"], unique = true)]
)
data class JournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // yyyy-MM-dd
    val achievements: String = "",
    val whatILearned: String = "",
    val whatToImprove: String = "",
    val mood: String = "CALM", // GRATEFUL, FOCUSED, CALM, TIRED, STRESSED
    val personalNotes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["type"]),
        Index(value = ["referenceId"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // HABIT, STUDY, SALAH, CUSTOM
    val subType: String = "", // TES, OBS, SEI, FAJR..ISHA, or empty
    val referenceId: Long? = null,
    val title: String,
    val message: String,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val selectedDays: String = "1,2,3,4,5,6,7", // ISO 1=Mon..7=Sun
    val enabled: Boolean = true,
    val useExactAlarm: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val profileName: String = "Learner",
    val themeMode: String = "DARK", // DARK, LIGHT, SYSTEM
    val hapticFeedbackEnabled: Boolean = true,
    val masterNotificationsEnabled: Boolean = false,
    val dailyStudyGoalMinutes: Int = 120,
    val weeklyStudyGoalMinutes: Int = 840,
    val firstDayOfWeek: Int = 1 // 1 = Monday, 7 = Sunday, 6 = Saturday
)

enum class SalahPrayer(val key: String, val displayName: String) {
    FAJR("FAJR", "Fajr"),
    DHUHR("DHUHR", "Dhuhr"),
    ASR("ASR", "Asr"),
    MAGHRIB("MAGHRIB", "Maghrib"),
    ISHA("ISHA", "Isha");

    companion object {
        fun fromKey(key: String): SalahPrayer =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FAJR
    }
}

enum class SalahStatus(val key: String, val displayName: String) {
    JAMAAT("JAMAAT", "Jamaat"),
    ALONE("ALONE", "Alone"),
    QAZA("QAZA", "Qaza"),
    MISSED("MISSED", "Missed");

    companion object {
        fun fromKey(key: String?): SalahStatus? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

object ReminderType {
    const val HABIT = "HABIT"
    const val STUDY = "STUDY"
    const val SALAH = "SALAH"
    const val CUSTOM = "CUSTOM"
}

object HabitCategory {
    val all = listOf(
        "Study",
        "Health",
        "Fitness",
        "Islamic",
        "Personal Development",
        "Other"
    )
}

object HabitFrequency {
    const val DAILY = "DAILY"
    const val SELECTED_DAYS = "SELECTED_DAYS"
    const val WEEKLY = "WEEKLY"
}

object JournalMood {
    val all = listOf("GRATEFUL", "FOCUSED", "CALM", "TIRED", "STRESSED")
    fun label(mood: String): String = when (mood) {
        "GRATEFUL" -> "Grateful"
        "FOCUSED" -> "Focused"
        "CALM" -> "Calm"
        "TIRED" -> "Tired"
        "STRESSED" -> "Stressed"
        else -> "Calm"
    }
}
