package com.infaithlife.android.presentation.bible.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay

/** At this width or wider, Old/New testament pills stack vertically with full labels. */
private val TestamentVerticalStackBreakpoint = 600.dp

@Composable
fun BibleVersionChip(
    value: String,
    onClick: () -> Unit,
    showBorder: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .widthIn(max = 140.dp)
            .clickable(onClick = onClick)
            .then(
                if (showBorder) Modifier.border(
                    1.dp,
                    primary.copy(alpha = 0.5f),
                    shape
                ) else Modifier
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_globe),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.Bold
            ),
            color = onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SearchCard(
    showBorder: Boolean,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (showBorder) Modifier.border(
                    1.dp,
                    primary.copy(alpha = 0.5f),
                    shape
                ) else Modifier
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.bible_home_search_hint),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).widthIn(min = 0.dp),
        )
    }
}

@Composable
fun TestamentToggle(
    oldSelected: Boolean,
    onOldSelected: () -> Unit,
    onNewSelected: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val oldLabel = stringResource(R.string.bible_old_testament)
        val newLabel = stringResource(R.string.bible_new_testament)
        val stackVertically = maxWidth >= TestamentVerticalStackBreakpoint
        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TestamentPill(
                    text = oldLabel,
                    selected = oldSelected,
                    onClick = onOldSelected,
                    modifier = Modifier.fillMaxWidth(),
                )
                TestamentPill(
                    text = newLabel,
                    selected = !oldSelected,
                    onClick = onNewSelected,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TestamentPill(
                    text = oldLabel,
                    selected = oldSelected,
                    onClick = onOldSelected,
                    modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                )
                TestamentPill(
                    text = newLabel,
                    selected = !oldSelected,
                    onClick = onNewSelected,
                    modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                )
            }
        }
    }
}

@Composable
private fun TestamentPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 5,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.background(primary, shape)
                else Modifier
                    .border(1.dp, onSurface.copy(alpha = 0.35f), shape)
                    .background(Color.Transparent, shape)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
            ),
            fontSize = 13.sp,
            color = if (selected) Color.White else onSurface,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = overflow,
            softWrap = true,
        )
    }
}

