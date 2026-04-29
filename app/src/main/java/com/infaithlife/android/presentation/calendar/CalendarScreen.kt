package com.infaithlife.android.presentation.calendar

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.selectedDate != null && uiState.selectedDayItems.isNotEmpty()) {
        CalendarDateDetailsBottomSheet(
            visible = true,
            items = uiState.selectedDayItems,
            dateStr = uiState.selectedDate!!,
            onDismiss = viewModel::onDismissBottomSheet,
        )
    }

    CalendarContent(
        uiState = uiState,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onDaySelected = viewModel::onDaySelected,
        onRetry = viewModel::retryLoad,
        contentBottomPadding = contentBottomPadding,
        modifier = modifier,
    )
}

@Composable
private fun CalendarContent(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (Int) -> Unit,
    onRetry: () -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val isDark = isSystemInDarkTheme()

    val (weekRows, daysInMonth) = rememberMonthGrid(uiState.displayYear, uiState.displayMonth)
    val eventDates = remember(uiState.monthItems) {
        uiState.monthItems.mapNotNull { it.date }.toSet()
    }
    val monthLabel = rememberMonthYearLabel(uiState.displayYear, uiState.displayMonth)
    val weekdayLabels = rememberWeekdayLabels()

    val cardShape = RoundedCornerShape(18.dp)
    val dashAlpha = if (isDark) 0.7f else 0.45f

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val compactHeight = maxHeight < 560.dp
    val scroll = rememberScrollState()
    val horizontalPad = if (maxWidth < 360.dp) 16.dp else 20.dp
    val topGap = if (compactHeight) 14.dp else 24.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(
                start = horizontalPad,
                end = horizontalPad,
                top = 16.dp + statusBarsTopPadding,
                bottom = 16.dp + contentBottomPadding,
            )
    ) {
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OnboardingPlayfairDisplay,
                fontWeight = FontWeight.SemiBold,
            ),
            color = onBackground,
            fontSize = 20.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.calendar_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = onBackground.copy(alpha = if (isDark) 0.75f else 0.55f),
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.height(topGap))

        Surface(
            shape = cardShape,
            color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp)
                .drawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = primary.copy(alpha = dashAlpha),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f
                            ),
                        ),
                    )
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
            ) {
                // Month navigation header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back_arrow),
                            contentDescription = stringResource(R.string.calendar_previous_month),
                            tint = primary,
                        )
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 0.dp)
                            .padding(horizontal = 4.dp),
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_right),
                            contentDescription = stringResource(R.string.calendar_next_month),
                            tint = primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (compactHeight) 14.dp else 20.dp))

                // Weekday header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    weekdayLabels.forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                            color = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 24.dp))

                // Day grid — shimmer while loading, real grid otherwise
                if (uiState.isLoadingMonth && uiState.monthItems.isEmpty()) {
                    CalendarGridShimmer(weekRows = weekRows, isDark = isDark)
                } else if (uiState.monthError != null) {
                    NetworkErrorState(
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    CalendarDayGrid(
                        weekRows = weekRows,
                        daysInMonth = daysInMonth,
                        eventDates = eventDates,
                        displayYear = uiState.displayYear,
                        displayMonth = uiState.displayMonth,
                        selectedDate = uiState.selectedDate,
                        onDaySelected = onDaySelected,
                    )
                }
            }
        }
    }
    }
}

// ---------------------------------------------------------------------------
// Day grid
// ---------------------------------------------------------------------------

@Composable
private fun CalendarDayGrid(
    weekRows: List<List<Int?>>,
    daysInMonth: Int,
    eventDates: Set<String>,
    displayYear: Int,
    displayMonth: Int,
    selectedDate: String?,
    onDaySelected: (Int) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground

    weekRows.forEach { week ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            week.forEach { day ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day != null && day <= daysInMonth) {
                        val isoDate = CalendarViewModel.buildIsoDate(displayYear, displayMonth, day)
                        val hasEvent = isoDate in eventDates
                        val isSelected = isoDate == selectedDate

                        when {
                            hasEvent || isSelected -> {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) primary.copy(alpha = 0.85f) else primary)
                                        .clickable { onDaySelected(day) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = OnboardingInter,
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = day.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = OnboardingInter,
                                    ),
                                    color = onBackground,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shimmer grid
// ---------------------------------------------------------------------------

@Composable
private fun CalendarGridShimmer(weekRows: List<List<Int?>>, isDark: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "calendarShimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    val shimmerColor = if (isDark) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 0.5f)

    weekRows.forEach { week ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            week.forEach { day ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day != null) {
                        ShimmerBox(
                            color = shimmerColor,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerBox(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color),
    )
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

@Composable
private fun rememberMonthGrid(year: Int, month: Int): Pair<List<List<Int?>>, Int> =
    remember(year, month) { buildMonthGrid(year, month) }

@Composable
private fun rememberMonthYearLabel(year: Int, month: Int): String =
    remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

@Composable
private fun rememberWeekdayLabels(): List<String> =
    remember {
        val symbols = DateFormatSymbols.getInstance(Locale.getDefault())
        val short = symbols.shortWeekdays
        (Calendar.SUNDAY..Calendar.SATURDAY).map { short[it] }
    }

private fun buildMonthGrid(year: Int, month: Int): Pair<List<List<Int?>>, Int> {
    val cal = Calendar.getInstance().apply {
        set(year, month, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val firstDow = cal.get(Calendar.DAY_OF_WEEK)
    val startOffset = (firstDow - Calendar.SUNDAY + 7) % 7
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = mutableListOf<Int?>()
    repeat(startOffset) { cells.add(null) }
    for (d in 1..daysInMonth) cells.add(d)
    while (cells.size % 7 != 0) cells.add(null)
    return cells.chunked(7) to daysInMonth
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

@Preview(showBackground = true)
@Composable
private fun CalendarContentLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CalendarContent(
                uiState = CalendarUiState(displayYear = 2026, displayMonth = 1),
                onPreviousMonth = {},
                onNextMonth = {},
                onDaySelected = {},
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CalendarContentShimmerPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CalendarContent(
                uiState = CalendarUiState(
                    displayYear = 2026,
                    displayMonth = 1,
                    isLoadingMonth = true,
                ),
                onPreviousMonth = {},
                onNextMonth = {},
                onDaySelected = {},
                onRetry = {},
            )
        }
    }
}
