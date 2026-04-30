package com.infaithlife.android.presentation.alarm

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun BlessedMomentsScreen(
    alarms: List<BlessedMomentAlarm>,
    onAlarmEnabledChange: (id: String, enabled: Boolean) -> Unit,
    onAddBlessedMoment: () -> Unit,
    onOpenJournal: () -> Unit,
    hasJournalEntries: Boolean,
    onAlarmClick: (BlessedMomentAlarm) -> Unit = {},
    listMutationLoading: Boolean = false,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val sortedAlarms = remember(alarms) { alarms.sortedBy { it.hour24() * 60 + it.minute } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp + contentBottomPadding),
        ) {
            item {
                Text(
                    text = stringResource(R.string.devotion_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 38.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.devotion_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = OnboardingInter,
                        fontSize = 15.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.devotion_alarms_header),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = OnboardingInter,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = stringResource(R.string.devotion_alarms_new),
                        color = primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFamily = OnboardingInter,
                        modifier = Modifier.clickable(onClick = onAddBlessedMoment),
                    )
                }
            }
            if (alarms.isEmpty()) {
                item { EmptyAddBlessedMomentCard(isDark = isDark, onClick = onAddBlessedMoment) }
            } else {
                items(sortedAlarms.take(3), key = { it.id }) { alarm ->
                    BlessedMomentAlarmCard(
                        alarm = alarm,
                        isDark = isDark,
                        primary = primary,
                        onBackground = onBackground,
                        onCardClick = { onAlarmClick(alarm) },
                        onEnabledChange = { onAlarmEnabledChange(alarm.id, it) },
                    )
                }
                if (sortedAlarms.size > 3) {
                    item {
                        Text(
                            text = stringResource(R.string.devotion_alarm_total, sortedAlarms.size),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                Text(
                    text = stringResource(R.string.devotion_journal_header),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = OnboardingInter,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            item { Spacer(modifier = Modifier.height(4.dp)) }
            item { JournalCard(isDark = isDark, onClick = onOpenJournal) }
            if (!hasJournalEntries) {
                item {
                    Text(
                        text = stringResource(R.string.prayer_journal_empty_tag),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (listMutationLoading) Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f)),
            ) {
            }
    }
}

@Composable
private fun EmptyAddBlessedMomentCard(
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val fill = if (isDark) primary.copy(alpha = 0.14f) else primary.copy(alpha = 0.09f)
    val dashAlpha = if (isDark) 0.42f else 0.28f
    val corner = 20.dp

    Card(
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = fill),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .clickable(onClick = onClick)
            .drawWithContent {
                drawContent()
                val strokeWidth = 1.dp.toPx()
                drawRoundRect(
                    color = primary.copy(alpha = dashAlpha),
                    cornerRadius = CornerRadius(corner.toPx(), corner.toPx()),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                            0f,
                        ),
                    ),
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.devotion_alarm_empty_inline),
                color = primary,
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                textAlign = TextAlign.Start,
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

@Composable
private fun JournalCard(
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val sub = MaterialTheme.colorScheme.onSurfaceVariant
    val tileBg = if (isDark) primary.copy(alpha = 0.20f) else primary.copy(alpha = 0.12f)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
    val borderColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
    } else {
        onSurface.copy(alpha = 0.10f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tileBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_book),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.devotion_journal_open),
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.devotion_journal_subtitle),
                    color = sub,
                    fontFamily = OnboardingInter,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = sub.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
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
            onAddBlessedMoment = {},
            onOpenJournal = {},
            hasJournalEntries = false,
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
            onAddBlessedMoment = {},
            onOpenJournal = {},
            hasJournalEntries = true,
        )
    }
}
