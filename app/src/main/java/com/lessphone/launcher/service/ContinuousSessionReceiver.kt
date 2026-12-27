package com.lessphone.launcher.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import com.lessphone.launcher.data.preferences.LessPhonePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tracks continuous (non-stop) screen-on sessions using SCREEN_ON / SCREEN_OFF events
 * and a single one-shot AlarmManager alert. Zero polling loop, near-zero battery usage.
 */
class ContinuousSessionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pm = context.getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isInteractive) {
            cancel(context)
            return
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appCtx = context.applicationContext
                val prefs = LessPhonePreferences(appCtx)
                val settings = prefs.settingsFlow.first()
                if (!settings.continuousAlertEnabled) return@launch

                val mins = settings.continuousAlertMinutes.coerceIn(5, 120)
                val elapsedMins = intent?.getIntExtra(EXTRA_ELAPSED_MINUTES, mins) ?: mins

                UsageAlertReceiver.postNotification(
                    appCtx,
                    NOTIF_ID,
                    "Nonstop usage · ${elapsedMins}m",
                    "You've used your phone nonstop for $elapsedMins min. Rest your eyes for a moment."
                )

                // Schedule the next reminder if user continues without turning screen off
                schedule(appCtx, mins, elapsedMins + mins)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE = 5301
        private const val NOTIF_ID = 5302
        private const val EXTRA_ELAPSED_MINUTES = "extra_elapsed_minutes"
        private const val SHORT_OFF_GRACE_MS = 30_000L

        @Volatile
        private var lastScreenOffMillis: Long = 0L

        @Volatile
        private var sessionStartMillis: Long = System.currentTimeMillis()

        @Volatile
        private var configuredEnabled: Boolean = false

        @Volatile
        private var configuredMinutes: Int = 20

        @Volatile
        private var registered: Boolean = false

        private val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        lastScreenOffMillis = System.currentTimeMillis()
                        cancel(context)
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        if (!configuredEnabled) return
                        val now = System.currentTimeMillis()
                        if (lastScreenOffMillis > 0L && now - lastScreenOffMillis > SHORT_OFF_GRACE_MS) {
                            sessionStartMillis = now
                            schedule(context, configuredMinutes, configuredMinutes)
                        } else {
                            val elapsedMs = (now - sessionStartMillis).coerceAtLeast(0L)
                            val intervalMs = configuredMinutes * 60_000L
                            val nextStep = ((elapsedMs / intervalMs) + 1).toInt()
                            val delayMs = (nextStep * intervalMs - elapsedMs).coerceAtLeast(15_000L)
                            scheduleDelayMs(context, delayMs, nextStep * configuredMinutes)
                        }
                    }
                }
            }
        }

        fun ensureRegistered(context: Context) {
            if (registered) return
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            runCatching {
                context.applicationContext.registerReceiver(screenReceiver, filter)
                registered = true
            }
        }

        fun sync(context: Context, enabled: Boolean, minutes: Int) {
            ensureRegistered(context)
            configuredEnabled = enabled
            configuredMinutes = minutes.coerceIn(5, 120)
            if (!enabled) {
                cancel(context)
                return
            }
            val pm = context.getSystemService(PowerManager::class.java)
            if (pm?.isInteractive == true) {
                sessionStartMillis = System.currentTimeMillis()
                schedule(context, configuredMinutes, configuredMinutes)
            }
        }

        fun schedule(context: Context, delayMinutes: Int, elapsedMinutes: Int) {
            scheduleDelayMs(context, delayMinutes * 60_000L, elapsedMinutes)
        }

        private fun scheduleDelayMs(context: Context, delayMs: Long, elapsedMinutes: Int) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, ContinuousSessionReceiver::class.java).apply {
                putExtra(EXTRA_ELAPSED_MINUTES, elapsedMinutes)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarmManager.set(
                AlarmManager.RTC,
                System.currentTimeMillis() + delayMs,
                pending
            )
        }

        fun cancel(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, ContinuousSessionReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarmManager.cancel(pending)
        }
    }
}
