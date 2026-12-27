package com.lessphone.launcher.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lessphone.launcher.data.model.AppInfo
import com.lessphone.launcher.data.model.FocusState
import com.lessphone.launcher.data.model.LessPhoneScreen
import com.lessphone.launcher.data.model.SwipeGestureAction
import com.lessphone.launcher.data.model.UserSettings
import com.lessphone.launcher.service.FocusModeService
import com.lessphone.launcher.ui.components.NotificationDot
import com.lessphone.launcher.ui.components.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private fun readBatteryLabel(context: Context): String {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return ""
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    if (level < 0 || scale <= 0) return ""
    val pct = (level * 100) / scale
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return if (charging) "$pct% ⚡" else "$pct%"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: UserSettings,
    favouriteApps: List<AppInfo>,
    activeNotificationPackages: Set<String>,
    focusState: FocusState,
    distractingApps: Set<String>,
    todayUsageMillis: Long,
    onLaunchApp: (AppInfo) -> Unit,
    onNavigate: (LessPhoneScreen) -> Unit,
    onGestureAction: (SwipeGestureAction) -> Unit,
    onOpenQuickSearch: () -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onDoubleTapLock: () -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var batteryLabel by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            batteryLabel = withContext(Dispatchers.IO) { readBatteryLabel(context) }
            delay(15_000L)
        }
    }

    val clockPattern = if (settings.use24HourClock) "HH:mm" else "hh:mm"
    val timeFormatter = remember(clockPattern) { SimpleDateFormat(clockPattern, Locale.getDefault()) }
    val amPmFormatter = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }

    val currentDate = remember(nowMillis) { Date(nowMillis) }
    val timeText = remember(currentDate, timeFormatter) { timeFormatter.format(currentDate) }
    val amPmText = remember(currentDate, settings.use24HourClock) {
        if (settings.use24HourClock) "" else amPmFormatter.format(currentDate)
    }
    val dateText = remember(currentDate) { dateFormatter.format(currentDate) }

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(settings.doubleTapToLock) {
                if (settings.doubleTapToLock) {
                    detectTapGestures(
                        onDoubleTap = { onDoubleTapLock() }
                    )
                }
            }
            .pointerInput(settings) {
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    },
                    onDragEnd = {
                        val threshold = 110f
                        if (abs(dragY) > abs(dragX)) {
                            if (dragY < -threshold) onGestureAction(settings.swipeUpAction)
                            else if (dragY > threshold) onGestureAction(settings.swipeDownAction)
                        } else {
                            if (dragX < -threshold) onGestureAction(settings.swipeLeftAction)
                            else if (dragX > threshold) onGestureAction(settings.swipeRightAction)
                        }
                    }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 28.dp)
        ) {
            Spacer(modifier = Modifier.height(52.dp))

            // Clock (tap opens Alarm/Clock)
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.clickable { onOpenClock() }
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (amPmText.isNotEmpty()) {
                    Text(
                        text = amPmText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 14.dp)
                    )
                }
            }

            // Date (tap opens Calendar) + subtle battery
            if (settings.showDateOnHome || settings.showBatteryOnHome) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (settings.showDateOnHome) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onOpenCalendar() }
                        )
                    }
                    if (settings.showBatteryOnHome && batteryLabel.isNotEmpty()) {
                        Text(
                            text = if (settings.showDateOnHome) "· $batteryLabel" else batteryLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            if (settings.showGoalOnHome && todayUsageMillis > 0L) {
                Spacer(modifier = Modifier.height(6.dp))
                val goalMillis = settings.dailyScreenTimeGoalMinutes * 60_000L
                Text(
                    text = "Screen today: ${formatDuration(todayUsageMillis)} / ${formatDuration(goalMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.clickable { onNavigate(LessPhoneScreen.WELLBEING) }
                )
            }

            // Active focus indicator
            AnimatedVisibility(
                visible = focusState.isActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onNavigate(LessPhoneScreen.FOCUS) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${focusState.sessionLabel} · ${FocusModeService.formatTimer(focusState.remainingSeconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Minimalist text-only favourite apps (plain Column avoids LazyColumn overhead on resume)
            Column(
                verticalArrangement = Arrangement.spacedBy(settings.itemSpacingDp.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                favouriteApps.forEach { app ->
                    val hasNotif = settings.showNotificationDots && app.packageName in activeNotificationPackages
                    val pausedByFocus = focusState.isActive && app.packageName in distractingApps

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onNavigate(LessPhoneScreen.APP_DRAWER) }
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = (23 * settings.fontScale).sp,
                                fontWeight = if (pausedByFocus) FontWeight.ExtraLight else FontWeight.Light
                            ),
                            color = if (pausedByFocus) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                        if (hasNotif) {
                            Spacer(modifier = Modifier.width(10.dp))
                            NotificationDot()
                        }
                        if (pausedByFocus) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (favouriteApps.isEmpty()) {
                    Text(
                        text = "Tap Apps to pin favourites",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { onNavigate(LessPhoneScreen.APP_DRAWER) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Subtle bottom navigation row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .clickable { onNavigate(LessPhoneScreen.APP_DRAWER) }
                            .padding(vertical = 8.dp)
                    )
                    Text(
                        text = "Wellbeing",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onNavigate(LessPhoneScreen.WELLBEING) }
                            .padding(vertical = 8.dp)
                    )
                    Text(
                        text = "Focus",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onNavigate(LessPhoneScreen.FOCUS) }
                            .padding(vertical = 8.dp)
                    )
                    Text(
                        text = "Limits",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onNavigate(LessPhoneScreen.LIMITS) }
                            .padding(vertical = 8.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenQuickSearch, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search apps",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { onNavigate(LessPhoneScreen.SETTINGS) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
