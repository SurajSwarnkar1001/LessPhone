package com.lessphone.launcher

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class LessPhoneApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val focusChannel = NotificationChannel(
            CHANNEL_FOCUS,
            "Focus Mode",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Displays your active focus session countdown"
            setShowBadge(false)
        }

        val limitsChannel = NotificationChannel(
            CHANNEL_LIMITS,
            "App Limits & Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies you when approaching or reaching a daily app limit"
        }

        manager.createNotificationChannel(focusChannel)
        manager.createNotificationChannel(limitsChannel)
    }

    companion object {
        const val CHANNEL_FOCUS = "lessphone_focus"
        const val CHANNEL_LIMITS = "lessphone_limits"
    }
}

