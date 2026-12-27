package com.lessphone.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lessphone.launcher.data.model.LessPhoneScreen
import com.lessphone.launcher.data.model.SwipeGestureAction
import com.lessphone.launcher.service.LessPhoneLockService
import com.lessphone.launcher.ui.screens.AppDrawerScreen
import com.lessphone.launcher.ui.screens.AppLimitsScreen
import com.lessphone.launcher.ui.screens.FocusModeScreen
import com.lessphone.launcher.ui.screens.HomeScreen
import com.lessphone.launcher.ui.screens.SettingsScreen
import com.lessphone.launcher.ui.screens.WellbeingScreen
import com.lessphone.launcher.ui.theme.LessPhoneTheme
import com.lessphone.launcher.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional permission; app remains functional if denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(
            TAG,
            "onCreate taskId=$taskId recreated=${savedInstanceState != null} action=${intent?.action}"
        )
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.currentScreen.value != LessPhoneScreen.HOME) {
                    viewModel.navigateTo(LessPhoneScreen.HOME)
                }
                // On a HOME launcher, pressing Back on the home screen stays on home.
            }
        })

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
            var autoFocusSearch by remember { mutableStateOf(false) }

            LessPhoneTheme(
                themeMode = settings.themeMode,
                typographyStyle = settings.typographyStyle,
                fontScale = settings.fontScale
            ) {
                when (screen) {
                    LessPhoneScreen.HOME -> {
                        val favouriteApps by viewModel.favouriteApps.collectAsStateWithLifecycle()
                        val activeNotifications by viewModel.activeNotificationPackages.collectAsStateWithLifecycle()
                        val focusState by viewModel.focusState.collectAsStateWithLifecycle()
                        val distractingApps by viewModel.distractingApps.collectAsStateWithLifecycle()
                        val wellbeingReport by viewModel.wellbeingReport.collectAsStateWithLifecycle()

                        HomeScreen(
                            settings = settings,
                            favouriteApps = favouriteApps,
                            activeNotificationPackages = activeNotifications,
                            focusState = focusState,
                            distractingApps = distractingApps,
                            todayUsageMillis = if (settings.showGoalOnHome) wellbeingReport.todayTotalMillis else 0L,
                            onLaunchApp = { viewModel.launchApp(it) },
                            onNavigate = {
                                autoFocusSearch = false
                                viewModel.navigateTo(it)
                            },
                            onGestureAction = { action ->
                                when (action) {
                                    SwipeGestureAction.NONE -> Unit
                                    SwipeGestureAction.APP_DRAWER -> {
                                        autoFocusSearch = false
                                        viewModel.navigateTo(LessPhoneScreen.APP_DRAWER)
                                    }
                                    SwipeGestureAction.SEARCH -> {
                                        autoFocusSearch = true
                                        viewModel.navigateTo(LessPhoneScreen.APP_DRAWER)
                                    }
                                    SwipeGestureAction.NOTIFICATIONS -> viewModel.expandNotifications()
                                    SwipeGestureAction.FOCUS_MODE -> viewModel.navigateTo(LessPhoneScreen.FOCUS)
                                    SwipeGestureAction.WELLBEING -> viewModel.navigateTo(LessPhoneScreen.WELLBEING)
                                }
                            },
                            onOpenQuickSearch = {
                                autoFocusSearch = true
                                viewModel.navigateTo(LessPhoneScreen.APP_DRAWER)
                            },
                            onOpenClock = { viewModel.openClockApp() },
                            onOpenCalendar = { viewModel.openCalendarApp() },
                            onDoubleTapLock = {
                                if (!LessPhoneLockService.lockScreen()) {
                                    openAccessibilitySettings()
                                }
                            }
                        )
                    }

                    LessPhoneScreen.APP_DRAWER -> {
                        val allApps by viewModel.displayApps.collectAsStateWithLifecycle()
                        val favouritesOrder by viewModel.favouritesOrder.collectAsStateWithLifecycle()
                        val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
                        val mindfulPauseApps by viewModel.mindfulPauseApps.collectAsStateWithLifecycle()
                        val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
                        val activeNotifications by viewModel.activeNotificationPackages.collectAsStateWithLifecycle()

                        AppDrawerScreen(
                            allApps = allApps,
                            favouritesOrder = favouritesOrder,
                            hiddenApps = hiddenApps,
                            mindfulPauseApps = mindfulPauseApps,
                            recentSearches = recentSearches,
                            activeNotificationPackages = activeNotifications,
                            settings = settings,
                            autoFocusSearch = autoFocusSearch,
                            onBack = {
                                autoFocusSearch = false
                                viewModel.navigateTo(LessPhoneScreen.HOME)
                            },
                            onLaunchApp = { viewModel.launchApp(it) },
                            onToggleFavourite = { viewModel.toggleFavourite(it) },
                            onMoveFavourite = { pkg, dir -> viewModel.moveFavourite(pkg, dir) },
                            onToggleHidden = { viewModel.toggleHidden(it) },
                            onToggleMindfulPause = { viewModel.toggleMindfulPauseApp(it) },
                            onRenameApp = { pkg, label -> viewModel.renameApp(pkg, label) },
                            onSaveRecentSearch = { viewModel.addRecentSearch(it) },
                            onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                            onClearRecentSearches = { viewModel.clearRecentSearches() },
                            onOpenAppInfo = { viewModel.appRepository.openAppInfo(it) },
                            onUninstallApp = { viewModel.appRepository.requestUninstall(it) }
                        )
                    }

                    LessPhoneScreen.WELLBEING -> {
                        val wellbeingReport by viewModel.wellbeingReport.collectAsStateWithLifecycle()

                        WellbeingScreen(
                            report = wellbeingReport,
                            dailyGoalMinutes = settings.dailyScreenTimeGoalMinutes,
                            onBack = { viewModel.navigateTo(LessPhoneScreen.HOME) },
                            onRequestPermission = { openUsageAccessSettings() },
                            onOpenOwnAppInfo = { viewModel.openOwnAppInfo() },
                            onRefresh = { viewModel.refreshWellbeing() }
                        )
                    }

                    LessPhoneScreen.FOCUS -> {
                        val focusState by viewModel.focusState.collectAsStateWithLifecycle()
                        val allApps by viewModel.displayApps.collectAsStateWithLifecycle()
                        val distractingApps by viewModel.distractingApps.collectAsStateWithLifecycle()
                        val focusHistory by viewModel.focusHistory.collectAsStateWithLifecycle()

                        FocusModeScreen(
                            focusState = focusState,
                            strictFocusMode = settings.strictFocusMode,
                            allApps = allApps,
                            distractingApps = distractingApps,
                            history = focusHistory,
                            onStartSession = { mins, label ->
                                ensurePostNotificationsPermission()
                                viewModel.startFocusSession(mins, label)
                            },
                            onStopSession = { viewModel.stopFocusSession() },
                            onToggleDistracting = { viewModel.toggleDistractingApp(it) },
                            onBack = { viewModel.navigateTo(LessPhoneScreen.HOME) }
                        )
                    }

                    LessPhoneScreen.LIMITS -> {
                        val allApps by viewModel.displayApps.collectAsStateWithLifecycle()
                        val appLimits by viewModel.appLimits.collectAsStateWithLifecycle()
                        val wellbeingReport by viewModel.wellbeingReport.collectAsStateWithLifecycle()

                        AppLimitsScreen(
                            allApps = allApps,
                            appLimits = appLimits,
                            wellbeingReport = wellbeingReport,
                            onSaveLimit = { pkg, mins, block ->
                                ensurePostNotificationsPermission()
                                viewModel.saveAppLimit(pkg, mins, block)
                            },
                            onRemoveLimit = { viewModel.removeAppLimit(it) },
                            onRequestUsagePermission = { openUsageAccessSettings() },
                            onBack = { viewModel.navigateTo(LessPhoneScreen.HOME) }
                        )
                    }

                    LessPhoneScreen.SETTINGS -> {
                        val wellbeingReport by viewModel.wellbeingReport.collectAsStateWithLifecycle()
                        val notificationAccessEnabled by viewModel.notificationAccessEnabled.collectAsStateWithLifecycle()
                        val lockServiceEnabled by viewModel.lockServiceEnabled.collectAsStateWithLifecycle()

                        SettingsScreen(
                            settings = settings,
                            hasUsagePermission = wellbeingReport.hasPermission,
                            hasNotificationAccess = notificationAccessEnabled,
                            hasLockServiceAccess = lockServiceEnabled,
                            onUpdateSettings = { transform ->
                                ensurePostNotificationsPermission()
                                viewModel.updateSettings(transform)
                            },
                            onOpenHomeSettings = { openDefaultHomeSettings() },
                            onOpenUsageSettings = { openUsageAccessSettings() },
                            onOpenNotificationSettings = { openNotificationListenerSettings() },
                            onOpenAccessibilitySettings = { openAccessibilitySettings() },
                            onOpenOwnAppInfo = { viewModel.openOwnAppInfo() },
                            onBack = { viewModel.navigateTo(LessPhoneScreen.HOME) }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart taskId=$taskId")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume taskId=$taskId screen=${viewModel.currentScreen.value}")
        viewModel.onLauncherResumed()
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause taskId=$taskId")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop taskId=$taskId")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy taskId=$taskId isFinishing=$isFinishing")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d(TAG, "onNewIntent taskId=$taskId action=${intent.action} categories=${intent.categories}")
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.navigateTo(LessPhoneScreen.HOME)
        }
    }

    private fun ensurePostNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun openUsageAccessSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    private fun openNotificationListenerSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun openDefaultHomeSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    companion object {
        private const val TAG = "LessPhoneLifecycle"
    }
}

