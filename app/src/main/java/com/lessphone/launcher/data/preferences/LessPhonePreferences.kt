package com.lessphone.launcher.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lessphone.launcher.data.model.AppLimitConfig
import com.lessphone.launcher.data.model.AppThemeMode
import com.lessphone.launcher.data.model.FocusSessionRecord
import com.lessphone.launcher.data.model.SwipeGestureAction
import com.lessphone.launcher.data.model.TypographyStyle
import com.lessphone.launcher.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "lessphone_prefs")

class LessPhonePreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TYPOGRAPHY_STYLE = stringPreferencesKey("typography_style")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ITEM_SPACING = intPreferencesKey("item_spacing")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_NOTIF_DOTS = booleanPreferencesKey("show_notif_dots")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SWIPE_UP = stringPreferencesKey("swipe_up")
        val SWIPE_DOWN = stringPreferencesKey("swipe_down")
        val SWIPE_LEFT = stringPreferencesKey("swipe_left")
        val SWIPE_RIGHT = stringPreferencesKey("swipe_right")
        val FAVOURITES_ORDER_JSON = stringPreferencesKey("favourites_order_json")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        val DISTRACTING_APPS = stringSetPreferencesKey("distracting_apps")
        val APP_LIMITS_JSON = stringPreferencesKey("app_limits_json")
        val FOCUS_HISTORY_JSON = stringPreferencesKey("focus_history_json")
        val WARNED_LIMITS_DAY = stringPreferencesKey("warned_limits_day")
        val WARNED_LIMITS_SET = stringSetPreferencesKey("warned_limits_set")
        val SHOW_BATTERY = booleanPreferencesKey("show_battery")
        val SHOW_GOAL_HOME = booleanPreferencesKey("show_goal_home")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single")
        val STRICT_FOCUS_MODE = booleanPreferencesKey("strict_focus_mode")
        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        val DAILY_GOAL_ALERTS = booleanPreferencesKey("daily_goal_alerts")
        val BREAK_REMINDER_ENABLED = booleanPreferencesKey("break_reminder_enabled")
        val BREAK_REMINDER_MINUTES = intPreferencesKey("break_reminder_minutes")
        val FOCUS_QUIET_REMINDERS = booleanPreferencesKey("focus_quiet_reminders")
        val CONTINUOUS_ALERT_ENABLED = booleanPreferencesKey("continuous_alert_enabled")
        val CONTINUOUS_ALERT_MINUTES = intPreferencesKey("continuous_alert_minutes")
        val MINDFUL_PAUSE_APPS = stringSetPreferencesKey("mindful_pause_apps")
        val CUSTOM_LABELS_JSON = stringPreferencesKey("custom_labels_json")
        val RECENT_SEARCHES_JSON = stringPreferencesKey("recent_searches_json")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            typographyStyle = prefs[Keys.TYPOGRAPHY_STYLE]?.let { runCatching { TypographyStyle.valueOf(it) }.getOrNull() }
                ?: TypographyStyle.SANS,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            itemSpacingDp = prefs[Keys.ITEM_SPACING] ?: 18,
            showDateOnHome = prefs[Keys.SHOW_DATE] ?: true,
            showNotificationDots = prefs[Keys.SHOW_NOTIF_DOTS] ?: true,
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            swipeUpAction = parseGesture(prefs[Keys.SWIPE_UP], SwipeGestureAction.APP_DRAWER),
            swipeDownAction = parseGesture(prefs[Keys.SWIPE_DOWN], SwipeGestureAction.NOTIFICATIONS),
            swipeLeftAction = parseGesture(prefs[Keys.SWIPE_LEFT], SwipeGestureAction.FOCUS_MODE),
            swipeRightAction = parseGesture(prefs[Keys.SWIPE_RIGHT], SwipeGestureAction.WELLBEING),
            showBatteryOnHome = prefs[Keys.SHOW_BATTERY] ?: true,
            showGoalOnHome = prefs[Keys.SHOW_GOAL_HOME] ?: false,
            dailyScreenTimeGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 120,
            mindfulDelaySeconds = prefs[Keys.MINDFUL_DELAY_SECONDS] ?: 5,
            autoLaunchSingleResult = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: false,
            strictFocusMode = prefs[Keys.STRICT_FOCUS_MODE] ?: false,
            doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: false,
            dailyGoalAlertsEnabled = prefs[Keys.DAILY_GOAL_ALERTS] ?: true,
            breakReminderEnabled = prefs[Keys.BREAK_REMINDER_ENABLED] ?: false,
            breakReminderMinutes = prefs[Keys.BREAK_REMINDER_MINUTES] ?: 60,
            focusQuietRemindersEnabled = prefs[Keys.FOCUS_QUIET_REMINDERS] ?: true,
            continuousAlertEnabled = prefs[Keys.CONTINUOUS_ALERT_ENABLED] ?: false,
            continuousAlertMinutes = prefs[Keys.CONTINUOUS_ALERT_MINUTES] ?: 20
        )
    }

    val mindfulPauseAppsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.MINDFUL_PAUSE_APPS] ?: emptySet()
    }

    val customLabelsFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        decodeStringMap(prefs[Keys.CUSTOM_LABELS_JSON])
    }

    val recentSearchesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON])
    }

    val favouritesOrderFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        decodeStringList(prefs[Keys.FAVOURITES_ORDER_JSON])
    }

    val hiddenAppsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.HIDDEN_APPS] ?: emptySet()
    }

    val distractingAppsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.DISTRACTING_APPS] ?: emptySet()
    }

    val appLimitsFlow: Flow<Map<String, AppLimitConfig>> = context.dataStore.data.map { prefs ->
        decodeLimits(prefs[Keys.APP_LIMITS_JSON])
    }

    val focusHistoryFlow: Flow<List<FocusSessionRecord>> = context.dataStore.data.map { prefs ->
        decodeFocusHistory(prefs[Keys.FOCUS_HISTORY_JSON])
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.dataStore.edit { prefs ->
            val current = UserSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.DARK,
                typographyStyle = prefs[Keys.TYPOGRAPHY_STYLE]?.let { runCatching { TypographyStyle.valueOf(it) }.getOrNull() }
                    ?: TypographyStyle.SANS,
                fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
                itemSpacingDp = prefs[Keys.ITEM_SPACING] ?: 18,
                showDateOnHome = prefs[Keys.SHOW_DATE] ?: true,
                showNotificationDots = prefs[Keys.SHOW_NOTIF_DOTS] ?: true,
                use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
                swipeUpAction = parseGesture(prefs[Keys.SWIPE_UP], SwipeGestureAction.APP_DRAWER),
                swipeDownAction = parseGesture(prefs[Keys.SWIPE_DOWN], SwipeGestureAction.NOTIFICATIONS),
                swipeLeftAction = parseGesture(prefs[Keys.SWIPE_LEFT], SwipeGestureAction.FOCUS_MODE),
                swipeRightAction = parseGesture(prefs[Keys.SWIPE_RIGHT], SwipeGestureAction.WELLBEING),
                showBatteryOnHome = prefs[Keys.SHOW_BATTERY] ?: true,
                showGoalOnHome = prefs[Keys.SHOW_GOAL_HOME] ?: false,
                dailyScreenTimeGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 120,
                mindfulDelaySeconds = prefs[Keys.MINDFUL_DELAY_SECONDS] ?: 5,
                autoLaunchSingleResult = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: false,
                strictFocusMode = prefs[Keys.STRICT_FOCUS_MODE] ?: false,
                doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: false,
                dailyGoalAlertsEnabled = prefs[Keys.DAILY_GOAL_ALERTS] ?: true,
                breakReminderEnabled = prefs[Keys.BREAK_REMINDER_ENABLED] ?: false,
                breakReminderMinutes = prefs[Keys.BREAK_REMINDER_MINUTES] ?: 60,
                focusQuietRemindersEnabled = prefs[Keys.FOCUS_QUIET_REMINDERS] ?: true,
                continuousAlertEnabled = prefs[Keys.CONTINUOUS_ALERT_ENABLED] ?: false,
                continuousAlertMinutes = prefs[Keys.CONTINUOUS_ALERT_MINUTES] ?: 20
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.TYPOGRAPHY_STYLE] = updated.typographyStyle.name
            prefs[Keys.FONT_SCALE] = updated.fontScale.coerceIn(0.85f, 1.3f)
            prefs[Keys.ITEM_SPACING] = updated.itemSpacingDp.coerceIn(10, 32)
            prefs[Keys.SHOW_DATE] = updated.showDateOnHome
            prefs[Keys.SHOW_NOTIF_DOTS] = updated.showNotificationDots
            prefs[Keys.USE_24_HOUR] = updated.use24HourClock
            prefs[Keys.SWIPE_UP] = updated.swipeUpAction.name
            prefs[Keys.SWIPE_DOWN] = updated.swipeDownAction.name
            prefs[Keys.SWIPE_LEFT] = updated.swipeLeftAction.name
            prefs[Keys.SWIPE_RIGHT] = updated.swipeRightAction.name
            prefs[Keys.SHOW_BATTERY] = updated.showBatteryOnHome
            prefs[Keys.SHOW_GOAL_HOME] = updated.showGoalOnHome
            prefs[Keys.DAILY_GOAL_MINUTES] = updated.dailyScreenTimeGoalMinutes.coerceIn(30, 720)
            prefs[Keys.MINDFUL_DELAY_SECONDS] = updated.mindfulDelaySeconds.coerceIn(3, 15)
            prefs[Keys.AUTO_LAUNCH_SINGLE] = updated.autoLaunchSingleResult
            prefs[Keys.STRICT_FOCUS_MODE] = updated.strictFocusMode
            prefs[Keys.DOUBLE_TAP_LOCK] = updated.doubleTapToLock
            prefs[Keys.DAILY_GOAL_ALERTS] = updated.dailyGoalAlertsEnabled
            prefs[Keys.BREAK_REMINDER_ENABLED] = updated.breakReminderEnabled
            prefs[Keys.BREAK_REMINDER_MINUTES] = updated.breakReminderMinutes.coerceIn(15, 180)
            prefs[Keys.FOCUS_QUIET_REMINDERS] = updated.focusQuietRemindersEnabled
            prefs[Keys.CONTINUOUS_ALERT_ENABLED] = updated.continuousAlertEnabled
            prefs[Keys.CONTINUOUS_ALERT_MINUTES] = updated.continuousAlertMinutes.coerceIn(5, 120)
        }
    }

    suspend fun setMindfulPauseApps(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MINDFUL_PAUSE_APPS] = packages
        }
    }

    suspend fun saveCustomLabel(packageName: String, customLabel: String?) {
        context.dataStore.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.CUSTOM_LABELS_JSON]).toMutableMap()
            val cleaned = customLabel?.trim().orEmpty()
            if (cleaned.isEmpty()) {
                current.remove(packageName)
            } else {
                current[packageName] = cleaned.take(32)
            }
            prefs[Keys.CUSTOM_LABELS_JSON] = encodeStringMap(current)
        }
    }

    suspend fun addRecentSearch(query: String) {
        val cleaned = query.trim().take(32)
        if (cleaned.length < 2) return
        context.dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON])
                .filterNot { it.equals(cleaned, ignoreCase = true) }
                .toMutableList()
            current.add(0, cleaned)
            prefs[Keys.RECENT_SEARCHES_JSON] = encodeStringList(current.take(8))
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_SEARCHES_JSON])
                .filterNot { it.equals(query, ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES_JSON] = encodeStringList(current)
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { prefs ->
            prefs[Keys.RECENT_SEARCHES_JSON] = encodeStringList(emptyList())
        }
    }

    suspend fun saveFavouritesOrder(packages: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FAVOURITES_ORDER_JSON] = encodeStringList(packages.distinct())
        }
    }

    suspend fun setHiddenApps(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDDEN_APPS] = packages
        }
    }

    suspend fun setDistractingApps(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISTRACTING_APPS] = packages
        }
    }

    suspend fun saveAppLimit(config: AppLimitConfig?) {
        context.dataStore.edit { prefs ->
            val current = decodeLimits(prefs[Keys.APP_LIMITS_JSON]).toMutableMap()
            if (config == null || config.dailyLimitMinutes <= 0) {
                return@edit
            }
            current[config.packageName] = config
            prefs[Keys.APP_LIMITS_JSON] = encodeLimits(current)
        }
    }

    suspend fun removeAppLimit(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = decodeLimits(prefs[Keys.APP_LIMITS_JSON]).toMutableMap()
            current.remove(packageName)
            prefs[Keys.APP_LIMITS_JSON] = encodeLimits(current)
        }
    }

    suspend fun appendFocusSession(record: FocusSessionRecord) {
        context.dataStore.edit { prefs ->
            val current = decodeFocusHistory(prefs[Keys.FOCUS_HISTORY_JSON]).toMutableList()
            current.add(0, record)
            val trimmed = current.take(100)
            prefs[Keys.FOCUS_HISTORY_JSON] = encodeFocusHistory(trimmed)
        }
    }

    suspend fun markLimitNotifiedToday(dayKey: String, warningKey: String): Boolean {
        var shouldNotify = false
        context.dataStore.edit { prefs ->
            val savedDay = prefs[Keys.WARNED_LIMITS_DAY]
            val currentSet = if (savedDay == dayKey) {
                (prefs[Keys.WARNED_LIMITS_SET] ?: emptySet()).toMutableSet()
            } else {
                mutableSetOf()
            }
            if (currentSet.add(warningKey)) {
                shouldNotify = true
                prefs[Keys.WARNED_LIMITS_DAY] = dayKey
                prefs[Keys.WARNED_LIMITS_SET] = currentSet
            }
        }
        return shouldNotify
    }

    private fun parseGesture(value: String?, default: SwipeGestureAction): SwipeGestureAction {
        return value?.let { runCatching { SwipeGestureAction.valueOf(it) }.getOrNull() } ?: default
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getString(k)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeLimits(map: Map<String, AppLimitConfig>): String {
        val arr = JSONArray()
        map.values.forEach { cfg ->
            arr.put(JSONObject().apply {
                put("pkg", cfg.packageName)
                put("min", cfg.dailyLimitMinutes)
                put("warn", cfg.warnAtPercent)
                put("block", cfg.blockInLauncher)
            })
        }
        return arr.toString()
    }

    private fun decodeLimits(json: String?): Map<String, AppLimitConfig> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(json)
            val result = mutableMapOf<String, AppLimitConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.getString("pkg")
                result[pkg] = AppLimitConfig(
                    packageName = pkg,
                    dailyLimitMinutes = obj.getInt("min"),
                    warnAtPercent = obj.optInt("warn", 80),
                    blockInLauncher = obj.optBoolean("block", true)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeFocusHistory(list: List<FocusSessionRecord>): String {
        val arr = JSONArray()
        list.forEach { rec ->
            arr.put(JSONObject().apply {
                put("id", rec.id)
                put("start", rec.startTimeMillis)
                put("min", rec.durationMinutes)
                put("done", rec.completed)
                put("label", rec.label)
            })
        }
        return arr.toString()
    }

    private fun decodeFocusHistory(json: String?): List<FocusSessionRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        FocusSessionRecord(
                            id = obj.getLong("id"),
                            startTimeMillis = obj.getLong("start"),
                            durationMinutes = obj.getInt("min"),
                            completed = obj.getBoolean("done"),
                            label = obj.optString("label", "Focus")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

