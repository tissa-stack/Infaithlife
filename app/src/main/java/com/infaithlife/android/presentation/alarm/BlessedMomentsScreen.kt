package com.infaithlife.android.presentation.alarm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun BlessedMomentsScreen(
    alarms: List<BlessedMomentAlarm>,
    onAlarmEnabledChange: (id: String, enabled: Boolean) -> Unit,
    onAddBlessedMoment: () -> Unit,
    onAlarmClick: (BlessedMomentAlarm) -> Unit = {},
    listMutationLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val cardShape = RoundedCornerShape(18.dp)
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
        if (alarms.isEmpty()) {
            Text(
                text = stringResource(R.string.blessed_moments_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onBackground,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.blessed_moments_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            EmptyAddBlessedMomentCard(
                isDark = isDark,
                primary = primary,
                onBackground = onBackground,
                cardShape = cardShape,
                onClick = onAddBlessedMoment
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .padding(end = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.blessed_moments_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = OnboardingPlayfairDisplay,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = onBackground,
                                fontSize = 20.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.blessed_moments_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                                color = onBackground.copy(alpha = if (isDark) 0.75f else 0.55f),
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = 1.dp,
                                    color = primary,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(onClick = onAddBlessedMoment),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = stringResource(R.string.blessed_moments_add_label),
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                items(alarms, key = { it.id }) { alarm ->
                    BlessedMomentAlarmCard(
                        alarm = alarm,
                        isDark = isDark,
                        primary = primary,
                        onBackground = onBackground,
                        onCardClick = { onAlarmClick(alarm) },
                        onEnabledChange = { on ->
                            onAlarmEnabledChange(alarm.id, on)
                        }
                    )
                }
            }
        }
        }
        if (listMutationLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrim),
                contentAlignment = Alignment.TopCenter,
            ) {
                BlessedMomentsListShimmer(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun BlessedMomentsListShimmer(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(22.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
            ShimmerBox(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        repeat(4) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun EmptyAddBlessedMomentCard(
    isDark: Boolean,
    primary: Color,
    onBackground: Color,
    cardShape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isDark) 0.dp else 0.6.dp,
            color = if (isDark) primary.copy(alpha = 0f) else onBackground.copy(alpha = 0.10f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clickable(onClick = onClick)
            .then(
                if (isDark) {
                    Modifier.drawWithContent {
                        drawContent()
                        val strokeWidth = 1.dp.toPx()
                        drawRoundRect(
                            color = primary.copy(alpha = 0.7f),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                                    0f
                                )
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        color = if (isDark) primary.copy(alpha = 0.25f) else primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = if (isDark) 0.dp else 0.6.dp,
                        color = if (isDark) primary.copy(alpha = 0f) else primary.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(painter = painterResource(R.drawable.ic_plus), contentDescription = null)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.blessed_moments_add_label),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = onBackground,
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun BlessedMomentAlarmCard(
    alarm: BlessedMomentAlarm,
    isDark: Boolean,
    primary: Color,
    onBackground: Color,
    onCardClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    val phase = alarm.timePhase()
    val gradient = when (phase) {
        BlessedAlarmTimePhase.Morning -> Brush.verticalGradient(
            colors = listOf(Color(0xFFFF8A00), Color(0xFFFFD54F))
        )
        BlessedAlarmTimePhase.Afternoon -> Brush.verticalGradient(
            colors = listOf(Color(0xFF1E88E5), Color(0xFF81D4FA))
        )
        BlessedAlarmTimePhase.Night -> Brush.verticalGradient(
            colors = listOf(Color(0xFF3D3D3D), Color(0xFF121212))
        )
    }
    val iconRes = when (phase) {
        BlessedAlarmTimePhase.Morning,
        BlessedAlarmTimePhase.Afternoon -> R.drawable.ic_sunshine
        BlessedAlarmTimePhase.Night -> R.drawable.ic_moon_sleep
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isDark) 0.dp else 0.5.dp,
            color = if (isDark) Color.Transparent else onBackground.copy(alpha = 0.08f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onCardClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(gradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alarm.displayTime(),
                        color = onBackground,
                        fontSize = 20.sp,
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = alarm.title,
                        color = onBackground.copy(alpha = if (isDark) 0.65f else 0.55f),
                        fontSize = 13.sp,
                        fontFamily = OnboardingInter
                    )
                }
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primary,
                    checkedTrackColor = primary.copy(alpha = 0.45f),
                    uncheckedThumbColor = primary,
                    uncheckedTrackColor = Color.Transparent,
                    uncheckedBorderColor = primary
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BlessedMomentsScreenEmptyLightPreview() {
    InFaithTheme(darkTheme = false) {
        BlessedMomentsScreen(
            alarms = emptyList(),
            onAlarmEnabledChange = { _, _ -> },
            onAddBlessedMoment = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BlessedMomentsScreenListDarkPreview() {
    InFaithTheme(darkTheme = true) {
        BlessedMomentsScreen(
            alarms = listOf(
                BlessedMomentAlarm(
                    hour12 = 11,
                    minute = 30,
                    isAm = true,
                    title = "alarm title"
                ),
                BlessedMomentAlarm(
                    hour12 = 12,
                    minute = 15,
                    isAm = false,
                    title = "alarm title"
                ),
                BlessedMomentAlarm(
                    hour12 = 7,
                    minute = 30,
                    isAm = false,
                    title = "alarm title"
                )
            ),
            onAlarmEnabledChange = { _, _ -> },
            onAddBlessedMoment = {}
        )
    }
}
