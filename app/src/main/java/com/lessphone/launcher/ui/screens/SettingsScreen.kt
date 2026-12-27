package com.lessphone.launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lessphone.launcher.data.model.AppThemeMode
import com.lessphone.launcher.data.model.SwipeGestureAction
import com.lessphone.launcher.data.model.TypographyStyle
import com.lessphone.launcher.data.model.UserSettings
import com.lessphone.launcher.ui.components.MinimalCard
import com.lessphone.launcher.ui.components.MinimalChip
import com.lessphone.launcher.ui.components.MinimalToggleRow
import com.lessphone.launcher.ui.components.MinimalTopBar
import com.lessphone.launcher.ui.components.SectionLabel

@Composable
fun SettingsScreen(
    settings: UserSettings,
    hasUsagePermission: Boolean,
    hasNotificationAccess: Boolean,
    hasLockServiceAccess: Boolean,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            MinimalTopBar(
                title = "Settings",
                subtitle = "Personalization & permissions",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp)
            ) {
            item {
                SectionLabel("Theme")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        MinimalChip(
                            label = mode.label,
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SectionLabel("Typography")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypographyStyle.entries.forEach { style ->
                        MinimalChip(
                            label = style.label,
                            selected = settings.typographyStyle == style,
                            onClick = { onUpdateSettings { it.copy(typographyStyle = style) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Font size · ${(settings.fontScale * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Slider(
                    value = settings.fontScale,
                    onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v) } },
                    valueRange = 0.85f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Home item spacing · ${settings.itemSpacingDp} dp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Slider(
                    value = settings.itemSpacingDp.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(itemSpacingDp = v.toInt()) } },
                    valueRange = 10f..32f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }

            item {
                SectionLabel("Home Screen")
                MinimalToggleRow(
                    title = "Show date and day",
                    checked = settings.showDateOnHome,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showDateOnHome = v) } }
                )
                MinimalToggleRow(
                    title = "24-hour clock",
                    checked = settings.use24HourClock,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(use24HourClock = v) } }
                )
                MinimalToggleRow(
                    title = "Minimal notification dots",
                    subtitle = "Shows a subtle dot next to apps with active notifications.",
                    checked = settings.showNotificationDots,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showNotificationDots = v) } }
                )
                MinimalToggleRow(
                    title = "Show battery percentage",
                    subtitle = "Displays subtle text battery level next to the date.",
                    checked = settings.showBatteryOnHome,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showBatteryOnHome = v) } }
                )
                MinimalToggleRow(
                    title = "Show daily screen goal on Home",
                    checked = settings.showGoalOnHome,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showGoalOnHome = v) } }
                )
                MinimalToggleRow(
                    title = "Double-tap empty space to lock",
                    subtitle = "Turns off screen using minimal Accessibility action (preserves fingerprint unlock).",
                    checked = settings.doubleTapToLock,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapToLock = v) } }
                )
            }

            item {
                SectionLabel("Mindfulness & Focus")
                MinimalToggleRow(
                    title = "Auto-open single search result",
                    subtitle = "Launches immediately when drawer search matches 1 app.",
                    checked = settings.autoLaunchSingleResult,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoLaunchSingleResult = v) } }
                )
                MinimalToggleRow(
                    title = "Strict Focus Mode",
                    subtitle = "Requires a 5-second cooldown before ending a session early.",
                    checked = settings.strictFocusMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(strictFocusMode = v) } }
                )
                MinimalToggleRow(
                    title = "Focus Mode quiet reminders",
                    subtitle = "Sends a gentle notification if you tap a distracting app during focus.",
                    checked = settings.focusQuietRemindersEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(focusQuietRemindersEnabled = v) } }
                )
                MinimalToggleRow(
                    title = "Daily screen time goal alerts",
                    subtitle = "Notifies at 80% and 100% of your daily goal (needs Usage Access).",
                    checked = settings.dailyGoalAlertsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(dailyGoalAlertsEnabled = v) } }
                )
                MinimalToggleRow(
                    title = "Overuse / break reminders",
                    subtitle = "Gentle reminder at each screen-time milestone today.",
                    checked = settings.breakReminderEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(breakReminderEnabled = v) } }
                )
                if (settings.breakReminderEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Break reminder interval · every ${settings.breakReminderMinutes} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 45, 60, 90).forEach { mins ->
                            MinimalChip(
                                label = "${mins}m",
                                selected = settings.breakReminderMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(breakReminderMinutes = mins) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                MinimalToggleRow(
                    title = "Nonstop usage alert",
                    subtitle = "Notifies if you use your phone continuously without turning off the screen.",
                    checked = settings.continuousAlertEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(continuousAlertEnabled = v) } }
                )
                if (settings.continuousAlertEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Alert after nonstop · ${settings.continuousAlertMinutes} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 20, 30, 45, 60).forEach { mins ->
                            MinimalChip(
                                label = "${mins}m",
                                selected = settings.continuousAlertMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(continuousAlertMinutes = mins) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Mindful Pause delay · ${settings.mindfulDelaySeconds}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Slider(
                    value = settings.mindfulDelaySeconds.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(mindfulDelaySeconds = v.toInt()) } },
                    valueRange = 3f..15f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Daily screen time goal · ${settings.dailyScreenTimeGoalMinutes} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Slider(
                    value = settings.dailyScreenTimeGoalMinutes.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(dailyScreenTimeGoalMinutes = v.toInt()) } },
                    valueRange = 30f..480f,
                    steps = 14,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }

            item {
                SectionLabel("Swipe Gestures")
                MinimalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GestureCycleRow("Swipe Up", settings.swipeUpAction) { next ->
                            onUpdateSettings { it.copy(swipeUpAction = next) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                        GestureCycleRow("Swipe Down", settings.swipeDownAction) { next ->
                            onUpdateSettings { it.copy(swipeDownAction = next) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                        GestureCycleRow("Swipe Left", settings.swipeLeftAction) { next ->
                            onUpdateSettings { it.copy(swipeLeftAction = next) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                        GestureCycleRow("Swipe Right", settings.swipeRightAction) { next ->
                            onUpdateSettings { it.copy(swipeRightAction = next) }
                        }
                    }
                }
            }

            item {
                SectionLabel("Android Setup & Permissions")
                PermissionActionRow(
                    title = "Default Home Launcher",
                    status = "Open Settings",
                    onClick = onOpenHomeSettings
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                PermissionActionRow(
                    title = "Usage Access (Wellbeing & Limits)",
                    status = if (hasUsagePermission) "Granted" else "Tap to grant",
                    onClick = onOpenUsageSettings
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                PermissionActionRow(
                    title = "Notification Access (Dots)",
                    status = if (hasNotificationAccess) "Granted" else "Optional · Tap to grant",
                    onClick = onOpenNotificationSettings
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                PermissionActionRow(
                    title = "Double-Tap Lock (Accessibility)",
                    status = if (hasLockServiceAccess) "Granted" else "Optional · Tap to grant",
                    onClick = onOpenAccessibilitySettings
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                PermissionActionRow(
                    title = "Unlock Restricted Settings",
                    status = "Open App Info",
                    onClick = onOpenOwnAppInfo
                )
            }

            item {
                val uriHandler = LocalUriHandler.current
                Spacer(modifier = Modifier.height(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "LessPhone v1.2.1 · Designed for OnePlus 12R",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Built by ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Suraj Swarnkar",
                            style = MaterialTheme.typography.labelSmall.copy(
                                textDecoration = TextDecoration.Underline
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.clickable {
                                uriHandler.openUri("https://www.linkedin.com/in/suraj-swarnkar-596b3820b/")
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        }
    }
}

@Composable
private fun GestureCycleRow(
    label: String,
    current: SwipeGestureAction,
    onSelectNext: (SwipeGestureAction) -> Unit
) {
    val entries = SwipeGestureAction.entries
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val next = entries[(entries.indexOf(current) + 1) % entries.size]
                onSelectNext(next)
            }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(current.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    status: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(status, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

