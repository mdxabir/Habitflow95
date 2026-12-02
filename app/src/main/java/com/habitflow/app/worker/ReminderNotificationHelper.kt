package com.habitflow.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.ReminderType

object ReminderNotificationHelper {
    const val CHANNEL_HABIT = "habitflow_channel_habit"
    const val CHANNEL_STUDY = "habitflow_channel_study"
    const val CHANNEL_SALAH = "habitflow_channel_salah"
    const val CHANNEL_CUSTOM = "habitflow_channel_custom"

    const val EXTRA_TARGET_ROUTE = "habitflow_target_route"
    const val EXTRA_REMINDER_ID = "habitflow_reminder_id"

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_HABIT,
                context.getString(R.string.channel_habit_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_habit_desc)
            },
            NotificationChannel(
                CHANNEL_STUDY,
                context.getString(R.string.channel_study_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_study_desc)
            },
            NotificationChannel(
                CHANNEL_SALAH,
                context.getString(R.string.channel_salah_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_salah_desc)
            },
            NotificationChannel(
                CHANNEL_CUSTOM,
                context.getString(R.string.channel_custom_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_custom_desc)
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun channelIdForType(type: String): String = when (type) {
        ReminderType.HABIT -> CHANNEL_HABIT
        ReminderType.STUDY -> CHANNEL_STUDY
        ReminderType.SALAH -> CHANNEL_SALAH
        else -> CHANNEL_CUSTOM
    }

    fun targetRouteForReminder(reminder: ReminderEntity): String = when (reminder.type) {
        ReminderType.HABIT -> "habits"
        ReminderType.STUDY -> "study"
        ReminderType.SALAH -> "salah"
        else -> "home"
    }

    fun showReminderNotification(context: Context, reminder: ReminderEntity): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannels(context)

        val channelId = channelIdForType(reminder.type)
        val targetRoute = targetRouteForReminder(reminder)
        val notificationId = (reminder.id.toInt() and 0x7FFFFFFF).coerceAtLeast(1000)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            putExtra(EXTRA_REMINDER_ID, reminder.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_habitflow)
            .setContentTitle(reminder.title)
            .setContentText(reminder.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.message))
            .setPriority(
                if (reminder.type == ReminderType.CUSTOM) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun cancelNotification(context: Context, reminderId: Long) {
        val notificationId = (reminderId.toInt() and 0x7FFFFFFF).coerceAtLeast(1000)
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun cancelAllDisplayedNotifications(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
