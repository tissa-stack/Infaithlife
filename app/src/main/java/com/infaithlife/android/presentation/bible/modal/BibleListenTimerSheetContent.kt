package com.infaithlife.android.presentation.bible.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

/** Mutually exclusive timer choices shown in the listen player timer panel. */
enum class BibleTimerOption {
    OFF,
    /** Timer enabled (paired with [OFF] on the same row toggle). */
    ON,
    MIN_15,
    MIN_20,
    MIN_45,
    HOUR_1,
    CUSTOM,
    END_OF_CHAPTERS
}

/** Snapshot of the timer the user started; restores the timer sheet while that timer is still active. */
data class BibleActiveTimerSelection(
    val option: BibleTimerOption,
    val customMinutes: Int? = null,
    val endOfChaptersCount: Int? = null,
)

@Composable
fun BibleListenTimerSheetContent(
    selectedOption: BibleTimerOption,
    onOptionSelected: (BibleTimerOption) -> Unit,
    /** Used when [selectedOption] is [BibleTimerOption.END_OF_CHAPTERS]; 1 = "End of chapter", 2+ = "End of N chapters". */
    endOfChapterCount: Int,
    /** Upper bound: chapters remaining in the current book (including current). */
    endOfChapterCountMax: Int = 5,
    onEndOfChapterCountChange: (Int) -> Unit,
    /** Digits-only minutes when [BibleTimerOption.CUSTOM] is selected (validated on Start). */
    customMinutesText: String,
    onCustomMinutesTextChange: (String) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 25.dp)
            .padding(top = 8.dp, bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bible_timer_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = onSurface,
                fontSize = 18.sp
            )
            TextButton(onClick = onStart) {
                Text(
                    text = stringResource(R.string.bible_timer_start),
                    color = primary,
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TimerPresetPill(
                label = stringResource(R.string.bible_timer_15_min),
                selected = selectedOption == BibleTimerOption.MIN_15,
                primary = primary,
                onSurface = surface,
                isDark = isDark,
                onClick = { onOptionSelected(BibleTimerOption.MIN_15) },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            )
            TimerPresetPill(
                label = stringResource(R.string.bible_timer_20_min),
                selected = selectedOption == BibleTimerOption.MIN_20,
                primary = primary,
                onSurface = surface,
                isDark = isDark,
                onClick = { onOptionSelected(BibleTimerOption.MIN_20) },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            )
            TimerPresetPill(
                label = stringResource(R.string.bible_timer_45_min),
                selected = selectedOption == BibleTimerOption.MIN_45,
                primary = primary,
                onSurface = surface,
                isDark = isDark,
                onClick = { onOptionSelected(BibleTimerOption.MIN_45) },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            )
            TimerPresetPill(
                label = stringResource(R.string.bible_timer_1_hr),
                selected = selectedOption == BibleTimerOption.HOUR_1,
                primary = primary,
                onSurface = surface,
                isDark = isDark,
                onClick = { onOptionSelected(BibleTimerOption.HOUR_1) },
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TimerOutlinedRow(
                label = stringResource(R.string.bible_timer_custom_time),
                selected = selectedOption == BibleTimerOption.CUSTOM,
                primary = primary,
                onSurface = onSurface,
                surface = surface,
                isDark = isDark,
                onClick = { onOptionSelected(BibleTimerOption.CUSTOM) },
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = customMinutesText,
                onValueChange = { s ->
                    onCustomMinutesTextChange(s.filter { it.isDigit() }.take(4))
                },
                modifier = Modifier.widthIn(min = 72.dp, max = 100.dp),
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(R.string.bible_timer_custom_minutes_hint),
                        fontFamily = OnboardingInter,
                        fontSize = 12.sp,
                    )
                },
                enabled = selectedOption == BibleTimerOption.CUSTOM,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = primary.copy(alpha = 0.5f),
                ),
                shape = RoundedCornerShape(12.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        EndOfChaptersRow(
            selected = selectedOption == BibleTimerOption.END_OF_CHAPTERS,
            chapterCount = endOfChapterCount,
            chapterCountMax = endOfChapterCountMax.coerceAtLeast(1),
            primary = primary,
            onSurface = onSurface,
            surface = surface,
            isDark = isDark,
            onSelectRow = {
                onOptionSelected(BibleTimerOption.END_OF_CHAPTERS)
            },
            onMinus = {
                if (selectedOption == BibleTimerOption.END_OF_CHAPTERS) {
                    onEndOfChapterCountChange((endOfChapterCount - 1).coerceAtLeast(1))
                }
            },
            onPlus = {
                if (selectedOption != BibleTimerOption.END_OF_CHAPTERS) {
                    onOptionSelected(BibleTimerOption.END_OF_CHAPTERS)
                    onEndOfChapterCountChange(1)
                } else {
                    onEndOfChapterCountChange(
                        (endOfChapterCount + 1).coerceAtMost(endOfChapterCountMax.coerceAtLeast(1))
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        TimerOffOnRow(
            selectedOption = selectedOption,
            primary = primary,
            onSurface = onSurface,
            surface = surface,
            isDark = isDark,
            onOptionSelected = onOptionSelected
        )
    }
}

@Composable
private fun TimerOffOnRow(
    selectedOption: BibleTimerOption,
    primary: Color,
    onSurface: Color,
    surface: Color,
    isDark: Boolean,
    onOptionSelected: (BibleTimerOption) -> Unit
) {
    val label = if (selectedOption == BibleTimerOption.ON) {
        stringResource(R.string.bible_timer_on)
    } else {
        stringResource(R.string.bible_timer_off)
    }
    val selected = selectedOption == BibleTimerOption.OFF || selectedOption == BibleTimerOption.ON
    TimerOutlinedRow(
        label = label,
        selected = selected,
        primary = primary,
        onSurface = onSurface,
        surface = surface,
        isDark = isDark,
        onClick = {
            when (selectedOption) {
                BibleTimerOption.OFF -> onOptionSelected(BibleTimerOption.ON)
                BibleTimerOption.ON -> onOptionSelected(BibleTimerOption.OFF)
                else -> onOptionSelected(BibleTimerOption.ON)
            }
        }
    )
}

@Composable
private fun TimerPresetPill(
    label: String,
    selected: Boolean,
    primary: Color,
    onSurface: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (selected) Modifier.background(primary)
                else Modifier
                    .border(1.dp, primary, shape)
                    .background(if (isDark) Color.Transparent else onSurface)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TimerOutlinedRow(
    label: String,
    selected: Boolean,
    primary: Color,
    onSurface: Color,
    surface: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (selected) Modifier.background(primary)
                else Modifier
                    .border(1.dp, primary, shape)
                    .background(if (isDark) Color.Transparent else surface)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (selected) Color.White else onSurface,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun EndOfChaptersRow(
    selected: Boolean,
    chapterCount: Int,
    chapterCountMax: Int,
    primary: Color,
    onSurface: Color,
    surface: Color,
    isDark: Boolean,
    onSelectRow: () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val title = if (chapterCount <= 1) {
        stringResource(R.string.bible_timer_end_of_chapter)
    } else {
        stringResource(R.string.bible_timer_end_of_n_chapters, chapterCount)
    }
    val showSub = chapterCount >= 2

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (selected) Modifier.background(primary)
                else Modifier
                    .border(1.dp, primary, shape)
                    .background(if (isDark) Color.Transparent else surface)
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onSelectRow)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (selected) Color.White else onSurface,
                fontSize = 16.sp
            )
            if (showSub) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.bible_timer_includes_current_chapter),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = if (selected) Color.White.copy(alpha = 0.85f) else onSurface.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimerStepCircle(
                isMinus = true,
                enabled = selected && chapterCount > 1,
                primary = primary,
                onSurface = onSurface,
                selectedRow = selected,
                onClick = onMinus
            )
            TimerStepCircle(
                isMinus = false,
                enabled = selected && chapterCount < chapterCountMax,
                primary = primary,
                onSurface = onSurface,
                selectedRow = selected,
                onClick = onPlus
            )
        }
    }
}

@Composable
private fun TimerStepCircle(
    isMinus: Boolean,
    enabled: Boolean,
    primary: Color,
    onSurface: Color,
    selectedRow: Boolean,
    onClick: () -> Unit
) {
    val border = when {
        !enabled -> onSurface.copy(alpha = 0.25f)
        selectedRow -> Color.White.copy(alpha = 0.9f)
        else -> primary
    }
    val iconTint = when {
        !enabled -> onSurface.copy(alpha = 0.35f)
        selectedRow -> Color.White
        else -> primary
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(if (isMinus) R.drawable.ic_minus else R.drawable.ic_plus),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleListenTimerSheetContentPreview() {
    InFaithTheme(darkTheme = true) {
        BibleListenTimerSheetContent(
            selectedOption = BibleTimerOption.MIN_45,
            onOptionSelected = {},
            endOfChapterCount = 2,
            onEndOfChapterCountChange = {},
            customMinutesText = "30",
            onCustomMinutesTextChange = {},
            onStart = {}
        )
    }
}
