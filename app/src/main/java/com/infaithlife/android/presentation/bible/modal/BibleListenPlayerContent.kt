package com.infaithlife.android.presentation.bible.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.components.SleekSlider
import com.infaithlife.android.presentation.bible.components.formatClockMs
import com.infaithlife.android.presentation.bible.components.formatRemainingShort
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

/**
 * Audio player chrome only. Wire [onPlayPause], [onSkipBack], [onSkipForward], and slider to your
 * player (ExoPlayer, Media3, etc.) when ready; [progress] and times are driven from UI state for now.
 */
@Composable
fun BibleListenPlayerContent(
    isDark: Boolean,
    playbackSpeed: Float,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onSpeedClick: () -> Unit,
    onCarModeClick: () -> Unit,
    onTimerClick: () -> Unit,
    onSaveClick: () -> Unit,
    timerRunning: Boolean = false,
    timerRemainingMs: Long? = null,
    onSeek: (Float) -> Unit = {},
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    val userTimerRemainingMs = timerRemainingMs?.coerceAtLeast(0L)
    val inactiveTrack = if (isDark) onSurface.copy(alpha = 0.45f) else Color.Black

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(vertical= 24.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        SleekSlider(
            value = progress,
            onValueChange = onSeek,
            modifier = Modifier.fillMaxWidth(),
            valueRange = 0f..1f,
            enabled = durationMs > 0L,
            activeTrackColor = primary,
            inactiveTrackColor = inactiveTrack,
            trackHeight = 3.dp,
            thumbRadius = 7.dp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatClockMs(positionMs),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onSurface,
                fontSize = 13.sp,
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (timerRunning) {
                    stringResource(R.string.bible_listen_time_remaining, formatRemainingShort(remainingMs))
                } else {
                    ""
                },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = onSurface,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatClockMs(durationMs),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onSurface,
                fontSize = 13.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onSkipBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_backward_15),
                    contentDescription = stringResource(R.string.bible_listen_skip_back_content_description),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(primary, CircleShape)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = stringResource(R.string.bible_listen_play_pause_content_description),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = onSkipForward) {
                Icon(
                    painter = painterResource(R.drawable.ic_forward_15),
                    contentDescription = stringResource(R.string.bible_listen_skip_forward_content_description),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        if (timerRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        append("Timer running")
                        userTimerRemainingMs?.let {
                            append("  ")
                            append(formatClockMs(it))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                    color = primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .fillMaxHeight(),
            ) {
                ListenAuxButton(
                    text = stringResource(R.string.bible_listen_speed_label, playbackSpeed),
                    iconRes = null,
                    onClick = onSpeedClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .fillMaxHeight(),
            ) {
                ListenAuxButton(
                    text = stringResource(R.string.bible_listen_car_mode),
                    iconRes = R.drawable.ic_car,
                    onClick = onCarModeClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .fillMaxHeight(),
            ) {
                ListenAuxButton(
                    text = stringResource(R.string.bible_listen_timer),
                    iconRes = R.drawable.ic_timer,
                    onClick = onTimerClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .fillMaxHeight(),
            ) {
                ListenAuxButton(
                    text = stringResource(R.string.bible_action_save_prefixed),
                    iconRes = R.drawable.ic_save,
                    onClick = onSaveClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ListenAuxButton(
    text: String,
    iconRes: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .border(
                width = 0.5.dp,
                color = primary,
                shape = shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            color = primary,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleListenPlayerContentPreview() {
    InFaithTheme {
        BibleListenPlayerContent(
            isDark = false,
            playbackSpeed = 1f,
            progress = 0.45f,
            positionMs = 300_000L,
            durationMs = 656_000L,
            isPlaying = true,
            onPlayPause = {},
            onSkipBack = {},
            onSkipForward = {},
            onSpeedClick = {},
            onCarModeClick = {},
            onTimerClick = {},
            onSaveClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleListenPlayerContentDarkPreview() {
    InFaithTheme(darkTheme = true) {
        BibleListenPlayerContent(
            isDark = true,
            playbackSpeed = 1f,
            progress = 0.45f,
            positionMs = 300_000L,
            durationMs = 656_000L,
            isPlaying = true,
            onPlayPause = {},
            onSkipBack = {},
            onSkipForward = {},
            onSpeedClick = {},
            onCarModeClick = {},
            onTimerClick = {},
            onSaveClick = {}
        )
    }
}
