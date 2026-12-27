package com.lessphone.launcher.viewmodel

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lessphone.launcher.LessPhoneApp
import com.lessphone.launcher.data.model.AppInfo
import com.lessphone.launcher.data.model.AppLimitConfig
import com.lessphone.launcher.data.model.FocusSessionRecord
import com.lessphone.launcher.data.model.FocusState
import com.lessphone.launcher.data.model.LessPhoneScreen
import com.lessphone.launcher.data.model.UserSettings
import com.lessphone.launcher.data.model.WellbeingReport
import com.lessphone.launcher.data.preferences.LessPhonePreferences
import com.lessphone.launcher.data.repository.AppRepository
import com.lessphone.launcher.data.repository.UsageStatsRepository
import com.lessphone.launcher.service.ContinuousSessionReceiver
import com.lessphone.launcher.service.FocusModeService
import com.lessphone.launcher.service.LessPhoneLockService
import com.lessphone.launcher.service.LessPhoneNotificationListener
import com.lessphone.launcher.service.UsageAlertReceiver
import com.lessphone.launcher.ui.LimitWarningActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LessPhonePreferences(application)
    val appRepository = AppRepository(application)
    private val usageStatsRepository = UsageStatsRepository(application, appRepository)

    private val _currentScreen = MutableStateFlow(LessPhoneScreen.HOME)
    val currentScreen: StateFlow<LessPhoneScreen> = _currentScreen.asStateFlow()

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    private val _wellbeingReport = MutableStateFlow(WellbeingReport())
    val wellbeingReport: StateFlow<WellbeingReport> = _wellbeingReport.asStateFlow()

    private val _notificationAccessEnabled = MutableStateFlow(false)
    val notificationAccessEnabled: StateFlow<Boolean> = _notificationAccessEnabled.asStateFlow()

    private val _lockServiceEnabled = MutableStateFlow(false)
    val lockServiceEnabled: StateFlow<Boolean> = _lockServiceEnabled.asStateFlow()

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val favouritesOrder: StateFlow<List<String>> = preferences.favouritesOrderFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenApps: StateFlow<Set<String>> = preferences.hiddenAppsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val distractingApps: StateFlow<Set<String>> = preferences.distractingAppsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val mindfulPauseApps: StateFlow<Set<String>> = preferences.mindfulPauseAppsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val customLabels: StateFlow<Map<String, String>> = preferences.customLabelsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val recentSearches: StateFlow<List<String>> = preferences.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appLimits: StateFlow<Map<String, AppLimitConfig>> = preferences.appLimitsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val focusHistory: StateFlow<List<FocusSessionRecord>> = preferences.focusHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val focusState: StateFlow<FocusState> = FocusModeService.focusState

    val activeNotificationPackages: StateFlow<Set<String>> = LessPhoneNotificationListener.activePackages

    val displayApps: StateFlow<List<AppInfo>> = combine(_allApps, customLabels) { apps, labels ->
        if (labels.isEmpty()) apps
        else apps.map { app ->
            val custom = labels[app.packageName]
            if (custom.isNullOrBlank()) app else app.copy(label = custom)
        }.sortedBy { it.label.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favouriteApps: StateFlow<List<AppInfo>> = combine(
        displayApps, favouritesOrder, hiddenApps
    ) { apps, favOrder, hidden ->
        val appMap = apps.associateBy { it.packageName }
        if (favOrder.isNotEmpty()) {
            favOrder.filter { it !in hidden }.mapNotNull { appMap[it] }
        } else {
            apps.filter { it.packageName !in hidden }.take(6)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var lastAppsRefreshMillis: Long = 0L
    private var lastWellbeingRefreshMillis: Long = 0L
    private var hasSeededFavourites: Boolean = false

    init {
        Log.d(TAG, "MainViewModel init")
        refreshApps(force = true)
        refreshPermissions()
        viewModelScope.launch {
            val s = preferences.settingsFlow.first()
            UsageAlertReceiver.syncSchedule(
                getApplication(),
                s.dailyGoalAlertsEnabled || s.breakReminderEnabled
            )
            ContinuousSessionReceiver.sync(
                getApplication(),
                s.continuousAlertEnabled,
                s.continuousAlertMinutes
            )
        }
    }

    fun onLauncherResumed() {
        val now = System.currentTimeMillis()
        refreshPermissions()
        if (now - lastAppsRefreshMillis >= APPS_REFRESH_INTERVAL_MS) {
            refreshApps(force = false)
        }
        val shouldRefreshUsage = settings.value.showGoalOnHome ||
            _currentScreen.value == LessPhoneScreen.WELLBEING ||
            _currentScreen.value == LessPhoneScreen.LIMITS
        if (shouldRefreshUsage && now - lastWellbeingRefreshMillis >= WELLBEING_REFRESH_INTERVAL_MS) {
            refreshWellbeing()
        }
    }

    fun navigateTo(screen: LessPhoneScreen) {
        _currentScreen.value = screen
        if (screen == LessPhoneScreen.WELLBEING || screen == LessPhoneScreen.LIMITS) {
            refreshWellbeing()
        }
    }

    fun refreshApps(force: Boolean = true) {
        val now = System.currentTimeMillis()
        if (!force && now - lastAppsRefreshMillis < APPS_REFRESH_INTERVAL_MS) return
        lastAppsRefreshMillis = now

        viewModelScope.launch {
            val start = System.currentTimeMillis()
            val loaded = appRepository.getLaunchableApps()
            if (loaded != _allApps.value) {
                _allApps.value = loaded
                Log.d(TAG, "Apps updated (${loaded.size}) in ${System.currentTimeMillis() - start}ms")
            } else {
                Log.d(TAG, "Apps unchanged (${loaded.size}) in ${System.currentTimeMillis() - start}ms")
            }

            // Seed default favourites once so the minimalist home screen is immediately useful
            if (!hasSeededFavourites) {
                val currentFavs = preferences.favouritesOrderFlow.first()
                if (currentFavs.isEmpty() && loaded.isNotEmpty()) {
                    val preferredKeywords = listOf("phone", "dialer", "message", "sms", "whatsapp", "camera", "browser", "chrome", "clock", "settings")
                    val picked = mutableListOf<String>()
                    for (kw in preferredKeywords) {
                        val match = loaded.firstOrNull {
                            it.packageName !in picked && (it.label.lowercase().contains(kw) || it.packageName.lowercase().contains(kw))
                        }
                        if (match != null) picked.add(match.packageName)
                        if (picked.size >= 6) break
                    }
                    if (picked.isEmpty()) {
                        picked.addAll(loaded.take(6).map { it.packageName })
                    }
                    preferences.saveFavouritesOrder(picked)
                }
                hasSeededFavourites = true
            }
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val notifEnabled = LessPhoneNotificationListener.isEnabled(getApplication())
            if (_notificationAccessEnabled.value != notifEnabled) {
                _notificationAccessEnabled.value = notifEnabled
            }
            val lockEnabled = LessPhoneLockService.isEnabled(getApplication())
            if (_lockServiceEnabled.value != lockEnabled) {
                _lockServiceEnabled.value = lockEnabled
            }
        }
    }

    fun refreshPermissionsAndWellbeing() {
        refreshPermissions()
        refreshWellbeing()
    }

    fun refreshWellbeing() {
        lastWellbeingRefreshMillis = System.currentTimeMillis()
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            val report = usageStatsRepository.getWellbeingReport()
            if (report != _wellbeingReport.value) {
                _wellbeingReport.value = report
            }
            UsageAlertReceiver.checkAndNotify(getApplication())
            Log.d(TAG, "Wellbeing refreshed in ${System.currentTimeMillis() - start}ms")
        }
    }

    fun launchApp(app: AppInfo) {
        val ctx = getApplication<Application>()

        // 1. Check active Focus Mode restriction
        if (focusState.value.isActive && app.packageName in distractingApps.value) {
            val remaining = FocusModeService.formatTimer(focusState.value.remainingSeconds)
            if (settings.value.focusQuietRemindersEnabled) {
                UsageAlertReceiver.postNotification(
                    ctx,
                    UsageAlertReceiver.NOTIF_FOCUS_QUIET_ID,
                    "Stay focused · ${focusState.value.sessionLabel}",
                    "${app.label} is paused. $remaining remaining in your focus session."
                )
            }
            val warning = Intent(ctx, LimitWarningActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(LimitWarningActivity.EXTRA_APP_LABEL, app.label)
                putExtra(LimitWarningActivity.EXTRA_PACKAGE_NAME, app.packageName)
                putExtra(LimitWarningActivity.EXTRA_REASON_TITLE, "Focus Mode is active")
                putExtra(
                    LimitWarningActivity.EXTRA_REASON_BODY,
                    "${app.label} is marked as distracting. $remaining remaining in \"${focusState.value.sessionLabel}\"."
                )
                putExtra(LimitWarningActivity.EXTRA_ALLOW_BYPASS, false)
            }
            ctx.startActivity(warning)
            return
        }

        // 2. Check daily App Limit
        val limit = appLimits.value[app.packageName]
        if (limit != null && usageStatsRepository.hasUsageStatsPermission()) {
            viewModelScope.launch {
                val usedMillis = usageStatsRepository.getTodayUsageForPackage(app.packageName)
                val limitMillis = limit.dailyLimitMinutes * 60_000L
                val warnMillis = (limitMillis * limit.warnAtPercent) / 100L
                val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

                if (usedMillis >= limitMillis) {
                    if (preferences.markLimitNotifiedToday(dayKey, "${app.packageName}:reached")) {
                        sendLimitNotification(
                            app.label,
                            "Daily limit reached (${limit.dailyLimitMinutes} min)."
                        )
                    }
                    if (limit.blockInLauncher) {
                        val warning = Intent(ctx, LimitWarningActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            putExtra(LimitWarningActivity.EXTRA_APP_LABEL, app.label)
                            putExtra(LimitWarningActivity.EXTRA_PACKAGE_NAME, app.packageName)
                            putExtra(LimitWarningActivity.EXTRA_REASON_TITLE, "Daily limit reached")
                            putExtra(
                                LimitWarningActivity.EXTRA_REASON_BODY,
                                "You have used ${app.label} for ${limit.dailyLimitMinutes} minutes today."
                            )
                            putExtra(LimitWarningActivity.EXTRA_ALLOW_BYPASS, true)
                        }
                        ctx.startActivity(warning)
                        return@launch
                    }
                } else if (usedMillis >= warnMillis) {
                    if (preferences.markLimitNotifiedToday(dayKey, "${app.packageName}:warn")) {
                        val remainingMin = ((limitMillis - usedMillis) / 60_000L).coerceAtLeast(1)
                        sendLimitNotification(
                            app.label,
                            "Approaching daily limit — about $remainingMin min left today."
                        )
                    }
                }

                appRepository.launchApp(app)
            }
            return
        }

        // 3. Check Mindful Pause ("Breathing Delay")
        if (app.packageName in mindfulPauseApps.value) {
            val delaySec = settings.value.mindfulDelaySeconds.coerceIn(3, 15)
            val warning = Intent(ctx, LimitWarningActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(LimitWarningActivity.EXTRA_APP_LABEL, app.label)
                putExtra(LimitWarningActivity.EXTRA_PACKAGE_NAME, app.packageName)
                putExtra(LimitWarningActivity.EXTRA_REASON_TITLE, "Take a breath")
                putExtra(
                    LimitWarningActivity.EXTRA_REASON_BODY,
                    "Do you really need to open ${app.label} right now?"
                )
                putExtra(LimitWarningActivity.EXTRA_ALLOW_BYPASS, true)
                putExtra(LimitWarningActivity.EXTRA_DELAY_SECONDS, delaySec)
            }
            ctx.startActivity(warning)
            return
        }

        appRepository.launchApp(app)
    }

    private fun sendLimitNotification(appLabel: String, message: String) {
        val ctx = getApplication<Application>()
        val manager = ctx.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(ctx, LessPhoneApp.CHANNEL_LIMITS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("LessPhone · $appLabel")
            .setContentText(message)
            .setAutoCancel(true)
            .build()
        manager.notify(appLabel.hashCode(), notification)
    }

    fun toggleFavourite(packageName: String) {
        viewModelScope.launch {
            val current = favouritesOrder.value.toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            preferences.saveFavouritesOrder(current)
        }
    }

    fun moveFavourite(packageName: String, direction: Int) {
        viewModelScope.launch {
            val current = favouritesOrder.value.toMutableList()
            val idx = current.indexOf(packageName)
            val newIdx = idx + direction
            if (idx in current.indices && newIdx in current.indices) {
                val item = current.removeAt(idx)
                current.add(newIdx, item)
                preferences.saveFavouritesOrder(current)
            }
        }
    }

    fun toggleHidden(packageName: String) {
        viewModelScope.launch {
            val current = hiddenApps.value.toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            preferences.setHiddenApps(current)
        }
    }

    fun toggleDistractingApp(packageName: String) {
        viewModelScope.launch {
            val current = distractingApps.value.toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            preferences.setDistractingApps(current)
        }
    }

    fun toggleMindfulPauseApp(packageName: String) {
        viewModelScope.launch {
            val current = mindfulPauseApps.value.toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            preferences.setMindfulPauseApps(current)
        }
    }

    fun renameApp(packageName: String, customLabel: String?) {
        viewModelScope.launch {
            preferences.saveCustomLabel(packageName, customLabel)
        }
    }

    fun addRecentSearch(query: String) {
        viewModelScope.launch {
            preferences.addRecentSearch(query)
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            preferences.removeRecentSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            preferences.clearRecentSearches()
        }
    }

    fun openClockApp() = appRepository.openClockApp()

    fun openCalendarApp() = appRepository.openCalendarApp()

    fun openOwnAppInfo() {
        appRepository.openAppInfo(getApplication<Application>().packageName)
    }

    fun saveAppLimit(packageName: String, minutes: Int, blockInLauncher: Boolean) {
        viewModelScope.launch {
            if (minutes <= 0) {
                preferences.removeAppLimit(packageName)
            } else {
                preferences.saveAppLimit(
                    AppLimitConfig(
                        packageName = packageName,
                        dailyLimitMinutes = minutes,
                        warnAtPercent = 80,
                        blockInLauncher = blockInLauncher
                    )
                )
            }
        }
    }

    fun removeAppLimit(packageName: String) {
        viewModelScope.launch {
            preferences.removeAppLimit(packageName)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            preferences.updateSettings(transform)
            val updated = preferences.settingsFlow.first()
            UsageAlertReceiver.syncSchedule(
                getApplication(),
                updated.dailyGoalAlertsEnabled || updated.breakReminderEnabled
            )
            ContinuousSessionReceiver.sync(
                getApplication(),
                updated.continuousAlertEnabled,
                updated.continuousAlertMinutes
            )
        }
    }

    fun startFocusSession(minutes: Int, label: String) {
        FocusModeService.start(getApplication(), minutes, label)
    }

    fun stopFocusSession() {
        FocusModeService.stop(getApplication())
    }

    fun expandNotifications() {
        appRepository.expandNotificationShade()
    }

    companion object {
        private const val TAG = "LessPhoneLifecycle"
        private const val APPS_REFRESH_INTERVAL_MS = 60_000L
        private const val WELLBEING_REFRESH_INTERVAL_MS = 60_000L
    }
}

