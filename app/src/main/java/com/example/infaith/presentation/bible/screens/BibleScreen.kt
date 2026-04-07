package com.example.infaith.presentation.bible.screens

import android.content.Intent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.bible.components.BibleBookUi
import com.example.infaith.presentation.bible.components.BibleChapterUi
import com.example.infaith.presentation.bible.components.BibleUiMode
import com.example.infaith.presentation.bible.components.BibleUiTokens
import com.example.infaith.presentation.bible.components.BibleVersionChip
import com.example.infaith.presentation.bible.components.BookCard
import com.example.infaith.presentation.bible.components.ChapterCard
import com.example.infaith.presentation.bible.components.SearchCard
import com.example.infaith.presentation.bible.components.TestamentToggle
import com.example.infaith.presentation.bible.components.VerseOverviewBody
import com.example.infaith.presentation.bible.components.VerseUi
import com.example.infaith.presentation.bible.modal.BibleListenPlayerBottomSheet
import com.example.infaith.presentation.bible.modal.BibleVerseActionsBottomSheet
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.presentation.onboarding.OnboardingPlayfairDisplay
import com.example.infaith.ui.theme.InFaithTheme
import kotlinx.coroutines.delay

@Composable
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
                "And the Lord said unto Satan, Behold, all that he hath is in thy power; only upon himself put not forth thine hand."
            )
        )
    }

    val verseCount = verses.size
    val listenIndexClamped =
        if (verseCount == 0) 0 else listenActiveVerseIndex.coerceIn(0, verseCount - 1)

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

    BibleVerseActionsBottomSheet(
        visible = showVerseActions && uiMode == BibleUiMode.VERSE_OVERVIEW,
        isDark = isDark,
        onDismiss = { showVerseActions = false },
        onSave = { showVerseActions = false },
        onCopy = {
            val verse = verses.firstOrNull { it.number == selectedVerse }
            if (verse != null) {
                clipboard.setText(AnnotatedString("${verse.number}. ${verse.text}"))
                showVerseActions = false
            }
        },
        onShare = {
            val verse = verses.firstOrNull { it.number == selectedVerse }
            if (verse != null) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${verse.number}. ${verse.text}")
                }
                context.startActivity(Intent.createChooser(sendIntent, null))
                showVerseActions = false
            }
        }
    )

    BibleListenPlayerBottomSheet(
        visible = showListenPlayer && uiMode == BibleUiMode.VERSE_OVERVIEW,
        isDark = isDark,
        onDismiss = {
            showListenPlayer = false
            listenMode = false
            listenIsPlaying = false
            listenActiveVerseIndex = 0
        },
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

@Preview(showBackground = true)
@Composable
private fun BibleScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        BibleScreen(selectedBibleShortName = "KJV", onBack = {}, onOpenSelectBible = {})
    }
}
