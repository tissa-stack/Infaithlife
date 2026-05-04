package com.infaithlife.android.presentation.bible.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.components.SleekSlider
import com.infaithlife.android.presentation.bible.components.VerseUi
import com.infaithlife.android.presentation.bible.components.formatClockMs
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme

/**
 * Full-screen “car ride” playback UI: large touch targets, scripture with active verse highlight,
 * and simplified transport controls. Opened from the listen player’s Car Mode action.
 */
@Composable
fun BibleCarModeScreen(
    bookTitle: String,
    chapter: Int,
    verses: List<VerseUi>,
    activeVerseIndex: Int,
    isPlaying: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onRewind30: () -> Unit,
    onSave: () -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    onSeek: (Float) -> Unit = {},
    /** 0f–1f fraction of the active verse read; drives the partial side bar height. */
    activeVerseFraction: Float = 1f,
    /** When true, side bar follows API verse timings linearly (see [activeVerseFraction]). */
    listenBarTracksApiTimings: Boolean = false,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    // Car mode: match focused player (near-black screen, charcoal verse card)
    val background = if (isDark) Color(0xFF000000) else MaterialTheme.colorScheme.background
    val verseCardColor = if (isDark) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surfaceVariant
    val controlsCardColor = if (isDark) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surfaceVariant
    val inactiveVerse = onSurface.copy(alpha = if (isDark) 0.45f else 0.5f)
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    val inactiveTrack = if (isDark) onSurface.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.25f)
    val playCircleBg = if (isDark) primary.copy(alpha = 0.28f) else primary.copy(alpha = 0.18f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(top = statusBarsTopPadding)
            .background(background)
    ) {
        val minSide = minOf(maxWidth, maxHeight)
        val verseListState = rememberLazyListState()
        // Inner list: 0 = reference line, 1..n = verses.
        val verseListHeaderItems = 1
        val columnVerticalPadding = 12.dp + 24.dp
        val fixedAboveVerseViewport = 56.dp + 20.dp
        val gapBeforeControls = 16.dp
        val contentMaxHeight = maxHeight - columnVerticalPadding
        val chromeBelowInsets = fixedAboveVerseViewport + gapBeforeControls
        val slack = (contentMaxHeight - chromeBelowInsets).coerceAtLeast(0.dp)
        val isLandscape = maxWidth > maxHeight
        val verseViewportHeight = carModeVerseViewportHeight(slack, isLandscape)

        LaunchedEffect(activeVerseIndex, verses.size) {
            if (verses.isEmpty()) return@LaunchedEffect
            val safeIndex = activeVerseIndex.coerceIn(0, verses.lastIndex)
            val activeItemIndex = verseListHeaderItems + safeIndex
            verseListState.animateScrollToItem(activeItemIndex, scrollOffset = 0)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 16.dp + contentBottomPadding,
            ),
        ) {
            item(key = "car_close") {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cross),
                        contentDescription = stringResource(R.string.bible_car_mode_close_content_description),
                        tint = onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            item(key = "car_close_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
            item(key = "car_verses") {
                LazyColumn(
                    state = verseListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(verseViewportHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .padding(5.dp)
                        .background(verseCardColor),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                ) {
                    item(key = "car_verse_ref") {
                        Text(
                            text = stringResource(R.string.bible_car_mode_reference, bookTitle, chapter),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                            color = inactiveVerse,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    itemsIndexed(
                        items = verses,
                        key = { index, verse -> verse.id.ifBlank { "car_verse_$index" } },
                    ) { index, verse ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        val isActive = index == activeVerseIndex
                        CarModeVerseLine(
                            verse = verse,
                            isActive = isActive,
                            activeFraction = if (isActive) activeVerseFraction else 1f,
                            sideBarTracksApiTime = listenBarTracksApiTimings,
                            activeColor = onSurface,
                            inactiveColor = inactiveVerse,
                        )
                    }
                }
            }
            item(key = "car_controls_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
            item(key = "car_controls") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val scale = carModeControlsScale(minSide)
                    val density = LocalDensity.current
                    val timerTextSize = with(density) { (32f * scale).dp.toSp() }
                    val carActionLabelSize = with(density) { (15f * scale).dp.toSp() }
                    val carRewindBadgeSize = with(density) { (14f * scale).dp.toSp() }
                    val playDiameter = (72f * scale).dp
                    val playIconSize = ((36f * scale).dp).coerceIn(28.dp, 52.dp)
                    val rewindIconSize = ((40f * scale).dp).coerceIn(32.dp, 56.dp)
                    val saveIconSize = ((20f * scale).dp).coerceIn(18.dp, 28.dp)
                    val actionRowMin = if (minSide < 400.dp) 56.dp else 76.dp
                    val actionRowHeight = ((88f * scale).dp).coerceIn(actionRowMin, 120.dp)
                    val trackH = ((4f * scale).dp).coerceIn(3.dp, 7.dp)
                    val thumbR = ((8f * scale).dp).coerceIn(6.dp, 14.dp)
                    val hPad = ((20f * scale).dp).coerceIn(16.dp, 28.dp)
                    val vPad = ((24f * scale).dp).coerceIn(18.dp, 32.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(controlsCardColor)
                            .padding(horizontal = hPad, vertical = vPad)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(playDiameter)
                                    .clip(CircleShape)
                                    .background(playCircleBg)
                                    .clickable(onClick = onPlayPause),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                    contentDescription = stringResource(R.string.bible_listen_play_pause_content_description),
                                    tint = primary,
                                    modifier = Modifier.size(playIconSize)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height((12f * scale).dp))

                        Text(
                            text = "-${formatClockMs(remainingMs)}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OnboardingInter),
                            color = onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = timerTextSize,
                            lineHeight = timerTextSize,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(modifier = Modifier.height((12f * scale).dp))

                        SleekSlider(
                            value = progress,
                            onValueChange = onSeek,
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = 0f..1f,
                            enabled = durationMs > 0L,
                            activeTrackColor = primary,
                            inactiveTrackColor = inactiveTrack,
                            trackHeight = trackH,
                            thumbRadius = thumbR
                        )

                        Spacer(modifier = Modifier.height((16f * scale).dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(actionRowHeight),
                            horizontalArrangement = Arrangement.spacedBy((10f * scale).dp.coerceIn(8.dp, 16.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 0.dp)
                                    .fillMaxHeight(),
                            ) {
                                CarModeActionCell(
                                    primary = primary,
                                    onClick = onRewind30,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_backward),
                                            contentDescription = stringResource(R.string.bible_car_mode_rewind_30_content_description),
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(rewindIconSize)
                                        )
                                        Text(
                                            text = "30",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                                            color = primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = carRewindBadgeSize,
                                            modifier = Modifier.padding(top = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight(0.72f)
                                    .background(onSurface.copy(alpha = 0.2f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 0.dp)
                                    .fillMaxHeight(),
                            ) {
                                CarModeActionCell(
                                    primary = primary,
                                    onClick = onSave,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_save),
                                        contentDescription = stringResource(R.string.bible_action_save_prefixed),
                                        tint = primary,
                                        modifier = Modifier.size(saveIconSize)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.bible_action_save_prefixed),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                                        color = primary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = carActionLabelSize,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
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
}

/** Uses the shorter screen edge so control size stays consistent when rotating (same as portrait). */
private fun carModeControlsScale(minSide: Dp): Float =
    (minSide.value / 360f).coerceIn(0.92f, 1.65f)

/** Target height for the scripture “window” (reference + verses scroll inside this). */
private val CarModeVerseViewportMax = 290.dp

private val CarModeVerseViewportMin = 140.dp

/**
 * Height of the scripture viewport. The main car-mode sheet scrolls as a whole when needed;
 * this stays a small window (~290dp portrait, shorter in landscape) with internal verse scrolling.
 */
private fun carModeVerseViewportHeight(slack: Dp, isLandscape: Boolean): Dp {
    val cap = if (isLandscape) 200.dp else CarModeVerseViewportMax
    val minH = if (isLandscape) 88.dp else CarModeVerseViewportMin
    val share = if (isLandscape) 0.32f else 0.5f
    return minOf(cap, maxOf(minH, (slack.value * share).dp))
}

@Composable
private fun CarModeVerseLine(
    verse: VerseUi,
    isActive: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    /** 0f–1f fraction of the verse read; the bar grows top-to-bottom as the verse plays. */
    activeFraction: Float = 1f,
    sideBarTracksApiTime: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val targetFill = remember(activeFraction, textLayout, sideBarTracksApiTime) {
        if (sideBarTracksApiTime) {
            return@remember 1f
        }
        val layout = textLayout ?: return@remember activeFraction
        val lineCount = layout.lineCount.coerceAtLeast(1)
        val totalH = layout.size.height.toFloat().coerceAtLeast(1f)

        val lineChars = (0 until lineCount).map { line ->
            (layout.getLineEnd(line) - layout.getLineStart(line)).toFloat().coerceAtLeast(1f)
        }
        val totalLineChars = lineChars.sum()

        var cumWeight = 0f
        var currentLine = lineCount - 1
        var lineFrac = 1f
        for (line in 0 until lineCount) {
            val weight = lineChars[line] / totalLineChars
            if (activeFraction <= cumWeight + weight) {
                currentLine = line
                lineFrac = ((activeFraction - cumWeight) / weight).coerceIn(0f, 1f)
                break
            }
            cumWeight += weight
        }

        val lineTop = if (currentLine == 0) 0f else layout.getLineBottom(currentLine - 1)
        val lineBottom = layout.getLineBottom(currentLine)
        val currentHeight = lineTop + (lineBottom - lineTop) * lineFrac
        (currentHeight / totalH).coerceIn(0f, 1f)
    }

    val barFillFraction by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = if (sideBarTracksApiTime) {
            snap()
        } else {
            tween(durationMillis = 220, easing = LinearEasing)
        },
        label = "carVerseFill"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(barFillFraction.coerceIn(0f, 1f))
                        .width(5.dp)
                        .background(activeColor, RoundedCornerShape(2.dp))
                        .align(Alignment.TopStart)
                )
            }
        }
        Text(
            text = "${verse.number} ${verse.text}",
            onTextLayout = { textLayout = it },
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = OnboardingPlayfairDisplay,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (isActive) activeColor else inactiveColor,
            fontSize = 17.sp,
            lineHeight = 26.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CarModeActionCell(
    primary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .border(1.5.dp, primary, shape)
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleCarModeScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        BibleCarModeScreen(
            bookTitle = "Job",
            chapter = 1,
            verses = listOf(
                VerseUi(id = "verse-1", number = 1, text = "There was a man in the land of Uz, whose name was Job."),
                VerseUi(id = "verse-2", number = 2, text = "And there were born unto him seven sons and three daughters."),
                VerseUi(id = "verse-3", number = 3, text = "And the Lord said unto Satan, Whence comest thou?")
            ),
            activeVerseIndex = 0,
            isPlaying = true,
            progress = 0.12f,
            positionMs = 80_000L,
            durationMs = 656_000L,
            onClose = {},
            onPlayPause = {},
            onRewind30 = {},
            onSave = {}
        )
    }
}
