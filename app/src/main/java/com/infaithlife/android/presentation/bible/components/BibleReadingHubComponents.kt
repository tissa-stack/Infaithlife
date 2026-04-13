package com.infaithlife.android.presentation.bible.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay

@Composable
fun BibleVersionChip(
    value: String,
    onClick: () -> Unit,
    showBorder: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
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
            color = onSurface
        )
    }
}

@Composable
fun SearchCard(showBorder: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
            color = onSurface
        )
    }
}

@Composable
fun TestamentToggle(
    oldSelected: Boolean,
    onOldSelected: () -> Unit,
    onNewSelected: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        TestamentPill(
            text = stringResource(R.string.bible_old_testament),
            selected = oldSelected,
            onClick = onOldSelected
        )
        Spacer(modifier = Modifier.width(16.dp))
        TestamentPill(
            text = stringResource(R.string.bible_new_testament),
            selected = !oldSelected,
            onClick = onNewSelected
        )
    }
}

@Composable
private fun TestamentPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.background(primary, shape)
                else Modifier
                    .border(1.dp, onSurface.copy(alpha = 0.35f), shape)
                    .background(Color.Transparent, shape)
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            fontSize = 13.sp,
            color = if (selected) Color.White else onSurface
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
            Column(modifier = Modifier.weight(1f)) {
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
                        fontSize = 11.sp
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
                    color = onSurface
                )
            }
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
            Column(modifier = Modifier.weight(1f)) {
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
                        fontSize = 11.sp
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
                    color = onSurface
                )
            }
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
    onChapterPrev: () -> Unit,
    onChapterNext: () -> Unit,
    contentLoading: Boolean = false,
    contentError: String? = null,
    onRetryContent: (() -> Unit)? = null,
) {
    val isDark = isSystemInDarkTheme()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val selectionBarColor = if (isDark) Color.White else primary
    val safeListenIndex =
        if (verses.isEmpty()) 0 else listenActiveVerseIndex.coerceIn(0, verses.lastIndex)
    val listenAvailable =
        !contentLoading && contentError == null && verses.isNotEmpty()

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
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back_arrow),
                        contentDescription = stringResource(R.string.bible_listen_chapter_prev_content_description),
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onChapterNext,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right),
                        contentDescription = stringResource(R.string.bible_listen_chapter_next_content_description),
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = stringResource(R.string.bible_chapter_label, chapter),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    color = onSurface,
                    fontSize = 14.sp
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        enabled = listenAvailable,
                        onClick = onListenClick,
                    ),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bible_listen_label),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = if (listenAvailable) onSurface else onSurface.copy(alpha = 0.38f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_headset),
                    contentDescription = null,
                    tint = if (listenAvailable) Color.Unspecified else onSurface.copy(alpha = 0.38f),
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
                    BibleVersesShimmer(modifier = Modifier.fillMaxSize())
                }

                contentError != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = contentError,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (onRetryContent != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetryContent,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.bible_versions_retry),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = OnboardingInter,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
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
                    LaunchedEffect(listenMode, safeListenIndex, verses.size) {
                        if (listenMode && verses.isNotEmpty()) {
                            verseListState.animateScrollToItem(safeListenIndex)
                        }
                    }
                    LazyColumn(
                        state = verseListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(
                            bottom = if (listenMode) 260.dp else 0.dp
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
    dimmedTextAlpha: Float
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val textColor = if (isActive) onSurface else onSurface.copy(alpha = dimmedTextAlpha)
    val verseNumColor = if (isActive) primary else onSurface.copy(alpha = dimmedTextAlpha)
    val barWidth = 5.dp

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
                        .fillMaxHeight()
                        .width(barWidth)
                        .background(selectionBarColor, RoundedCornerShape(2.dp))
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
            .heightIn(74.dp)
            .clickable(onClick = onClick)
            .border(
                width = if (showBorder) 1.dp else 0.5.dp,
                color = primary,
                shape = shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 10.dp, vertical = 12.dp),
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
            fontSize = 15.sp,
            color = primary
        )
    }
}
