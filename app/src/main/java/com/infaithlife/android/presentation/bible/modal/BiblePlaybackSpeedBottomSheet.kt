package com.infaithlife.android.presentation.bible.modal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.components.SleekSlider
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme
import kotlin.math.abs

private val SpeedRange = 0.5f..2f
private const val SpeedStep = 0.05f
private val PresetSpeeds = listOf(0.7f, 1f, 1.2f, 1.5f, 1.7f, 2f)

private fun Float.matchesPreset(other: Float): Boolean = abs(this - other) < 0.021f

@Composable
fun BiblePlaybackSpeedSheetContent(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val clamped = speed.coerceIn(SpeedRange.start, SpeedRange.endInclusive)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 25.dp, vertical = 40.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bible_speed_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = onSurface,
                fontSize = 18.sp
            )
            Text(
                text = "%.2f".format(clamped),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onSurface,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpeedStepButton(
                isMinus = true,
                onClick = {
                    onSpeedChange((clamped - SpeedStep).coerceIn(SpeedRange))
                }
            )
            SleekSlider(
                value = clamped,
                onValueChange = { v -> onSpeedChange(v.coerceIn(SpeedRange)) },
                modifier = Modifier.weight(1f),
                valueRange = SpeedRange,
                enabled = true,
                activeTrackColor = primary,
                inactiveTrackColor = if (isDark) onSurface.copy(alpha = 0.45f) else Color.Black,
                snapStep = SpeedStep,
                trackHeight = 3.dp,
                thumbRadius = 7.dp
            )

            SpeedStepButton(
                isMinus = false,
                onClick = {
                    onSpeedChange((clamped + SpeedStep).coerceIn(SpeedRange))
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            PresetSpeeds.forEach { preset ->
                SpeedPresetColumn(
                    preset = preset,
                    selected = clamped.matchesPreset(preset),
                    onClick = { onSpeedChange(preset) }
                )
            }
        }
    }
}

@Composable
private fun SpeedStepButton(
    isMinus: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, primary, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(if (isMinus) R.drawable.ic_minus else R.drawable.ic_plus),
            contentDescription = null,
        )
    }
}

@Composable
private fun SpeedPresetColumn(
    preset: Float,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val text = "%.1f".format(preset)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(40.dp)
                .then(
                    if (selected) Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(primary)
                    else Modifier
                        .border(
                            width = 1.dp,
                            color = if (isDark) onSurface.copy(alpha = 0.85f) else primary.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isDark) Color.Transparent else MaterialTheme.colorScheme.surface
                        )
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = if (selected) Color.White else onSurface,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (preset == 1f && selected) {
                stringResource(R.string.bible_speed_default)
            } else {
                ""
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
            color = onSurface.copy(alpha = 0.9f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(56.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BiblePlaybackSpeedSheetContentLightPreview() {
    InFaithTheme(darkTheme = false) {
        BiblePlaybackSpeedSheetContent(
            speed = 1f,
            onSpeedChange = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BiblePlaybackSpeedSheetContentDarkPreview() {
    InFaithTheme(darkTheme = true) {
        BiblePlaybackSpeedSheetContent(
            speed = 1.2f,
            onSpeedChange = {}
        )
    }
}
