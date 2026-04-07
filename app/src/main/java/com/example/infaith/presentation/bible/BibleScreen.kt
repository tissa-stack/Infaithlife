package com.example.infaith.presentation.bible

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.presentation.onboarding.OnboardingPlayfairDisplay
import com.example.infaith.ui.theme.InFaithTheme

private enum class BibleUiMode {
    BOOKS, CHAPTERS, VERSE_OVERVIEW
}

private data class BibleBookUi(val index: Int, val title: String)
private data class BibleChapterUi(val index: Int)
private data class VerseUi(val number: Int, val text: String)

private fun formatClockMs(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}

private fun formatRemainingShort(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BibleScreen(
    selectedBibleShortName: String,
    onBack: () -> Unit,
    onOpenSelectBible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val outline = primary.copy(alpha = 0.45f)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var oldTestamentSelected by rememberSaveable { mutableStateOf(true) }
    var uiMode by rememberSaveable { mutableStateOf(BibleUiMode.BOOKS) }
    var selectedBook by remember { mutableStateOf<BibleBookUi?>(null) }
    var selectedChapter by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedVerse by rememberSaveable { mutableStateOf<Int?>(null) }
    var showVerseActions by rememberSaveable { mutableStateOf(false) }

    var listenMode by rememberSaveable { mutableStateOf(false) }
    var showListenPlayer by rememberSaveable { mutableStateOf(false) }
    /** Index into [verses] for the verse currently being read in listen mode (UI + mock progress). */
    var listenActiveVerseIndex by rememberSaveable { mutableStateOf(0) }
    var listenIsPlaying by rememberSaveable { mutableStateOf(true) }

    val books = remember {
        listOf(
            BibleBookUi(1, "Job"),
            BibleBookUi(2, "Psalms"),
            BibleBookUi(3, "Proverbs"),
            BibleBookUi(4, "Ecclesiastes"),
            BibleBookUi(5, "Song of Solomon")
        )
    }
    val chapters = remember { (1..7).map { BibleChapterUi(it) } }
    val verses = remember {
        listOf(
            VerseUi(
                1,
                "There was a man in the land of Uz, whose name was Job; and that man was perfect and upright, and one that feared God, and eschewed evil."
            ),
            VerseUi(2, "And there were born unto him seven sons and three daughters."),
            VerseUi(
                3,
                "And the Lord said unto Satan, Whence comest thou? Then Satan answered the Lord, and said, From going to and fro in the earth, and from walking up and down in it."
            ),
            VerseUi(
                4,
                "Hast not thou made an hedge about him, and about his house, and about all that he hath on every side? Thou hast blessed the work of his hands, and his substance is increased in the land."
            ),
            VerseUi(
                5,
                "For Job said, It may be that my sons have sinned, and cursed God in their hearts. Thus did Job continually."
            ),
            VerseUi(
                6,
                "And the Lord said unto Satan, Behold, all that he hath in thy power; only upon himself put not forth thine hand."
            )
        )
    }

    val verseCount = verses.size
    val listenIndexClamped =
        if (verseCount == 0) 0 else listenActiveVerseIndex.coerceIn(0, verseCount - 1)

    /** Mock total duration for the chapter audio; replace with player duration when integrated. */
    val listenDurationMs = 656_000L
    val listenPositionMs = if (verseCount == 0) {
        0L
    } else {
        (listenDurationMs * (listenIndexClamped + 1) / verseCount).coerceAtMost(listenDurationMs)
    }
    val listenProgress = if (verseCount == 0) {
        0f
    } else {
        listenPositionMs.toFloat() / listenDurationMs.toFloat()
    }

    LaunchedEffect(showListenPlayer, listenMode, listenIsPlaying, listenActiveVerseIndex) {
        if (!showListenPlayer || !listenMode || !listenIsPlaying) return@LaunchedEffect
        if (verseCount == 0) return@LaunchedEffect
        if (listenIndexClamped >= verseCount - 1) return@LaunchedEffect
        delay(3_200)
        listenActiveVerseIndex = (listenActiveVerseIndex + 1).coerceAtMost(verseCount - 1)
    }

    fun onBackPressed() {
        if (showListenPlayer) {
            showListenPlayer = false
            listenMode = false
            listenIsPlaying = false
            listenActiveVerseIndex = 0
            return
        }
        when (uiMode) {
            BibleUiMode.VERSE_OVERVIEW -> {
                uiMode = BibleUiMode.CHAPTERS
                selectedVerse = null
                showVerseActions = false
                listenMode = false
                showListenPlayer = false
                listenIsPlaying = false
                listenActiveVerseIndex = 0
            }

            BibleUiMode.CHAPTERS -> {
                uiMode = BibleUiMode.BOOKS
                selectedChapter = null
                selectedVerse = null
                showVerseActions = false
                selectedBook = null
            }

            BibleUiMode.BOOKS -> onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onBackPressed() }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.bible_back_content_description),
                        tint = onBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.bible_home_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.SemiBold
                        ),
                        fontSize = 20.sp,
                        color = onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.bible_home_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        fontSize = 13.sp,
                        color = onBackground
                    )
                }
            }
            BibleVersionChip(
                value = selectedBibleShortName,
                onClick = onOpenSelectBible,
                showBorder = !isDark
            )
        }

        if (uiMode == BibleUiMode.BOOKS) {
            Spacer(modifier = Modifier.height(16.dp))
            SearchCard(showBorder = !isDark)
            Spacer(modifier = Modifier.height(20.dp))
            TestamentToggle(
                oldTestamentSelected,
                onOldSelected = { oldTestamentSelected = true },
                onNewSelected = { oldTestamentSelected = false }
            )
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        when (uiMode) {
            BibleUiMode.BOOKS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(books, key = { it.index }) { book ->
                        BookCard(
                            book = book,
                            showBorder = !isDark,
                            borderColor = outline,
                            onClick = {
                                selectedBook = book
                                uiMode = BibleUiMode.CHAPTERS
                            }
                        )
                    }
                }
            }

            BibleUiMode.CHAPTERS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(chapters, key = { it.index }) { chapter ->
                        ChapterCard(
                            chapter = chapter,
                            bookTitle = selectedBook?.title ?: "Job",
                            showBorder = !isDark,
                            borderColor = outline,
                            onClick = {
                                selectedChapter = chapter.index
                                selectedVerse = null
                                showVerseActions = false
                                listenMode = false
                                showListenPlayer = false
                                listenActiveVerseIndex = 0
                                listenIsPlaying = false
                                uiMode = BibleUiMode.VERSE_OVERVIEW
                            }
                        )
                    }
                }
            }

            BibleUiMode.VERSE_OVERVIEW -> {
                VerseOverviewBody(
                    bookTitle = selectedBook?.title ?: "Job",
                    chapter = selectedChapter ?: 1,
                    verses = verses,
                    listenMode = listenMode,
                    listenActiveVerseIndex = listenActiveVerseIndex,
                    showBorder = !isDark,
                    borderColor = outline,
                    selectedVerse = selectedVerse,
                    onVerseClick = { verse ->
                        if (listenMode) return@VerseOverviewBody
                        selectedVerse = verse.number
                        showVerseActions = true
                    },
                    onListenClick = {
                        showVerseActions = false
                        listenMode = true
                        showListenPlayer = true
                        listenActiveVerseIndex = 0
                        listenIsPlaying = true
                    },
                    onChapterPrev = { },
                    onChapterNext = { }
                )
            }
        }
    }

    if (showVerseActions && uiMode == BibleUiMode.VERSE_OVERVIEW) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVerseActions = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BibleBottomSheetDragHandle() },
            shape = RoundedCornerShape(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 37.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VerseActionButton(
                    text = stringResource(R.string.bible_action_save_prefixed),
                    iconRes = R.drawable.ic_book,
                    showBorder = !isDark,
                    onClick = { showVerseActions = false },
                    modifier = Modifier.weight(1f)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_copy),
                    iconRes = R.drawable.ic_copy,
                    showBorder = !isDark,
                    onClick = {
                        val verse = verses.firstOrNull { it.number == selectedVerse }
                        if (verse == null) return@VerseActionButton
                        clipboard.setText(AnnotatedString("${verse.number}. ${verse.text}"))
                        showVerseActions = false
                    },
                    modifier = Modifier.weight(1f)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_share),
                    iconRes = R.drawable.ic_share,
                    showBorder = !isDark,
                    onClick = {
                        val verse = verses.firstOrNull { it.number == selectedVerse }
                        if (verse == null) return@VerseActionButton
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${verse.number}. ${verse.text}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                        showVerseActions = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showListenPlayer && uiMode == BibleUiMode.VERSE_OVERVIEW) {
        val listenSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showListenPlayer = false
                listenMode = false
                listenIsPlaying = false
                listenActiveVerseIndex = 0
            },
            sheetState = listenSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BibleBottomSheetDragHandle() },
            shape = RoundedCornerShape(0.dp)
        ) {
            BibleListenPlayerContent(
                isDark = isDark,
                progress = listenProgress,
                positionMs = listenPositionMs,
                durationMs = listenDurationMs,
                isPlaying = listenIsPlaying,
                onPlayPause = { listenIsPlaying = !listenIsPlaying },
                onSkipBack = {
                    listenActiveVerseIndex = (listenActiveVerseIndex - 1).coerceAtLeast(0)
                },
                onSkipForward = {
                    val last = (verseCount - 1).coerceAtLeast(0)
                    listenActiveVerseIndex = (listenActiveVerseIndex + 1).coerceAtMost(last)
                },
                onSpeedClick = { },
                onCarModeClick = { },
                onTimerClick = { },
                onSaveClick = { }
            )
        }
    }
}

