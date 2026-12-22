package com.lessphone.launcher.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lessphone.launcher.data.model.AppThemeMode
import com.lessphone.launcher.data.model.TypographyStyle
import com.lessphone.launcher.ui.theme.LessPhoneTheme
import kotlinx.coroutines.delay

class LimitWarningActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL) ?: "This app"
        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val reasonTitle = intent.getStringExtra(EXTRA_REASON_TITLE) ?: "Pause for a moment"
        val reasonBody = intent.getStringExtra(EXTRA_REASON_BODY)
            ?: "You set a boundary for $appLabel."
        val allowBypass = intent.getBooleanExtra(EXTRA_ALLOW_BYPASS, true)
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 0).coerceAtLeast(0)

        setContent {
            var remaining by remember { mutableIntStateOf(delaySeconds) }
            LaunchedEffect(delaySeconds) {
                while (remaining > 0) {
                    delay(1000L)
                    remaining--
                }
            }

            LessPhoneTheme(AppThemeMode.DARK, TypographyStyle.SANS, 1.0f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = reasonTitle,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = reasonBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                    if (delaySeconds > 0) {
                        Spacer(modifier = Modifier.height(28.dp))
                        val progress = 1f - (remaining.toFloat() / delaySeconds.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = MaterialTheme.colorScheme.onBackground,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(40.dp))
                    Button(
                        onClick = { finish() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Text("Return to LessPhone", fontWeight = FontWeight.Medium)
                    }
                    if (allowBypass && packageName.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val canOpen = remaining == 0
                        OutlinedButton(
                            onClick = {
                                packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    startActivity(launch)
                                }
                                finish()
                            },
                            enabled = canOpen,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (canOpen) "Open $appLabel anyway" else "Wait ${remaining}s to open $appLabel",
                                color = if (canOpen) Color(0xFFB3B3B3) else Color(0xFF555555)
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_APP_LABEL = "extra_app_label"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_REASON_TITLE = "extra_reason_title"
        const val EXTRA_REASON_BODY = "extra_reason_body"
        const val EXTRA_ALLOW_BYPASS = "extra_allow_bypass"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"
    }
}
