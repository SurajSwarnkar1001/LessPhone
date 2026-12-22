package com.lessphone.launcher.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LessPhoneNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActivePackages()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActivePackages()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActivePackages()
    }

    private fun refreshActivePackages() {
        val pkgs = runCatching {
            activeNotifications
                ?.filter { !it.isOngoing && it.packageName != packageName }
                ?.map { it.packageName }
                ?.toSet()
                ?: emptySet()
        }.getOrDefault(emptySet())
        _activePackages.value = pkgs
    }

    companion object {
        private val _activePackages = MutableStateFlow<Set<String>>(emptySet())
        val activePackages: StateFlow<Set<String>> = _activePackages.asStateFlow()

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val component = ComponentName(context, LessPhoneNotificationListener::class.java).flattenToString()
            return flat.contains(component)
        }
    }
}

