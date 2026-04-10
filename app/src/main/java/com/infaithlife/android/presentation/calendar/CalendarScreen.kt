package com.infaithlife.android.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val DemoYear = 2026
private val DemoMonth = Calendar.FEBRUARY
private val DemoEventDayCandidates = setOf(8, 11, 15, 18, 20, 22, 25, 29)

/** Title and description string resources for each demo event day (February). */
private val DemoEventResources: Map<Int, Pair<Int, Int>> = mapOf(
    8 to (R.string.calendar_event_feb_8_title to R.string.calendar_event_feb_8_description),
    11 to (R.string.calendar_event_feb_11_title to R.string.calendar_event_feb_11_description),
    15 to (R.string.calendar_event_feb_15_title to R.string.calendar_event_feb_15_description),
    18 to (R.string.calendar_event_feb_18_title to R.string.calendar_event_feb_18_description),
    20 to (R.string.calendar_event_feb_20_title to R.string.calendar_event_feb_20_description),
    22 to (R.string.calendar_event_feb_22_title to R.string.calendar_event_feb_22_description),
    25 to (R.string.calendar_event_feb_25_title to R.string.calendar_event_feb_25_description)
)

@Composable
fun CalendarScreen(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val isDark = isSystemInDarkTheme()

    var selectedEventDay by remember { mutableStateOf<Int?>(null) }

    val (weekRows, daysInMonth) = rememberMonthGrid(DemoYear, DemoMonth)
    val eventDays = DemoEventDayCandidates.filter { it <= daysInMonth }.toSet()
    val monthLabel = rememberMonthYearLabel(DemoYear, DemoMonth)
    val weekdayLabels = rememberWeekdayLabels()

    val cardShape = RoundedCornerShape(18.dp)
    val dashAlpha = if (isDark) 0.7f else 0.45f

    selectedEventDay?.let { day ->
        DemoEventResources[day]?.let { (titleRes, descRes) ->
            CalendarDateDetailsBottomSheet(
                visible = true,
                year = DemoYear,
                month = DemoMonth,
                dayOfMonth = day,
                titleRes = titleRes,
                descriptionRes = descRes,
                onDismiss = { selectedEventDay = null }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OnboardingPlayfairDisplay,
                fontWeight = FontWeight.SemiBold
            ),
            color = onBackground,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.calendar_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = onBackground.copy(alpha = if (isDark) 0.75f else 0.55f),
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            shape = cardShape,
            color = if (isDark) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min=380.dp)
                .drawWithContent {
                    drawContent()
                    val strokeWidth = 1.dp.toPx()
                    drawRoundRect(
                        color = primary.copy(alpha = dashAlpha),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { /* single month for now */ },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back_arrow),
                            contentDescription = stringResource(R.string.calendar_previous_month),
                            tint = primary
                        )
                    }
                    Spacer(modifier=Modifier.width(30.dp))
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier=Modifier.width(30.dp))
                    IconButton(
                        onClick = { /* single month for now */ },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_right),
                            contentDescription = stringResource(R.string.calendar_next_month),
                            tint = primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekdayLabels.forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                            color = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                weekRows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null) {
                                    val hasEvent = day in eventDays
                                    if (hasEvent) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(primary)
                                                .clickable { selectedEventDay = day },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = day.toString(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = OnboardingInter
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = OnboardingInter
                                            ),
                                            color = onBackground,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberMonthGrid(year: Int, month: Int): Pair<List<List<Int?>>, Int> {
    return remember(year, month) {
        buildMonthGrid(year, month)
    }
}

@Composable
private fun rememberMonthYearLabel(year: Int, month: Int): String {
    return remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }
}

@Composable
private fun rememberWeekdayLabels(): List<String> {
    return remember {
        val symbols = DateFormatSymbols.getInstance(Locale.getDefault())
        val short = symbols.shortWeekdays
        (Calendar.SUNDAY..Calendar.SATURDAY).map { short[it] }
    }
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
    for (d in 1..daysInMonth) {
        cells.add(d)
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells.chunked(7) to daysInMonth
}

@Preview(showBackground = true)
@Composable
private fun CalendarScreenLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CalendarScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CalendarScreenDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CalendarScreen()
        }
    }
}
