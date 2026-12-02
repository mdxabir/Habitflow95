package com.habitflow.app.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.util.DateUtils
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    companion object {
        const val WORK_TAG_ALL_REMINDERS = "habitflow_all_reminders"
        const val KEY_REMINDER_ID = "reminder_id"
        private const val ALARM_REQUEST_BASE = 20_000

        fun uniqueWorkName(reminderId: Long): String = "habitflow_reminder_$reminderId"

        fun alarmRequestCode(reminderId: Long): Int =
            ALARM_REQUEST_BASE + (reminderId.toInt() and 0xFFFF)

        /**
         * Calculates the next trigger epoch millis in the specified ZoneId for the given
         * hour, minute, and selected ISO weekdays (1=Mon..7=Sun).
         */
        fun computeNextTriggerMillis(
            hour: Int,
            minute: Int,
            selectedDaysCsv: String,
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val allowedDays = DateUtils.parseSelectedDays(selectedDaysCsv)
            val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)

            for (offsetDays in 0..7) {
                val candidateDate = now.toLocalDate().plusDays(offsetDays.toLong())
                if (candidateDate.dayOfWeek.value in allowedDays) {
                    val candidate = candidateDate.atTime(safeHour, safeMinute)
                        .atZone(zoneId)
                    // Require at least 5 seconds in the future to avoid immediate duplicate firing
                    if (candidate.toInstant().toEpochMilli() > nowMillis + 5_000L) {
                        return candidate.toInstant().toEpochMilli()
                    }
                }
            }
            // Fallback: tomorrow same time
            return now.plusDays(1)
                .withHour(safeHour)
                .withMinute(safeMinute)
                .withSecond(0)
                .withNano(0)
                .toInstant()
                .toEpochMilli()
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleReminder(reminder: ReminderEntity, masterEnabled: Boolean) {
        // Always clear previous schedule for this reminder ID to prevent duplicates
        cancelReminder(reminder.id)

        if (!masterEnabled || !reminder.enabled) return

        val now = System.currentTimeMillis()
        val triggerAtMillis = computeNextTriggerMillis(
            hour = reminder.hour,
            minute = reminder.minute,
            selectedDaysCsv = reminder.selectedDays,
            nowMillis = now
        )
        val delayMillis = (triggerAtMillis - now).coerceAtLeast(5_000L)

        if (reminder.useExactAlarm && canScheduleExactAlarms()) {
            scheduleExactAlarm(reminder.id, triggerAtMillis)
        } else {
            scheduleWithWorkManager(reminder.id, delayMillis)
        }
    }

    private fun scheduleWithWorkManager(reminderId: Long, delayMillis: Long) {
        val inputData = Data.Builder()
            .putLong(KEY_REMINDER_ID, reminderId)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(WORK_TAG_ALL_REMINDERS)
            .addTag(uniqueWorkName(reminderId))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun scheduleExactAlarm(reminderId: Long, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(reminderId)
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Gracefully fall back to WorkManager if exact alarm permission was revoked
            val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(5_000L)
            scheduleWithWorkManager(reminderId, delay)
        }
    }

    fun cancelReminder(reminderId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(reminderId))
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE_REMINDER
            putExtra(KEY_REMINDER_ID, reminderId)
        }
        val existing = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
        ReminderNotificationHelper.cancelNotification(context, reminderId)
    }

    fun cancelAllReminders(allReminders: List<ReminderEntity>) {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG_ALL_REMINDERS)
        allReminders.forEach { cancelReminder(it.id) }
        ReminderNotificationHelper.cancelAllDisplayedNotifications(context)
    }

    fun rescheduleAll(reminders: List<ReminderEntity>, masterEnabled: Boolean) {
        if (!masterEnabled) {
            cancelAllReminders(reminders)
            return
        }
        reminders.forEach { reminder ->
            if (reminder.enabled) {
                scheduleReminder(reminder, masterEnabled = true)
            } else {
                cancelReminder(reminder.id)
            }
        }
    }

    private fun buildAlarmPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE_REMINDER
            putExtra(KEY_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmRequestCode(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
