package com.example.report.data.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.example.report.MainActivity
import com.example.report.R
import com.example.report.data.db.AppDatabase
import com.example.report.data.repository.MaintenanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MaintenanceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MaintenanceAlarmScheduler.ensureChannel(context)

        val taskId = intent.getLongExtra(MaintenanceAlarmScheduler.EXTRA_TASK_ID, 0L)
        val title = intent.getStringExtra(MaintenanceAlarmScheduler.EXTRA_TITLE).orEmpty().ifBlank { "Scheduled Maintenance" }
        val type = intent.getStringExtra(MaintenanceAlarmScheduler.EXTRA_TYPE).orEmpty().ifBlank { "Preventive Maintenance" }
        val tag = intent.getStringExtra(MaintenanceAlarmScheduler.EXTRA_TAG).orEmpty()
        val date = intent.getStringExtra(MaintenanceAlarmScheduler.EXTRA_DATE).orEmpty()
        val notes = intent.getStringExtra(MaintenanceAlarmScheduler.EXTRA_NOTES).orEmpty()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            (taskId % Int.MAX_VALUE).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val isLubrication = intent.getBooleanExtra(MaintenanceAlarmScheduler.EXTRA_IS_LUBRICATION, false)
        val isPending = type.contains("Pending", ignoreCase = true)
        val accentColor = when {
            isLubrication -> Color.rgb(13, 148, 136)
            isPending -> Color.rgb(217, 119, 6)
            else -> Color.rgb(220, 38, 38)
        }

        val shortText = buildString {
            if (tag.isNotBlank()) append("[$tag] ")
            append(title)
        }
        val bigText = buildString {
            append(type)
            if (date.isNotBlank()) append(" • ").append(date)
            if (tag.isNotBlank()) append("\nEquipment: ").append(tag)
            append("\nTask: ").append(title)
            if (notes.isNotBlank()) append("\nNotes: ").append(notes)
        }

        val notifTitle = if (isLubrication) "تنبيه موعد تشحيم • Lubrication Due" else "Maintenance Alert Today"
        val notif = NotificationCompat.Builder(context, MaintenanceAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_maintenance)
            .setColor(accentColor)
            .setSubText("07:45 AM • $type")
            .setContentTitle(notifTitle)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 220, 120, 260, 120, 320))
            .setLights(accentColor, 600, 900)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify((taskId % Int.MAX_VALUE).toInt().coerceAtLeast(1001), notif)
    }
}

class MaintenanceBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = MaintenanceRepository(context.applicationContext, AppDatabase.getInstance(context.applicationContext))
                val tasks = repo.getPendingTasksWithReminders()
                MaintenanceAlarmScheduler.rescheduleAll(context.applicationContext, tasks)
                val lubes = repo.getLubricationRecords()
                MaintenanceAlarmScheduler.rescheduleAllLubrication(context.applicationContext, lubes)
            } finally {
                pending.finish()
            }
        }
    }
}
