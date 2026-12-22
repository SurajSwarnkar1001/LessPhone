package com.lessphone.launcher.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lessphone.launcher.LessPhoneApp
import com.lessphone.launcher.MainActivity
import com.lessphone.launcher.data.model.FocusSessionRecord
import com.lessphone.launcher.data.model.FocusState
import com.lessphone.launcher.data.preferences.LessPhonePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FocusModeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private lateinit var preferences: LessPhonePreferences

    override fun onCreate() {
        super.onCreate()
        preferences = LessPhonePreferences(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25).coerceIn(1, 240)
                val label = intent.getStringExtra(EXTRA_LABEL)?.ifBlank { "Deep Focus" } ?: "Deep Focus"
                startFocusSession(minutes, label)
            }
            ACTION_STOP -> {
                stopFocusSession(completed = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun startFocusSession(minutes: Int, label: String) {
        timerJob?.cancel()
        val totalSeconds = minutes * 60
        val startTime = System.currentTimeMillis()
        _focusState.value = FocusState(
            isActive = true,
            totalDurationSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            sessionLabel = label,
            startTimeMillis = startTime
        )

        val notification = buildNotification(label, totalSeconds)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _focusState.value = _focusState.value.copy(remainingSeconds = remaining)
                if (remaining % 5 == 0 || remaining <= 10) {
                    updateNotification(label, remaining)
                }
            }
            stopFocusSession(completed = true)
        }
    }

    private fun stopFocusSession(completed: Boolean) {
        timerJob?.cancel()
        val current = _focusState.value
        if (current.isActive) {
            val elapsedMinutes = ((current.totalDurationSeconds - current.remainingSeconds) / 60).coerceAtLeast(
                if (completed) current.totalDurationSeconds / 60 else 0
            )
            if (completed || elapsedMinutes >= 1) {
                val record = FocusSessionRecord(
                    id = System.currentTimeMillis(),
                    startTimeMillis = current.startTimeMillis,
                    durationMinutes = if (completed) current.totalDurationSeconds / 60 else elapsedMinutes,
                    completed = completed,
                    label = current.sessionLabel
                )
                scope.launch(Dispatchers.IO) {
                    preferences.appendFocusSession(record)
                }
            }
            if (completed) {
                notifyCompleted(current.sessionLabel, current.totalDurationSeconds / 60)
            }
        }
        _focusState.value = FocusState(isActive = false, remainingSeconds = 0)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(label: String, remainingSeconds: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, FocusModeService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, LessPhoneApp.CHANNEL_FOCUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$label · ${formatTimer(remainingSeconds)}")
            .setContentText("Distracting apps are paused in LessPhone")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(0, "End Session", stopPending)
            .build()
    }

    private fun updateNotification(label: String, remainingSeconds: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(label, remainingSeconds))
    }

    private fun notifyCompleted(label: String, minutes: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(this, LessPhoneApp.CHANNEL_LIMITS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Focus session complete")
            .setContentText("$label ($minutes min) finished. Nice work.")
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_DONE_ID, notification)
    }

    override fun onDestroy() {
        timerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 4101
        private const val NOTIFICATION_DONE_ID = 4102
        const val ACTION_START = "com.lessphone.launcher.FOCUS_START"
        const val ACTION_STOP = "com.lessphone.launcher.FOCUS_STOP"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
        const val EXTRA_LABEL = "session_label"

        private val _focusState = MutableStateFlow(FocusState())
        val focusState: StateFlow<FocusState> = _focusState.asStateFlow()

        fun start(context: Context, durationMinutes: Int, label: String = "Deep Focus") {
            val intent = Intent(context, FocusModeService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
                putExtra(EXTRA_LABEL, label)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusModeService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun formatTimer(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }
    }
}

