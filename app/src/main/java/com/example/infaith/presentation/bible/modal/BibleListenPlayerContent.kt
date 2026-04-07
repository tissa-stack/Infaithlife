package com.example.infaith.presentation.bible.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.bible.components.formatClockMs
import com.example.infaith.presentation.bible.components.formatRemainingShort
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.ui.theme.InFaithTheme

/**
 * Audio player chrome only. Wire [onPlayPause], [onSkipBack], [onSkipForward], and slider to your
 * player (ExoPlayer, Media3, etc.) when ready; [progress] and times are driven from UI state for now.
 */
@Composable
fun BibleListenPlayerContent(
    isDark: Boolean,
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
    onSaveClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    val trackIdle = if (isDark) onSurface.copy(alpha = 0.35f) else onSurface.copy(alpha = 0.25f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(25.dp))
        Slider(
            value = progress,
            onValueChange = { },
            enabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            colors = SliderDefaults.colors(
                thumbColor = primary,
                activeTrackColor = primary,
                inactiveTrackColor = trackIdle,
                disabledThumbColor = primary,
                disabledActiveTrackColor = primary,
                disabledInactiveTrackColor = trackIdle
            )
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
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onSurface,
                fontSize = 15.sp,
                textAlign = TextAlign.Start
            )
            Text(
                text = stringResource(R.string.bible_listen_time_remaining, formatRemainingShort(remainingMs)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = onSurface,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = formatClockMs(durationMs),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onSurface,
                fontSize = 15.sp,
                textAlign = TextAlign.End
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ListenAuxButton(
                text = stringResource(R.string.bible_listen_speed_label, 1.0f),
                iconRes = null,
                onClick = onSpeedClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            ListenAuxButton(
                text = stringResource(R.string.bible_listen_car_mode),
                iconRes = R.drawable.ic_car,
                onClick = onCarModeClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            ListenAuxButton(
                text = stringResource(R.string.bible_listen_timer),
                iconRes = R.drawable.ic_timer,
                onClick = onTimerClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            ListenAuxButton(
                text = stringResource(R.string.bible_action_save_prefixed),
                iconRes = R.drawable.ic_save,
                onClick = onSaveClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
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
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .border(
                width = 0.5.dp,
                color = primary,
                shape = shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            color = primary,
            fontSize = 15.sp,
            maxLines = 2,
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
