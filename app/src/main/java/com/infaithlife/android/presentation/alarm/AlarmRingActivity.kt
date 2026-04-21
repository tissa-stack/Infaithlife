package com.infaithlife.android.presentation.alarm

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.data.alarm.AlarmReceiver
import com.infaithlife.android.data.alarm.AlarmRingSessionStore
import com.infaithlife.android.data.alarm.AlarmRingService
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Themed alarm UI: compact banner at the top when the device is unlocked in use;
 * full-screen when the keyguard is showing (typical wake-from-sleep alarm).
 */
@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    @Inject
    lateinit var alarmRingSessionStore: AlarmRingSessionStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }

        val keyguard = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        val locked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            keyguard.isDeviceLocked
        } else {
            @Suppress("DEPRECATION")
            keyguard.isKeyguardLocked
        }

        if (!locked) {
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
            window.setGravity(Gravity.TOP)
        }

        enableEdgeToEdge()

        val title = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TITLE).orEmpty()
        val messageType = intent.getStringExtra(AlarmReceiver.EXTRA_MESSAGE_TYPE).orEmpty()
        val repeat = intent.getStringExtra(AlarmReceiver.EXTRA_REPEAT_INTERVAL).orEmpty()
        val hour12 = intent.getIntExtra(AlarmReceiver.EXTRA_HOUR12, 12)
        val minute = intent.getIntExtra(AlarmReceiver.EXTRA_MINUTE, 0)
        val isAm = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_AM, true)
        val timeLabel = "${"%02d".format(hour12)}:${"%02d".format(minute)} ${if (isAm) "AM" else "PM"}"

        setContent {
            InFaithTheme {
                AlarmRingScreen(
                    title = title.ifBlank { stringResource(R.string.blessed_moments_title) },
                    timeLabel = timeLabel,
                    messageType = messageType.ifBlank { stringResource(R.string.blessed_moments_option_message_value) },
                    repeatInterval = repeat.ifBlank { stringResource(R.string.blessed_moments_repeat_5) },
                    onDismiss = { sendStopAndFinish() },
                    onSnooze = { sendSnoozeAndFinish() },
                    fullScreen = locked,
                )
            }
        }
    }

    private fun sendStopAndFinish() {
        // Clear before MainActivity resumes underneath; otherwise peekSnapshot() relaunches this activity.
        alarmRingSessionStore.clear()
        startService(
            Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_STOP
                putExtras(intent.extras ?: Bundle())
            },
        )
        finish()
    }

    private fun sendSnoozeAndFinish() {
        alarmRingSessionStore.clear()
        startService(
            Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_SNOOZE
                putExtras(intent.extras ?: Bundle())
            },
        )
        finish()
    }
}

@Composable
private fun AlarmRingScreen(
    title: String,
    timeLabel: String,
    messageType: String,
    repeatInterval: String,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    fullScreen: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (fullScreen) Modifier
                else Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp),
            ),
        color = if (fullScreen) MaterialTheme.colorScheme.background else surface,
        tonalElevation = if (fullScreen) 0.dp else 6.dp,
        shadowElevation = if (fullScreen) 0.dp else 4.dp,
        shape = if (fullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (fullScreen) 28.dp else 16.dp),
        ) {
            Text(
                text = stringResource(R.string.alarm_ring_header),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                color = primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                color = onBg,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = onBg.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.alarm_ring_message_type, messageType),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = onBg.copy(alpha = 0.9f),
            )
            Text(
                text = stringResource(R.string.alarm_ring_repeat_interval, repeatInterval),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = onBg.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, primary),
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_snooze),
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White),
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_dismiss),
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Alarm Ring Screen - Banner")
@Composable
private fun AlarmRingScreenBannerPreview() {
    InFaithTheme {
        AlarmRingScreen(
            title = "Morning Prayer",
            timeLabel = "06:30 AM",
            messageType = "Message",
            repeatInterval = "5 minutes",
            onDismiss = {},
            onSnooze = {},
            fullScreen = false
        )
    }
}

@Preview(showBackground = true, name = "Alarm Ring Screen - Full Screen")
@Composable
private fun AlarmRingScreenFullScreenPreview() {
    InFaithTheme {
        AlarmRingScreen(
            title = "Morning Prayer",
            timeLabel = "06:30 AM",
            messageType = "Message",
            repeatInterval = "5 minutes",
            onDismiss = {},
            onSnooze = {},
            fullScreen = true
        )
    }
}
