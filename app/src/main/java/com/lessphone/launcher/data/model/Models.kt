package com.lessphone.launcher.data.model

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light")
}

enum class TypographyStyle(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono")
}

enum class SwipeGestureAction(val label: String) {
    NONE("None"),
    APP_DRAWER("Open App Drawer"),
    NOTIFICATIONS("Open Notifications"),
    FOCUS_MODE("Open Focus Mode"),
    WELLBEING("Open Digital Wellbeing"),
    SEARCH("Quick Search")
}

data class AppInfo(
    val packageName: String,
    val label: String,
    val activityName: String,
    val isSystemApp: Boolean = false
)

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val typographyStyle: TypographyStyle = TypographyStyle.SANS,
    val fontScale: Float = 1.0f, // 0.85f .. 1.3f
    val itemSpacingDp: Int = 18, // 10 .. 30
    val showClockSeconds: Boolean = false,
    val showNotificationDots: Boolean = true,
    val showDateOnHome: Boolean = true,
    val use24HourClock: Boolean = false,
    val swipeUpAction: SwipeGestureAction = SwipeGestureAction.APP_DRAWER,
    val swipeDownAction: SwipeGestureAction = SwipeGestureAction.NOTIFICATIONS,
    val swipeLeftAction: SwipeGestureAction = SwipeGestureAction.FOCUS_MODE,
    val swipeRightAction: SwipeGestureAction = SwipeGestureAction.WELLBEING,
    val doubleTapLockHint: Boolean = false,
    val showBatteryOnHome: Boolean = true,
    val showGoalOnHome: Boolean = false,
    val dailyScreenTimeGoalMinutes: Int = 120,
    val mindfulDelaySeconds: Int = 5,
    val autoLaunchSingleResult: Boolean = false,
    val strictFocusMode: Boolean = false,
    val doubleTapToLock: Boolean = false,
    val dailyGoalAlertsEnabled: Boolean = true,
    val breakReminderEnabled: Boolean = false,
    val breakReminderMinutes: Int = 60,
    val focusQuietRemindersEnabled: Boolean = true,
    val continuousAlertEnabled: Boolean = false,
    val continuousAlertMinutes: Int = 20
)

data class FocusSessionRecord(
    val id: Long,
    val startTimeMillis: Long,
    val durationMinutes: Int,
    val completed: Boolean,
    val label: String
)

data class FocusState(
    val isActive: Boolean = false,
    val totalDurationSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 0,
    val sessionLabel: String = "Deep Focus",
    val startTimeMillis: Long = 0L
)

data class AppUsageItem(
    val packageName: String,
    val label: String,
    val durationMillis: Long,
    val lastTimeUsed: Long
)

data class DailyUsageSummary(
    val dateMillis: Long,
    val dayLabel: String,
    val totalMillis: Long
)

data class WellbeingReport(
    val hasPermission: Boolean = false,
    val todayTotalMillis: Long = 0L,
    val todayApps: List<AppUsageItem> = emptyList(),
    val weeklySummaries: List<DailyUsageSummary> = emptyList(),
    val weeklyTotalMillis: Long = 0L
)

data class AppLimitConfig(
    val packageName: String,
    val dailyLimitMinutes: Int,
    val warnAtPercent: Int = 80,
    val blockInLauncher: Boolean = true
)

enum class LessPhoneScreen {
    HOME,
    APP_DRAWER,
    WELLBEING,
    FOCUS,
    LIMITS,
    SETTINGS
}