@Composable
fun BookCard(
    book: BibleBookUi,
    showBorder: Boolean,
    borderColor: Color,
    onClick: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.bible_book_label, book.index),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun ChapterCard(
    chapter: BibleChapterUi,
    bookTitle: String,
    showBorder: Boolean,
    borderColor: Color,
    onClick: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = bookTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.bible_chapter_label, chapter.index),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun VerseOverviewBody(
    bookTitle: String,
    chapter: Int,
    verses: List<VerseUi>,
    listenMode: Boolean,
    listenActiveVerseIndex: Int,
    showBorder: Boolean,
    borderColor: Color,
    selectedVerse: Int?,
    onVerseClick: (VerseUi) -> Unit,
    onListenClick: () -> Unit,
    /** When [isGuest] and listen is blocked, invoked instead of [onListenClick] (e.g. show login). */
    isGuest: Boolean = false,
    onGuestListenClick: () -> Unit = {},
    onChapterPrev: () -> Unit,
    onChapterNext: () -> Unit,
    chapterPrevEnabled: Boolean = true,
    chapterNextEnabled: Boolean = true,
    contentLoading: Boolean = false,
    contentError: String? = null,
    onRetryContent: (() -> Unit)? = null,
    /** Whether the current chapter has audio on the server. Disables the Listen button when false. */
    audioAvailable: Boolean = true,
    /**
     * When this chapter is already the active listen session and audio is playing, the Listen
     * control is disabled (use the player / mini-bar). Other chapters stay enabled.
     */
    listenDisabledWhilePlaying: Boolean = false,
    /** Fractional progress (0f–1f) within the currently active verse for the partial side bar. */
    activeVerseFraction: Float = 1f,
    /**
     * When true, side bar height matches [activeVerseFraction] directly (from API `start_ms`/`end_ms`).
     * When false, within-verse fill is estimated from line character counts (no timings fallback).
     */
    listenBarTracksApiTimings: Boolean = false,
    /**
     * Increment when opening the chapter from search (or similar) so the list scrolls to
     * [selectedVerse] once without re-scrolling on every verse tap.
     */
    scrollToVerseToken: Long = 0L,
    contentBottomPadding: Dp = 0.dp,
) {
    val isDark = isSystemInDarkTheme()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val selectionBarColor = if (isDark) Color.White else primary
    val density = LocalDensity.current
    // Height of the listen player bottom sheet in pixels — used to exclude the covered area
    // from the "active verse is visible" check so we don't falsely skip scrolling.
    val sheetHeightPx = remember(density) { with(density) { 260.dp.roundToPx() } }
    val safeListenIndex =
        if (verses.isEmpty()) 0 else listenActiveVerseIndex.coerceIn(0, verses.lastIndex)
    val listenInteractive =
        !contentLoading && contentError == null && verses.isNotEmpty() && audioAvailable &&
            !listenDisabledWhilePlaying
    val listenLooksEnabled = listenInteractive && !isGuest
    /** Guests always get the login prompt when tapping Listen, even when audio is unavailable. */
    val listenRowClickable = listenInteractive || isGuest
    val listenButtonInteraction = remember { MutableInteractionSource() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onChapterPrev,
                    enabled = chapterPrevEnabled,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back_arrow),
                        contentDescription = stringResource(R.string.bible_listen_chapter_prev_content_description),
                        tint = if (chapterPrevEnabled) primary else primary.copy(alpha = 0.38f),
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onChapterNext,
                    enabled = chapterNextEnabled,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right),
                        contentDescription = stringResource(R.string.bible_listen_chapter_next_content_description),
                        tint = if (chapterNextEnabled) primary else primary.copy(alpha = 0.38f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$bookTitle /",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.bible_chapter_label, chapter),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    color = onSurface,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .border(width = 0.5.dp, color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp))
                    .padding(horizontal=4.dp,vertical=6.dp)
                    .clickable(
                        enabled = listenRowClickable,
                        interactionSource = listenButtonInteraction,
                        indication = null,
                        onClick = {
                            if (isGuest) onGuestListenClick()
                            else onListenClick()
                        },
                    ),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bible_listen_label),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = if (listenLooksEnabled) onSurface else onSurface.copy(alpha = 0.38f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_headset),
                    contentDescription = null,
                    tint = if (listenLooksEnabled) Color.Unspecified else onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceVariant),
            border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                contentLoading -> {
                    BibleVersesShimmer(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = contentBottomPadding)
                    )
                }

                contentError != null -> {
                    NetworkErrorState(
                        onRetry = { onRetryContent?.invoke() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                verses.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.bible_verses_empty),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onSurface.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }

                else -> {
                    val verseListState = rememberLazyListState()
                    LaunchedEffect(scrollToVerseToken, selectedVerse, verses, contentLoading, listenMode) {
                        if (scrollToVerseToken == 0L) return@LaunchedEffect
                        if (listenMode) return@LaunchedEffect
                        if (contentLoading || verses.isEmpty()) return@LaunchedEffect
                        val target = selectedVerse ?: return@LaunchedEffect
                        val index = verses.indexOfFirst { it.number == target }
                        if (index >= 0) {
                            verseListState.animateScrollToItem(index)
                        }
                    }
                    LaunchedEffect(listenMode, safeListenIndex, verses.size, sheetHeightPx) {
                        if (listenMode && verses.isNotEmpty()) {
                            val visible = verseListState.layoutInfo.visibleItemsInfo
                            val viewportH = verseListState.layoutInfo.viewportSize.height
                            // Exclude the bottom area covered by the player bottom sheet so
                            // we scroll whenever the active verse is obscured by it.
                            val safeH = (viewportH - sheetHeightPx).coerceAtLeast(0)
                            val activeItem = visible.firstOrNull { it.index == safeListenIndex }
                            val isInSafeZone = activeItem != null
                                && activeItem.offset >= 0
                                && (activeItem.offset + activeItem.size) <= safeH
                            if (!isInSafeZone) {
                                // Scroll to one index before so the outgoing verse stays at the
                                // top and the new active verse slides in below it.
                                verseListState.animateScrollToItem(
                                    (safeListenIndex - 1).coerceAtLeast(0)
                                )
                            }
                        }
                    }
                    LazyColumn(
                        state = verseListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(
                            bottom = (if (listenMode) 260.dp else 0.dp) + contentBottomPadding
                        )
                    ) {
                        items(
                            count = verses.size,
                            key = { index -> verses[index].number }
                        ) { index ->
                            val verse = verses[index]
                            val isListenActive = listenMode && index == safeListenIndex
                            if (listenMode) {
                                VerseListenRow(
                                    verse = verse,
                                    isActive = isListenActive,
                                    activeFraction = if (isListenActive) activeVerseFraction else 1f,
                                    sideBarTracksApiTime = listenBarTracksApiTimings,
                                    selectionBarColor = selectionBarColor,
                                    dimmedTextAlpha = 0.45f
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onVerseClick(verse) },
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${verse.number}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = OnboardingInter,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selectedVerse == verse.number) primary else onSurface,
                                        modifier = Modifier.padding(top = 2.dp),
                                        fontSize = 10.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = verse.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = OnboardingPlayfairDisplay,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        lineHeight = 22.sp,
                                        fontSize = 15.sp,
                                        color = onSurface,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Start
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

@Composable
private fun VerseListenRow(
    verse: VerseUi,
    isActive: Boolean,
    selectionBarColor: Color,
    dimmedTextAlpha: Float,
    /** 0f–1f fraction of the verse that has been read; drives the partial side bar height. */
    activeFraction: Float = 1f,
    /** If true, [activeFraction] already reflects API verse timing — map it linearly to bar height. */
    sideBarTracksApiTime: Boolean = false,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val textColor = if (isActive) onSurface else onSurface.copy(alpha = dimmedTextAlpha)
    val verseNumColor = if (isActive) primary else onSurface.copy(alpha = dimmedTextAlpha)
    val barWidth = 5.dp

    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    // API timings: full-height strip beside the active verse only (no in-verse progress).
    // No timings: approximate with character-weighted partial fill.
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
        label = "verseFill"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxHeight()
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(barFillFraction.coerceIn(0f, 1f))
                        .width(barWidth)
                        .background(selectionBarColor, RoundedCornerShape(2.dp))
                        .align(Alignment.TopStart)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "${verse.number}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = verseNumColor,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = verse.text,
                onTextLayout = { textLayout = it },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                ),
                lineHeight = 22.sp,
                fontSize = 15.sp,
                color = textColor,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
fun VerseActionButton(
    text: String,
    iconRes: Int,
    showBorder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .height(92.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(
                width = if (showBorder) 1.dp else 0.5.dp,
                color = primary,
                shape = shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
