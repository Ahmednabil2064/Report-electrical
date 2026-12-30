package com.example.report.data.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.report.data.model.ScheduledTask
import java.util.Calendar
import java.util.Locale

object MaintenanceAlarmScheduler {
    const val CHANNEL_ID = "pm_schedule_reminders_v2"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_TYPE = "extra_type"
    const val EXTRA_TAG = "extra_tag"
    const val EXTRA_DATE = "extra_date"
    const val EXTRA_NOTES = "extra_notes"

    const val REMINDER_HOUR = 7
    const val REMINDER_MINUTE = 45

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Maintenance Reminders (7:45 AM)",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "High-priority alerts at 7:45 AM on scheduled PM and pending work dates."
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 220, 120, 260, 120, 320)
                    enableLights(true)
                    lightColor = Color.rgb(220, 38, 38)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /** Generates weekly date keys starting at [startDateKey] (same weekday every week). */
    fun generateWeeklyDates(
        startDateKey: String,
        repeatEnabled: Boolean,
        repeatUntilYearEnd: Boolean,
        repeatCount: Int,
    ): List<String> {
        val parts = startDateKey.trim().split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return listOf(startDateKey)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1

        if (!repeatEnabled) return listOf(startDateKey)

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m.coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dates = mutableListOf<String>()
        val targetYear = cal.get(Calendar.YEAR)
        val maxLimit = if (repeatUntilYearEnd) 54 else repeatCount.coerceIn(1, 53)

        while (dates.size < maxLimit) {
            if (repeatUntilYearEnd && cal.get(Calendar.YEAR) > targetYear) break
            val key = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
            dates.add(key)
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }
        return dates
    }

    fun triggerMillisForDate(dateKey: String): Long? {
        val parts = dateKey.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
            set(Calendar.MINUTE, REMINDER_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun scheduleTaskReminder(context: Context, task: ScheduledTask) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        if (task.isCompleted || !task.reminderEnabled) {
            cancelTaskReminder(context, task.id)
            return
        }

        val triggerAt = triggerMillisForDate(task.scheduledDate) ?: return
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, MaintenanceAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_TYPE, task.taskType.labelEn)
            putExtra(EXTRA_TAG, task.equipmentTag)
            putExtra(EXTRA_DATE, task.scheduledDate)
            putExtra(EXTRA_NOTES, task.notes)
        }

        val reqCode = (task.id % Int.MAX_VALUE).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MaintenanceAlarmReceiver::class.java)
        val reqCode = (taskId % Int.MAX_VALUE).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pi)
    }

    fun rescheduleAll(context: Context, tasks: List<ScheduledTask>) {
        ensureChannel(context)
        tasks.forEach { scheduleTaskReminder(context, it) }
    }
}
