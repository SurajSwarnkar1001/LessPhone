package com.lessphone.launcher.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.lessphone.launcher.LessPhoneApp
import com.lessphone.launcher.MainActivity
import com.lessphone.launcher.data.preferences.LessPhonePreferences
import com.lessphone.launcher.data.repository.AppRepository
import com.lessphone.launcher.data.repository.UsageStatsRepository
import com.lessphone.launcher.ui.components.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UsageAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        // Skip checks while screen is off to save battery
        val pm = context.getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isInteractive) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                checkAndNotify(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE = 5201
        private const val NOTIF_GOAL_ID = 5202
        private const val NOTIF_BREAK_ID = 5203
        const val NOTIF_FOCUS_QUIET_ID = 5204

        fun syncSchedule(context: Context, enabled: Boolean) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, UsageAlertReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            if (enabled) {
                val triggerAt = System.currentTimeMillis() + AlarmManager.INTERVAL_FIFTEEN_MINUTES
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC,
                    triggerAt,
                    AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                    pending
                )
            } else {
                alarmManager.cancel(pending)
            }
        }

        suspend fun checkAndNotify(context: Context) {
            val preferences = LessPhonePreferences(context)
            val settings = preferences.settingsFlow.first()
            if (!settings.dailyGoalAlertsEnabled && !settings.breakReminderEnabled) return

            val appRepo = AppRepository(context)
            val usageRepo = UsageStatsRepository(context, appRepo)
            if (!usageRepo.hasUsageStatsPermission()) return

            val report = usageRepo.getWellbeingReport()
            val usedMillis = report.todayTotalMillis
            if (usedMillis <= 0L) return

            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            // 1. Daily Screen Time Goal Alerts (80% & 100%)
            if (settings.dailyGoalAlertsEnabled) {
                val goalMillis = settings.dailyScreenTimeGoalMinutes * 60_000L
                val warnMillis = (goalMillis * 80L) / 100L
                if (usedMillis >= goalMillis) {
                    if (preferences.markLimitNotifiedToday(dayKey, "daily_goal:100")) {
                        postNotification(
                            context,
                            NOTIF_GOAL_ID,
                            "Daily goal reached",
                            "You've used your phone for ${formatDuration(usedMillis)} today. Time to step away."
                        )
                    }
                } else if (usedMillis >= warnMillis) {
                    if (preferences.markLimitNotifiedToday(dayKey, "daily_goal:80")) {
                        postNotification(
                            context,
                            NOTIF_GOAL_ID,
                            "80% of daily goal used",
                            "${formatDuration(usedMillis)} of ${formatDuration(goalMillis)} used today. Slow down a bit?"
                        )
                    }
                }
            }

            // 2. Periodic Overuse / Break Reminder milestone
            if (settings.breakReminderEnabled) {
                val stepMinutes = settings.breakReminderMinutes.coerceIn(15, 180)
                val usedMinutes = (usedMillis / 60_000L).toInt()
                val milestone = (usedMinutes / stepMinutes) * stepMinutes
                if (milestone >= stepMinutes) {
                    if (preferences.markLimitNotifiedToday(dayKey, "break:$milestone")) {
                        postNotification(
                            context,
                            NOTIF_BREAK_ID,
                            "Time for a quick break",
                            "You've hit ${formatDuration(milestone * 60_000L)} of screen time today. Look away for 20s & drink water."
                        )
                    }
                }
            }
        }

        fun postNotification(context: Context, id: Int, title: String, message: String) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context, id, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, LessPhoneApp.CHANNEL_LIMITS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .build()
            manager.notify(id, notification)
        }
    }
}
