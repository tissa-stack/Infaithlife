package com.infaithlife.android.presentation.bible.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.components.BibleBookUi
import com.infaithlife.android.presentation.bible.components.BibleChapterUi
import com.infaithlife.android.presentation.bible.components.BibleUiMode
import com.infaithlife.android.presentation.bible.components.BibleUiTokens
import com.infaithlife.android.presentation.bible.components.BibleVersionChip
import com.infaithlife.android.presentation.bible.components.BookCard
import com.infaithlife.android.presentation.bible.components.ChapterCard
import com.infaithlife.android.presentation.bible.components.SearchCard
import com.infaithlife.android.presentation.bible.components.TestamentToggle
import com.infaithlife.android.presentation.bible.components.VerseOverviewBody
import com.infaithlife.android.presentation.bible.components.VerseUi
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.bible.modal.BibleListenPlayerBottomSheet
import com.infaithlife.android.presentation.bible.modal.BibleTimerOption
import com.infaithlife.android.presentation.bible.modal.BibleVerseActionsBottomSheet
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import kotlinx.coroutines.delay

@Composable
fun BibleScreen(
    bibleBooksViewModel: BibleBooksViewModel,
    selectedBibleShortName: String,
    onBack: () -> Unit,
    onOpenSelectBible: () -> Unit,
    bibleCollections: SnapshotStateList<BibleCollectionItem>,
    onCreateBibleCollection: (String) -> Int,
    modifier: Modifier = Modifier,
) {
    val booksState by bibleBooksViewModel.uiState.collectAsStateWithLifecycle()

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
    var showSpeedSheet by rememberSaveable { mutableStateOf(false) }
    var showTimerSheet by rememberSaveable { mutableStateOf(false) }
    var bibleTimerOptionName by rememberSaveable { mutableStateOf(BibleTimerOption.MIN_45.name) }
    var bibleTimerChapterCount by rememberSaveable { mutableStateOf(1) }
    var playbackSpeed by rememberSaveable { mutableStateOf(1f) }
    var listenActiveVerseIndex by rememberSaveable { mutableStateOf(0) }
    var listenIsPlaying by rememberSaveable { mutableStateOf(true) }
    var showCarMode by rememberSaveable { mutableStateOf(false) }
    var showSavePanel by rememberSaveable { mutableStateOf(false) }
    var saveVerseNumber by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(selectedBibleShortName) {
        bibleBooksViewModel.loadBooks(selectedBibleShortName)
        uiMode = BibleUiMode.BOOKS
        selectedBook = null
        selectedChapter = null
        selectedVerse = null
        showVerseActions = false
        listenMode = false
        showListenPlayer = false
        showSpeedSheet = false
        showTimerSheet = false
        showSavePanel = false
        showCarMode = false
        listenIsPlaying = false
        listenActiveVerseIndex = 0
    }

    LaunchedEffect(uiMode, selectedBook, selectedBibleShortName) {
        if (uiMode == BibleUiMode.CHAPTERS && selectedBook != null) {
            bibleBooksViewModel.loadChapters(selectedBibleShortName, selectedBook!!.index)
        }
    }

    LaunchedEffect(uiMode, selectedBook, selectedChapter, selectedBibleShortName) {
        if (uiMode == BibleUiMode.VERSE_OVERVIEW &&
            selectedBook != null &&
            selectedChapter != null
        ) {
            bibleBooksViewModel.loadChapterContent(
                selectedBibleShortName,
                selectedBook!!.index,
                selectedChapter!!,
            )
        }
    }

    LaunchedEffect(uiMode, selectedBook?.index, selectedChapter) {
        if (uiMode == BibleUiMode.VERSE_OVERVIEW) {
            listenActiveVerseIndex = 0
        }
    }

    val visibleBooks = remember(booksState.books, oldTestamentSelected) {
        booksState.books
            .filter { it.isOldTestament == oldTestamentSelected }
            .sortedWith(compareBy({ it.sortOrder }, { it.name }))
            .map { b ->
                BibleBookUi(
                    index = b.sortOrder.coerceAtLeast(1),
                    title = b.name,
                    id = b.id,
                    chapterCount = b.chapterCount.coerceAtLeast(1),
                )
            }
    }

    val selectedBookNumber = selectedBook?.index
    val chaptersForUi = remember(
        booksState.chapters,
        booksState.chaptersBookNumber,
        selectedBookNumber,
    ) {
        val num = selectedBookNumber ?: return@remember emptyList()
        if (booksState.chaptersBookNumber != num) return@remember emptyList()
        booksState.chapters.map { c ->
            BibleChapterUi(
                index = c.chapterNumber.coerceAtLeast(1),
                id = c.id,
                verseCount = c.verseCount,
            )
        }.sortedBy { it.index }
    }

    val selectedChapterNumber = selectedChapter
    val chapterContentAligned =
        selectedBookNumber != null &&
            selectedChapterNumber != null &&
            booksState.chapterContentBookNumber == selectedBookNumber &&
            booksState.chapterContentChapterNumber == selectedChapterNumber

    val verses = remember(
        booksState.chapterContentDetail,
        chapterContentAligned,
    ) {
        if (!chapterContentAligned || booksState.chapterContentDetail == null) {
            emptyList()
        } else {
            booksState.chapterContentDetail!!.verses
                .map { VerseUi(number = it.number, text = it.text) }
                .sortedBy { it.number }
        }
    }

    val verseBookTitle = remember(
        booksState.chapterContentDetail,
        chapterContentAligned,
        selectedBook,
    ) {
        when {
            chapterContentAligned && booksState.chapterContentDetail != null -> {
                val apiName = booksState.chapterContentDetail!!.bookName
                if (apiName.isNotBlank()) apiName else (selectedBook?.title ?: "")
            }

            else -> selectedBook?.title ?: ""
        }
    }

    val maxChapterForNav = remember(
        selectedBook,
        booksState.chapters,
        booksState.chaptersBookNumber,
    ) {
        val book = selectedBook ?: return@remember 1
        if (booksState.chaptersBookNumber == book.index && booksState.chapters.isNotEmpty()) {
            booksState.chapters.maxOf { it.chapterNumber }.coerceAtLeast(1)
        } else {
            book.chapterCount.coerceAtLeast(1)
        }
    }

    val chapterContentLoading =
        chapterContentAligned && booksState.chapterContentLoading
    val chapterContentError =
        if (chapterContentAligned) booksState.chapterContentError else null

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

    val bibleTimerOption =
        BibleTimerOption.entries.find { it.name == bibleTimerOptionName } ?: BibleTimerOption.MIN_45
    val activeListenVerse = verses.getOrNull(listenIndexClamped)
    val saveTargetVerse = verses.firstOrNull { it.number == saveVerseNumber } ?: activeListenVerse
    val saveTargetText = saveTargetVerse?.text.orEmpty()
    val saveTargetReference =
        "${verseBookTitle.ifBlank { selectedBook?.title ?: "" }} ${selectedChapter ?: 1}:${saveTargetVerse?.number ?: 1}"

    LaunchedEffect(showListenPlayer, showCarMode, listenMode, listenIsPlaying, listenActiveVerseIndex) {
        val playbackSurfaceOpen = showListenPlayer || showCarMode
        if (!playbackSurfaceOpen || !listenMode || !listenIsPlaying) return@LaunchedEffect
        if (verseCount == 0) return@LaunchedEffect
        if (listenIndexClamped >= verseCount - 1) return@LaunchedEffect
        delay(3_200)
        listenActiveVerseIndex = (listenActiveVerseIndex + 1).coerceAtMost(verseCount - 1)
    }

    fun onBackPressed() {
        if (showCarMode) {
            showCarMode = false
            showListenPlayer = true
            return
        }
        if (showSpeedSheet || showTimerSheet || showSavePanel) {
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            return
        }
        if (showListenPlayer) {
            showListenPlayer = false
            listenMode = false
            listenIsPlaying = false
            listenActiveVerseIndex = 0
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showCarMode = false
            return
        }
        when (uiMode) {
            BibleUiMode.VERSE_OVERVIEW -> {
                uiMode = BibleUiMode.CHAPTERS
                selectedVerse = null
                showVerseActions = false
                listenMode = false
                showListenPlayer = false
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
                showCarMode = false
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

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.profile_edit_back_content_description),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(16.dp)
                            .clickable(onClick = { onBackPressed() }),
                        tint = onBackground
                    )
                    Spacer(modifier = Modifier.width(20.dp))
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
                    when {
                        booksState.isLoading -> {
                            BibleBooksScreenShimmer(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }

                        booksState.loadError != null -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = booksState.loadError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { bibleBooksViewModel.retry(selectedBibleShortName) },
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

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(visibleBooks, key = { it.id.ifEmpty { it.title + it.index } }) { book ->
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
                    }
                }

                BibleUiMode.CHAPTERS -> {
                    val bookNum = selectedBookNumber
                    val aligned = bookNum != null && booksState.chaptersBookNumber == bookNum
                    when {
                        bookNum == null -> {
                            Box(modifier = Modifier.fillMaxSize())
                        }

                        !aligned || booksState.chaptersLoading -> {
                            BibleChaptersListShimmer(modifier = Modifier.fillMaxSize())
                        }

                        aligned && booksState.chaptersError != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = booksState.chaptersError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        bibleBooksViewModel.retryChapters(
                                            selectedBibleShortName,
                                            bookNum,
                                        )
                                    },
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

                        chaptersForUi.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(R.string.bible_chapters_empty),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    chaptersForUi,
                                    key = { ch -> ch.id.ifEmpty { "chapter-${ch.index}" } },
                                ) { chapter ->
                                    ChapterCard(
                                        chapter = chapter,
                                        bookTitle = selectedBook?.title.orEmpty(),
                                        showBorder = !isDark,
                                        borderColor = outline,
                                        onClick = {
                                            selectedChapter = chapter.index
                                            selectedVerse = null
                                            showVerseActions = false
                                            listenMode = false
                                            showListenPlayer = false
                                            showSpeedSheet = false
                                            showTimerSheet = false
                                            showSavePanel = false
                                            showCarMode = false
                                            listenActiveVerseIndex = 0
                                            listenIsPlaying = false
                                            uiMode = BibleUiMode.VERSE_OVERVIEW
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BibleUiMode.VERSE_OVERVIEW -> {
                    val bn = selectedBookNumber
                    val cn = selectedChapterNumber
                    if (bn == null || cn == null) {
                        Box(modifier = Modifier.fillMaxSize())
                    } else {
                        VerseOverviewBody(
                            bookTitle = verseBookTitle,
                            chapter = cn,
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
                            onChapterPrev = {
                                if (cn <= 1) return@VerseOverviewBody
                                selectedChapter = cn - 1
                                selectedVerse = null
                                showVerseActions = false
                                listenMode = false
                                showListenPlayer = false
                                listenIsPlaying = false
                                showSpeedSheet = false
                                showTimerSheet = false
                                showSavePanel = false
                                showCarMode = false
                            },
                            onChapterNext = {
                                if (cn >= maxChapterForNav) return@VerseOverviewBody
                                selectedChapter = cn + 1
                                selectedVerse = null
                                showVerseActions = false
                                listenMode = false
                                showListenPlayer = false
                                listenIsPlaying = false
                                showSpeedSheet = false
                                showTimerSheet = false
                                showSavePanel = false
                                showCarMode = false
                            },
                            contentLoading = chapterContentLoading,
                            contentError = chapterContentError,
                            onRetryContent =
                                if (chapterContentError != null) {
                                    {
                                        bibleBooksViewModel.retryChapterContent(
                                            selectedBibleShortName,
                                            bn,
                                            cn,
                                        )
                                    }
                                } else {
                                    null
                                },
                        )
                    }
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
            showSpeedPanel = showSpeedSheet,
            showTimerPanel = showTimerSheet,
            showSavePanel = showSavePanel,
            onExitSubPanel = {
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
            },
            onDismiss = {
                showListenPlayer = false
                listenMode = false
                listenIsPlaying = false
                listenActiveVerseIndex = 0
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
                showCarMode = false
            },
            isDark = isDark,
            playbackSpeed = playbackSpeed,
            onPlaybackSpeedChange = { playbackSpeed = it },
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
            onSpeedClick = {
                showTimerSheet = false
                showSavePanel = false
                showSpeedSheet = true
            },
            onCarModeClick = {
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
                showCarMode = true
                showListenPlayer = false
            },
            onTimerClick = {
                showSpeedSheet = false
                showSavePanel = false
                showTimerSheet = true
            },
            onSaveClick = {
                saveVerseNumber = activeListenVerse?.number
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = true
            },
            timerSelectedOption = bibleTimerOption,
            onTimerOptionSelected = { bibleTimerOptionName = it.name },
            timerEndOfChapterCount = bibleTimerChapterCount,
            onTimerEndOfChapterCountChange = { bibleTimerChapterCount = it },
            onTimerStart = { showTimerSheet = false },
            saveVerseText = saveTargetText,
            saveVerseReference = saveTargetReference,
            collections = bibleCollections,
            onCreateCollection = onCreateBibleCollection,
            onSaveToCollection = { _ ->
                showSavePanel = false
            }
        )

        if (showCarMode && uiMode == BibleUiMode.VERSE_OVERVIEW) {
            Dialog(
                onDismissRequest = {
                    showCarMode = false
                    showListenPlayer = true
                },
                properties = DialogProperties(
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false,
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    BibleCarModeScreen(
                        bookTitle = verseBookTitle,
                        chapter = selectedChapter ?: 1,
                        verses = verses,
                        activeVerseIndex = listenIndexClamped,
                        isPlaying = listenIsPlaying,
                        progress = listenProgress,
                        positionMs = listenPositionMs,
                        durationMs = listenDurationMs,
                        onClose = {
                            showCarMode = false
                            showListenPlayer = true
                        },
                        onPlayPause = { listenIsPlaying = !listenIsPlaying },
                        onRewind30 = {
                            listenActiveVerseIndex = (listenActiveVerseIndex - 1).coerceAtLeast(0)
                        },
                        onSave = {
                            saveVerseNumber = activeListenVerse?.number
                            showCarMode = false
                            showListenPlayer = true
                            showSpeedSheet = false
                            showTimerSheet = false
                            showSavePanel = true
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