@Composable
private fun BibleBottomSheetDragHandle() {
    Column {
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(4.dp)
                )
        )
    }
}

@Composable
private fun BibleVersionChip(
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
private fun SearchCard(showBorder: Boolean) {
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
private fun TestamentToggle(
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
            ), fontSize = 13.sp,
            color = if (selected) Color.White else onSurface
        )
    }
}

@Composable
private fun BookCard(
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
private fun ChapterCard(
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
private fun VerseOverviewBody(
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
    onChapterNext: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val selectionBarColor = if (isDark) Color.White else primary
    val safeListenIndex =
        if (verses.isEmpty()) 0 else listenActiveVerseIndex.coerceIn(0, verses.lastIndex)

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
                    .clickable(onClick = onListenClick),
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
                    color = onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_headset),
                    contentDescription = null,
                    tint = Color.Unspecified,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

/** Full verse block with a thick side tracker; same typography/wrap as read mode, verse-wise highlight only. */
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

/**
 * Audio player chrome only. Wire [onPlayPause], [onSkipBack], [onSkipForward], and slider to your
 * player (ExoPlayer, Media3, etc.) when ready; [progress] and times are driven from UI state for now.
 */
@Composable
private fun BibleListenPlayerContent(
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
            modifier = Modifier.fillMaxWidth().height(2.dp),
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

@Composable
private fun VerseActionButton(
    text: String,
    iconRes: Int,
    showBorder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .heightIn(74.dp)
            .clickable(onClick = onClick)
            .border(
                0.5.dp,
                primary,
                shape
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
