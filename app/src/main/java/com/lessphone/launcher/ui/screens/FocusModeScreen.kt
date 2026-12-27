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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lessphone.launcher.data.model.AppInfo
import com.lessphone.launcher.data.model.FocusSessionRecord
import com.lessphone.launcher.data.model.FocusState
import com.lessphone.launcher.service.FocusModeService
import com.lessphone.launcher.ui.components.MinimalCard
import com.lessphone.launcher.ui.components.MinimalChip
import com.lessphone.launcher.ui.components.MinimalTopBar
import com.lessphone.launcher.ui.components.SectionLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusModeScreen(
    focusState: FocusState,
    strictFocusMode: Boolean,
    allApps: List<AppInfo>,
    distractingApps: Set<String>,
    history: List<FocusSessionRecord>,
    onStartSession: (Int, String) -> Unit,
    onStopSession: () -> Unit,
    onToggleDistracting: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var customInput by remember { mutableStateOf("") }
    var sessionLabel by remember { mutableStateOf("Deep Focus") }
    var showAppPicker by remember { mutableStateOf(false) }
    var strictUnlockCountdown by remember { mutableIntStateOf(-1) }

    LaunchedEffect(strictUnlockCountdown) {
        if (strictUnlockCountdown > 0) {
            delay(1000L)
            strictUnlockCountdown--
        }
    }

    val completedCount = history.count { it.completed }
    val totalFocusMinutes = history.sumOf { it.durationMinutes }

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
            title = "Focus Mode",
            subtitle = "Distraction-free sessions",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                MinimalCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        if (focusState.isActive) {
                            Text(
                                text = focusState.sessionLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = FocusModeService.formatTimer(focusState.remainingSeconds),
                                fontSize = 56.sp,
                                fontWeight = FontWeight.ExtraLight,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${distractingApps.size} distracting app(s) paused in LessPhone",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            OutlinedButton(
                                onClick = {
                                    if (!strictFocusMode || strictUnlockCountdown == 0) {
                                        strictUnlockCountdown = -1
                                        onStopSession()
                                    } else if (strictUnlockCountdown < 0) {
                                        strictUnlockCountdown = 5
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                val endText = when {
                                    !strictFocusMode -> "End Session"
                                    strictUnlockCountdown > 0 -> "Confirming... ${strictUnlockCountdown}s"
                                    strictUnlockCountdown == 0 -> "Tap again to End Session"
                                    else -> "End Session (Strict Mode)"
                                }
                                Text(endText, color = MaterialTheme.colorScheme.onBackground)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(25, 45, 60).forEach { mins ->
                                    MinimalChip(
                                        label = "${mins}m",
                                        selected = selectedMinutes == mins && customInput.isBlank(),
                                        onClick = {
                                            selectedMinutes = mins
                                            customInput = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customInput,
                                onValueChange = { input ->
                                    customInput = input.filter { it.isDigit() }.take(3)
                                    customInput.toIntOrNull()?.let { if (it in 1..240) selectedMinutes = it }
                                },
                                label = { Text("Custom minutes (1–240)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = sessionLabel,
                                onValueChange = { sessionLabel = it.take(30) },
                                label = { Text("Session label") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    val mins = customInput.toIntOrNull()?.coerceIn(1, 240) ?: selectedMinutes
                                    onStartSession(mins, sessionLabel.ifBlank { "Deep Focus" })
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Start Focus (${customInput.toIntOrNull() ?: selectedMinutes} min)")
                            }
                        }
                    }
                }
            }

            item {
                SectionLabel("Session Stats")
                MinimalCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("COMPLETED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$completedCount", fontSize = 26.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TOTAL FOCUS TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${totalFocusMinutes}m", fontSize = 26.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DISTRACTING APPS (${distractingApps.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (showAppPicker) "Hide" else "Manage",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.clickable { showAppPicker = !showAppPicker }
                    )
                }
                Text(
                    text = "Apps selected here are paused with a reminder when launched from LessPhone during an active session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showAppPicker) {
                items(allApps, key = { "focus_${it.packageName}" }) { app ->
                    val isSelected = app.packageName in distractingApps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDistracting(app.packageName) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isSelected) "PAUSED" else "Allow",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), thickness = 0.5.dp)
                }
            }

            if (history.isNotEmpty()) {
                item { SectionLabel("Recent Sessions") }
                items(history.take(10), key = { it.id }) { rec ->
                    val dateStr = remember(rec.startTimeMillis) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(rec.startTimeMillis))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rec.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                            Text(dateStr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${rec.durationMinutes}m · ${if (rec.completed) "Done" else "Ended"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), thickness = 0.5.dp)
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
    }
}

