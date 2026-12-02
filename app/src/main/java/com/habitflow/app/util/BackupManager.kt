package com.habitflow.app.util

import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HabitLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.TESRecordEntity
import com.habitflow.app.data.local.entity.UserSettingsEntity
import org.json.JSONArray
import org.json.JSONObject

data class HabitFlowBackupData(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val tesRecords: List<TESRecordEntity>,
    val slyBooks: List<SLYBookEntity>,
    val slyLogs: List<SLYReadingLogEntity>,
    val etcBooks: List<ETCBookEntity>,
    val etcLogs: List<ETCReadingLogEntity>,
    val quranRecords: List<QuranRecordEntity>,
    val hadithRecords: List<HadithRecordEntity>,
    val salahLogs: List<SalahLogEntity>,
    val journalEntries: List<JournalEntity>,
    val reminders: List<ReminderEntity>,
    val userSettings: UserSettingsEntity
)

object BackupManager {

    fun toJson(data: HabitFlowBackupData): String {
        val root = JSONObject()
        root.put("app", "HabitFlow")
        root.put("version", data.version)
        root.put("exportedAt", data.exportedAt)

        root.put("habits", JSONArray().apply {
            data.habits.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("iconKey", h.iconKey)
                    put("category", h.category)
                    put("description", h.description)
                    put("frequency", h.frequency)
                    put("selectedDays", h.selectedDays)
                    put("weeklyTargetCount", h.weeklyTargetCount)
                    put("targetValue", h.targetValue ?: JSONObject.NULL)
                    put("targetUnit", h.targetUnit)
                    put("startDate", h.startDate)
                    put("isArchived", h.isArchived)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("habitLogs", JSONArray().apply {
            data.habitLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("habitId", l.habitId)
                    put("date", l.date)
                    put("completed", l.completed)
                    put("actualValue", l.actualValue ?: JSONObject.NULL)
                    put("note", l.note)
                    put("updatedAt", l.updatedAt)
                })
            }
        })

