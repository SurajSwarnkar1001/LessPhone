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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lessphone.launcher.data.model.AppInfo
import com.lessphone.launcher.data.model.AppLimitConfig
import com.lessphone.launcher.data.model.WellbeingReport
import com.lessphone.launcher.ui.components.MinimalCard
import com.lessphone.launcher.ui.components.MinimalToggleRow
import com.lessphone.launcher.ui.components.MinimalTopBar
import com.lessphone.launcher.ui.components.SectionLabel
import com.lessphone.launcher.ui.components.formatDuration

@Composable
fun AppLimitsScreen(
    allApps: List<AppInfo>,
    appLimits: Map<String, AppLimitConfig>,
    wellbeingReport: WellbeingReport,
    onSaveLimit: (String, Int, Boolean) -> Unit,
    onRemoveLimit: (String) -> Unit,
    onRequestUsagePermission: () -> Unit,
    onBack: () -> Unit
) {
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    val usageByPackage = remember(wellbeingReport) {
        wellbeingReport.todayApps.associate { it.packageName to it.durationMillis }
    }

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
            title = "App Limits",
            subtitle = "Daily budgets & gentle reminders",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp)
        ) {
            if (!wellbeingReport.hasPermission) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    MinimalCard {
                        Column {
                            Text(
                                text = "Usage Access Required",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Grant Usage Access so LessPhone can measure each app's daily time and warn or pause when you hit your limit.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onRequestUsagePermission,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                )
                            ) {
                                Text("Open Usage Access Settings")
                            }
                        }
                    }
                }
            }

            if (appLimits.isNotEmpty()) {
                item { SectionLabel("Active Limits (${appLimits.size})") }
                items(appLimits.values.toList(), key = { "lim_${it.packageName}" }) { cfg ->
                    val app = allApps.firstOrNull { it.packageName == cfg.packageName }
                        ?: AppInfo(cfg.packageName, cfg.packageName.substringAfterLast('.'), "")
                    val usedMillis = usageByPackage[cfg.packageName] ?: 0L
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingApp = app }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                text = "Used ${formatDuration(usedMillis)} of ${cfg.dailyLimitMinutes}m" +
                                    if (cfg.blockInLauncher) " · pause screen on" else " · notify only",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), thickness = 0.5.dp)
                }
            }

            item {
                SectionLabel("Set a Limit")
                Text(
                    text = "Tap any app to configure a daily time budget, 80% warning notification, and optional pause screen when launched from LessPhone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            items(allApps, key = { "all_${it.packageName}" }) { app ->
                val cfg = appLimits[app.packageName]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingApp = app }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        text = cfg?.let { "${it.dailyLimitMinutes}m/day" } ?: "No limit",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cfg != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 0.5.dp)
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
    }

    editingApp?.let { app ->
        val existing = appLimits[app.packageName]
        var minutesSlider by remember(app.packageName) {
            mutableFloatStateOf((existing?.dailyLimitMinutes ?: 30).toFloat())
        }
        var blockToggle by remember(app.packageName) {
            mutableStateOf(existing?.blockInLauncher ?: true)
        }

        AlertDialog(
            onDismissRequest = { editingApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Limit · ${app.label}", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Column {
                    Text(
                        text = "${minutesSlider.toInt()} minutes per day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Slider(
                        value = minutesSlider,
                        onValueChange = { minutesSlider = it },
                        valueRange = 5f..180f,
                        steps = 34,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.onBackground,
                            activeTrackColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    MinimalToggleRow(
                        title = "Pause screen in launcher",
                        subtitle = "Shows a reminder screen when you tap this app after the limit is reached.",
                        checked = blockToggle,
                        onCheckedChange = { blockToggle = it }
                    )
                }
            },
            dismissButton = {
                if (existing != null) {
                    TextButton(onClick = {
                        onRemoveLimit(app.packageName)
                        editingApp = null
                    }) {
                        Text("Remove", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveLimit(app.packageName, minutesSlider.toInt(), blockToggle)
                    editingApp = null
                }) {
                    Text("Save", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        )
    }
}

