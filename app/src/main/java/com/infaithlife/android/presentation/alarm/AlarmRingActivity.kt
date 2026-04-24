package com.infaithlife.android.presentation.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
 * Full-screen alarm UI shown on lock/sleep mode.
 */
@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    @Inject
    lateinit var alarmRingSessionStore: AlarmRingSessionStore
    private val sessionEndedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmRingService.ACTION_RING_SESSION_ENDED) {
                finish()
            }
        }
    }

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

        enableEdgeToEdge()

        val title = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TITLE).orEmpty()
        val messageType = intent.getStringExtra(AlarmReceiver.EXTRA_MESSAGE_TYPE).orEmpty()
        val repeat = intent.getStringExtra(AlarmReceiver.EXTRA_REPEAT_INTERVAL).orEmpty()
        val hour12 = intent.getIntExtra(AlarmReceiver.EXTRA_HOUR12, 12)
        val minute = intent.getIntExtra(AlarmReceiver.EXTRA_MINUTE, 0)
        val isAm = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_AM, true)
        val timeLabel = "${"%02d".format(hour12)}:${"%02d".format(minute)} ${if (isAm) "AM" else "PM"}"

        setContent {
            // Alarm screens always use the dark theme — they appear on the lock screen and need
            // high-contrast readability regardless of the user's system theme preference.
            InFaithTheme(darkTheme = true) {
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

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            sessionEndedReceiver,
            IntentFilter(AlarmRingService.ACTION_RING_SESSION_ENDED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStop() {
        runCatching { unregisterReceiver(sessionEndedReceiver) }
        super.onStop()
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
    val stopBg = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxHeight < 640.dp
            val topPad = if (compact) 52.dp else 72.dp
            val timeSize = if (compact) 62.sp else 78.sp
            val buttonHeight = if (compact) 52.dp else 58.dp
            val horizontalPad = if (maxWidth < 360.dp) 18.dp else 26.dp
            val bottomPad = if (compact) 28.dp else 40.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(topPad))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_alarm),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.alarm_ring_header),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = OnboardingInter),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = timeSize,
                    letterSpacing = (-1).sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_snooze),
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 16.sp else 18.sp,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = stopBg,
                        contentColor = Color.White.copy(alpha = 0.95f),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_dismiss),
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 16.sp else 18.sp,
                    )
                }
                Spacer(modifier = Modifier.height(bottomPad))
            }
        }
    }
}

@Preview(showBackground = true, name = "Alarm Ring Screen - Banner")
@Composable
private fun AlarmRingScreenBannerPreview() {
    InFaithTheme(darkTheme = true) {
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
    InFaithTheme(darkTheme = true) {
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