        root.put("tesRecords", JSONArray().apply {
            data.tesRecords.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("subjectName", r.subjectName)
                    put("chapterTopic", r.chapterTopic)
                    put("date", r.date)
                    put("durationHours", r.durationHours)
                    put("durationMinutes", r.durationMinutes)
                    put("totalMinutes", r.totalMinutes)
                    put("notes", r.notes)
                    put("createdAt", r.createdAt)
                })
            }
        })

        root.put("slyBooks", JSONArray().apply {
            data.slyBooks.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("bookName", b.bookName)
                    put("totalPages", b.totalPages ?: JSONObject.NULL)
                    put("pagesRead", b.pagesRead)
                    put("status", b.status)
                    put("lastReadingDate", b.lastReadingDate ?: JSONObject.NULL)
                    put("completedDate", b.completedDate ?: JSONObject.NULL)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("slyLogs", JSONArray().apply {
            data.slyLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("bookId", l.bookId)
                    put("date", l.date)
                    put("pagesRead", l.pagesRead)
                    put("chapterTopic", l.chapterTopic)
                    put("notes", l.notes)
                    put("createdAt", l.createdAt)
                })
            }
        })

        root.put("etcBooks", JSONArray().apply {
            data.etcBooks.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("bookName", b.bookName)
                    put("totalPages", b.totalPages ?: JSONObject.NULL)
                    put("pagesRead", b.pagesRead)
                    put("status", b.status)
                    put("lastReadingDate", b.lastReadingDate ?: JSONObject.NULL)
                    put("completedDate", b.completedDate ?: JSONObject.NULL)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("etcLogs", JSONArray().apply {
            data.etcLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("bookId", l.bookId)
                    put("date", l.date)
                    put("pagesRead", l.pagesRead)
                    put("chapterTopic", l.chapterTopic)
                    put("notes", l.notes)
                    put("createdAt", l.createdAt)
                })
            }
        })

        root.put("quranRecords", JSONArray().apply {
            data.quranRecords.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("date", q.date)
                    put("surahName", q.surahName)
                    put("startingAyat", q.startingAyat ?: JSONObject.NULL)
                    put("endingAyat", q.endingAyat ?: JSONObject.NULL)
                    put("totalAyat", q.totalAyat)
                    put("notes", q.notes)
                    put("createdAt", q.createdAt)
                })
            }
        })

        root.put("hadithRecords", JSONArray().apply {
            data.hadithRecords.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("date", h.date)
                    put("bookName", h.bookName)
                    put("chapterTopic", h.chapterTopic)
                    put("hadithCount", h.hadithCount)
                    put("notes", h.notes)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("salahLogs", JSONArray().apply {
            data.salahLogs.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("date", s.date)
                    put("prayerName", s.prayerName)
                    put("status", s.status)
                    put("note", s.note)
                    put("updatedAt", s.updatedAt)
                })
            }
        })

        root.put("journalEntries", JSONArray().apply {
            data.journalEntries.forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("date", j.date)
                    put("achievements", j.achievements)
                    put("whatILearned", j.whatILearned)
                    put("whatToImprove", j.whatToImprove)
                    put("mood", j.mood)
                    put("personalNotes", j.personalNotes)
                    put("updatedAt", j.updatedAt)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            data.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("type", r.type)
                    put("subType", r.subType)
                    put("referenceId", r.referenceId ?: JSONObject.NULL)
                    put("title", r.title)
                    put("message", r.message)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("selectedDays", r.selectedDays)
                    put("enabled", r.enabled)
                    put("useExactAlarm", r.useExactAlarm)
                    put("updatedAt", r.updatedAt)
                })
            }
        })

        val s = data.userSettings
        root.put("userSettings", JSONObject().apply {
            put("profileName", s.profileName)
            put("themeMode", s.themeMode)
            put("hapticFeedbackEnabled", s.hapticFeedbackEnabled)
            put("masterNotificationsEnabled", s.masterNotificationsEnabled)
            put("dailyStudyGoalMinutes", s.dailyStudyGoalMinutes)
            put("weeklyStudyGoalMinutes", s.weeklyStudyGoalMinutes)
            put("firstDayOfWeek", s.firstDayOfWeek)
        })

        return root.toString(2)
    }

    fun fromJson(jsonString: String): HabitFlowBackupData {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "HabitFlow") {
            "Invalid backup file: missing HabitFlow header"
        }

        val habits = parseArray(root.optJSONArray("habits")) { o ->
            HabitEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                iconKey = o.optString("iconKey", "check_circle"),
                category = o.optString("category", "Personal Development"),
                description = o.optString("description", ""),
                frequency = o.optString("frequency", "DAILY"),
                selectedDays = o.optString("selectedDays", "1,2,3,4,5,6,7"),
                weeklyTargetCount = o.optInt("weeklyTargetCount", 7),
                targetValue = o.optNullableInt("targetValue"),
                targetUnit = o.optString("targetUnit", ""),
                startDate = o.optString("startDate", DateUtils.todayIso()),
                isArchived = o.optBoolean("isArchived", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val habitLogs = parseArray(root.optJSONArray("habitLogs")) { o ->
            HabitLogEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                date = o.getString("date"),
                completed = o.optBoolean("completed", true),
                actualValue = o.optNullableInt("actualValue"),
                note = o.optString("note", ""),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val tesRecords = parseArray(root.optJSONArray("tesRecords")) { o ->
            val h = o.optInt("durationHours", 0)
            val m = o.optInt("durationMinutes", 0)
            TESRecordEntity(
                id = o.getLong("id"),
                subjectName = o.getString("subjectName"),
                chapterTopic = o.optString("chapterTopic", ""),
                date = o.getString("date"),
                durationHours = h,
                durationMinutes = m,
                totalMinutes = o.optInt("totalMinutes", h * 60 + m),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val slyBooks = parseArray(root.optJSONArray("slyBooks")) { o ->
            SLYBookEntity(
                id = o.getLong("id"),
                bookName = o.getString("bookName"),
                totalPages = o.optNullableInt("totalPages"),
                pagesRead = o.optInt("pagesRead", 0),
                status = o.optString("status", "IN_PROGRESS"),
                lastReadingDate = o.optNullableString("lastReadingDate"),
                completedDate = o.optNullableString("completedDate"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val slyLogs = parseArray(root.optJSONArray("slyLogs")) { o ->
            SLYReadingLogEntity(
                id = o.getLong("id"),
                bookId = o.getLong("bookId"),
                date = o.getString("date"),
                pagesRead = o.getInt("pagesRead"),
                chapterTopic = o.optString("chapterTopic", ""),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val etcBooks = parseArray(root.optJSONArray("etcBooks")) { o ->
            ETCBookEntity(
                id = o.getLong("id"),
                bookName = o.getString("bookName"),
                totalPages = o.optNullableInt("totalPages"),
                pagesRead = o.optInt("pagesRead", 0),
                status = o.optString("status", "IN_PROGRESS"),
                lastReadingDate = o.optNullableString("lastReadingDate"),
                completedDate = o.optNullableString("completedDate"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val etcLogs = parseArray(root.optJSONArray("etcLogs")) { o ->
            ETCReadingLogEntity(
                id = o.getLong("id"),
                bookId = o.getLong("bookId"),
                date = o.getString("date"),
                pagesRead = o.getInt("pagesRead"),
                chapterTopic = o.optString("chapterTopic", ""),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val quranRecords = parseArray(root.optJSONArray("quranRecords")) { o ->
            QuranRecordEntity(
                id = o.getLong("id"),
                date = o.getString("date"),
                surahName = o.getString("surahName"),
                startingAyat = o.optNullableInt("startingAyat"),
                endingAyat = o.optNullableInt("endingAyat"),
                totalAyat = o.getInt("totalAyat"),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val hadithRecords = parseArray(root.optJSONArray("hadithRecords")) { o ->
            HadithRecordEntity(
                id = o.getLong("id"),
                date = o.getString("date"),
                bookName = o.getString("bookName"),
                chapterTopic = o.optString("chapterTopic", ""),
                hadithCount = o.getInt("hadithCount"),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val salahLogs = parseArray(root.optJSONArray("salahLogs")) { o ->
            SalahLogEntity(
                id = o.getLong("id"),
                date = o.getString("date"),
                prayerName = o.getString("prayerName"),
                status = o.getString("status"),
                note = o.optString("note", ""),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val journalEntries = parseArray(root.optJSONArray("journalEntries")) { o ->
            JournalEntity(
                id = o.getLong("id"),
                date = o.getString("date"),
                achievements = o.optString("achievements", ""),
                whatILearned = o.optString("whatILearned", ""),
                whatToImprove = o.optString("whatToImprove", ""),
                mood = o.optString("mood", "CALM"),
                personalNotes = o.optString("personalNotes", ""),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val reminders = parseArray(root.optJSONArray("reminders")) { o ->
            ReminderEntity(
                id = o.getLong("id"),
                type = o.getString("type"),
                subType = o.optString("subType", ""),
                referenceId = o.optNullableLong("referenceId"),
                title = o.getString("title"),
                message = o.getString("message"),
                hour = o.getInt("hour"),
                minute = o.getInt("minute"),
                selectedDays = o.optString("selectedDays", "1,2,3,4,5,6,7"),
                enabled = o.optBoolean("enabled", true),
                useExactAlarm = o.optBoolean("useExactAlarm", false),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val settingsObj = root.optJSONObject("userSettings")
        val settings = if (settingsObj != null) {
            UserSettingsEntity(
                id = 1,
                profileName = settingsObj.optString("profileName", "Learner"),
                themeMode = settingsObj.optString("themeMode", "DARK"),
                hapticFeedbackEnabled = settingsObj.optBoolean("hapticFeedbackEnabled", true),
                masterNotificationsEnabled = settingsObj.optBoolean("masterNotificationsEnabled", false),
                dailyStudyGoalMinutes = settingsObj.optInt("dailyStudyGoalMinutes", 120),
                weeklyStudyGoalMinutes = settingsObj.optInt("weeklyStudyGoalMinutes", 840),
                firstDayOfWeek = settingsObj.optInt("firstDayOfWeek", 1)
            )
        } else {
            UserSettingsEntity()
        }

        return HabitFlowBackupData(
            version = root.optInt("version", 1),
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            habits = habits,
            habitLogs = habitLogs,
            tesRecords = tesRecords,
            slyBooks = slyBooks,
            slyLogs = slyLogs,
            etcBooks = etcBooks,
            etcLogs = etcLogs,
            quranRecords = quranRecords,
            hadithRecords = hadithRecords,
            salahLogs = salahLogs,
            journalEntries = journalEntries,
            reminders = reminders,
            userSettings = settings
        )
    }

    /**
     * Generates a clean CSV of study history keeping measurement units strictly distinct.
     */
    fun exportStudyHistoryCsv(
        tesRecords: List<TESRecordEntity>,
        slyBooks: List<SLYBookEntity>,
        slyLogs: List<SLYReadingLogEntity>,
        etcBooks: List<ETCBookEntity>,
        etcLogs: List<ETCReadingLogEntity>,
        quranRecords: List<QuranRecordEntity>,
        hadithRecords: List<HadithRecordEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Category,Date,Title_Subject,Topic_Details,Value,Unit,Notes")

        val slyBookMap = slyBooks.associateBy { it.id }
        val etcBookMap = etcBooks.associateBy { it.id }

        tesRecords.forEach { r ->
            sb.appendLine(
                listOf(
                    "TES",
                    r.date,
                    r.subjectName,
                    r.chapterTopic,
                    r.totalMinutes.toString(),
                    "minutes",
                    r.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        slyLogs.forEach { l ->
            val bookName = slyBookMap[l.bookId]?.bookName ?: "Book #${l.bookId}"
            sb.appendLine(
                listOf(
                    "OBS-SLY",
                    l.date,
                    bookName,
                    l.chapterTopic,
                    l.pagesRead.toString(),
                    "pages",
                    l.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        etcLogs.forEach { l ->
            val bookName = etcBookMap[l.bookId]?.bookName ?: "Book #${l.bookId}"
            sb.appendLine(
                listOf(
                    "OBS-ETC",
                    l.date,
                    bookName,
                    l.chapterTopic,
                    l.pagesRead.toString(),
                    "pages",
                    l.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        quranRecords.forEach { q ->
            val range = if (q.startingAyat != null && q.endingAyat != null) {
                "Ayat ${q.startingAyat}-${q.endingAyat}"
            } else ""
            sb.appendLine(
                listOf(
                    "SEI-Quran",
                    q.date,
                    q.surahName,
                    range,
                    q.totalAyat.toString(),
                    "ayat",
                    q.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        hadithRecords.forEach { h ->
            sb.appendLine(
                listOf(
                    "SEI-Hadis",
                    h.date,
                    h.bookName,
                    h.chapterTopic,
                    h.hadithCount.toString(),
                    "hadith",
                    h.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun <T> parseArray(array: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (array == null) return emptyList()
        val list = ArrayList<T>(array.length())
        for (i in 0 until array.length()) {
            list.add(mapper(array.getJSONObject(i)))
        }
        return list
    }

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (isNull(key) || !has(key)) null else optInt(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (isNull(key) || !has(key)) null else optLong(key)

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key) || !has(key)) null else optString(key)
}
