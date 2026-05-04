package com.infaithlife.android.presentation.bible.screens

import android.content.Context.CONNECTIVITY_SERVICE
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToLong
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.data.models.BibleSearchHit
import com.infaithlife.android.data.models.BibleVerseTiming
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
import com.infaithlife.android.presentation.bible.modal.BibleSaveToCollectionBottomSheet
import com.infaithlife.android.presentation.bible.modal.BibleTimerOption
import com.infaithlife.android.presentation.bible.modal.BibleVerseActionsBottomSheet
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.util.userMessage

private val bibleBookUiSaver: Saver<BibleBookUi?, Any> = mapSaver(
    save = { book ->
        if (book == null) emptyMap()
        else mapOf("i" to book.index, "t" to book.title, "id" to book.id, "c" to book.chapterCount)
    },
    restore = { map ->
        if (map.isEmpty()) null
        else BibleBookUi(
            index = map["i"] as Int,
            title = map["t"] as String,
            id = map["id"] as String,
            chapterCount = map["c"] as Int,
        )
    }
)

@Composable
fun BibleScreen(
    bibleBooksViewModel: BibleBooksViewModel,
    selectedBibleShortName: String,
    onBack: () -> Unit,
    onOpenSelectBible: () -> Unit,
    bibleCollections: List<BibleCollectionItem>,
    onCreateBibleCollection: (String, (Result<String>) -> Unit) -> Unit,
    onSaveVerseToCollection: (verseId: String, collectionId: String, (Result<Unit>) -> Unit) -> Unit,
    isGuest: Boolean = false,
    onGuestRequireLogin: () -> Unit = {},
    homeChapterJump: Pair<String, Int>? = null,
    onHomeChapterJumpConsumed: () -> Unit = {},
    homeListenJump: Triple<String, Int, Long>? = null,
    onHomeListenJumpConsumed: () -> Unit = {},
    preferBackToHomeOnEntry: Boolean = false,
    onHomeLaunchHandled: () -> Unit = {},
    contentBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val bibleSearchViewModel: BibleSearchViewModel = hiltViewModel()
    val booksState by bibleBooksViewModel.uiState.collectAsStateWithLifecycle()

    // Real playback state from ExoPlayer
    val audioPositionMs by bibleBooksViewModel.audioPositionMs.collectAsStateWithLifecycle()
    val audioIsPlaying by bibleBooksViewModel.audioIsPlaying.collectAsStateWithLifecycle()
    val audioIsLoading by bibleBooksViewModel.audioIsLoading.collectAsStateWithLifecycle()
    val audioPlayerReportedDurationMs by bibleBooksViewModel.audioPlayerReportedDurationMs.collectAsStateWithLifecycle()
    val audioPlayerError by bibleBooksViewModel.audioPlayerError.collectAsStateWithLifecycle()
    val timerRunning by bibleBooksViewModel.isTimerRunning.collectAsStateWithLifecycle()
    val timerRemainingMs by bibleBooksViewModel.timerRemainingMs.collectAsStateWithLifecycle()
    val activeTimerSelection by bibleBooksViewModel.activeTimerSelection.collectAsStateWithLifecycle()

    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val outline = primary.copy(alpha = 0.45f)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var oldTestamentSelected by rememberSaveable { mutableStateOf(true) }
    var uiMode by rememberSaveable { mutableStateOf(BibleUiMode.BOOKS) }
    // rememberSaveable with a mapSaver so selectedBook survives navigation to/from the
    // Google Sign-In screen (Compose Navigation removes and reconstructs the back-stack
    // entry's composition, wiping plain `remember` state but preserving `rememberSaveable`).
    var selectedBook by rememberSaveable(stateSaver = bibleBookUiSaver) {
        mutableStateOf<BibleBookUi?>(null)
    }
    var selectedChapter by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedVerse by rememberSaveable { mutableStateOf<Int?>(null) }
    var showVerseActions by rememberSaveable { mutableStateOf(false) }

    var listenMode by rememberSaveable { mutableStateOf(false) }
    var showListenPlayer by rememberSaveable { mutableStateOf(false) }
    var showSpeedSheet by rememberSaveable { mutableStateOf(false) }
    var showTimerSheet by rememberSaveable { mutableStateOf(false) }
    var bibleTimerOptionName by rememberSaveable { mutableStateOf(BibleTimerOption.OFF.name) }
    var bibleTimerChapterCount by rememberSaveable { mutableStateOf(1) }
    var bibleTimerCustomMinutesText by rememberSaveable { mutableStateOf("30") }
    var playbackSpeed by rememberSaveable { mutableStateOf(1f) }
    var showCarMode by rememberSaveable { mutableStateOf(false) }
    var showSavePanel by rememberSaveable { mutableStateOf(false) }
    var saveSheetHeaderText by rememberSaveable { mutableStateOf("Saved to") }
    var saveVerseNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var showSearchOverlay by rememberSaveable { mutableStateOf(false) }
    var verseScrollToken by remember { mutableLongStateOf(0L) }

    var previousBibleVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var launchedFromHome by rememberSaveable { mutableStateOf(false) }
    var pendingHomeListenSeekMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var waitingForHomeDirectJump by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selectedBibleShortName) {
        val v = selectedBibleShortName
        val p = previousBibleVersion
        if (p != null && p != v) {
            bibleBooksViewModel.flushBibleReadingEngagement()
            bibleBooksViewModel.stopAudio()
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
            showSearchOverlay = false
            bibleSearchViewModel.resetForClose()
        }
        previousBibleVersion = v
    }

    LaunchedEffect(selectedBibleShortName) {
        bibleBooksViewModel.ensureBooksForVersion(selectedBibleShortName)
    }

    LaunchedEffect(homeChapterJump, booksState.books) {
        val jump = homeChapterJump ?: return@LaunchedEffect
        launchedFromHome = preferBackToHomeOnEntry
        waitingForHomeDirectJump = true
        val targetBook = booksState.books.firstOrNull { it.name.equals(jump.first, ignoreCase = true) }
            ?: booksState.books.firstOrNull { it.name.contains(jump.first, ignoreCase = true) }
            ?: return@LaunchedEffect
        selectedBook = BibleBookUi(
            index = targetBook.sortOrder.coerceAtLeast(1),
            title = targetBook.name,
            id = targetBook.id,
            chapterCount = targetBook.chapterCount.coerceAtLeast(1),
        )
        selectedChapter = jump.second.coerceIn(1, targetBook.chapterCount.coerceAtLeast(1))
        selectedVerse = null
        showVerseActions = false
        listenMode = false
        showListenPlayer = false
        showSpeedSheet = false
        showTimerSheet = false
        showSavePanel = false
        showCarMode = false
        uiMode = BibleUiMode.VERSE_OVERVIEW
        waitingForHomeDirectJump = false
        onHomeChapterJumpConsumed()
    }

    LaunchedEffect(homeListenJump, booksState.books) {
        val jump = homeListenJump ?: return@LaunchedEffect
        launchedFromHome = preferBackToHomeOnEntry
        waitingForHomeDirectJump = true
        val targetBook = booksState.books.firstOrNull { it.name.equals(jump.first, ignoreCase = true) }
            ?: booksState.books.firstOrNull { it.name.contains(jump.first, ignoreCase = true) }
            ?: return@LaunchedEffect
        val chapter = jump.second.coerceIn(1, targetBook.chapterCount.coerceAtLeast(1))
        selectedBook = BibleBookUi(
            index = targetBook.sortOrder.coerceAtLeast(1),
            title = targetBook.name,
            id = targetBook.id,
            chapterCount = targetBook.chapterCount.coerceAtLeast(1),
        )
        selectedChapter = chapter
        selectedVerse = null
        showVerseActions = false
        listenMode = true
        showListenPlayer = true
        showSpeedSheet = false
        showTimerSheet = false
        showSavePanel = false
        showCarMode = false
        uiMode = BibleUiMode.VERSE_OVERVIEW
        val requestedSeekMs = jump.third.coerceAtLeast(0L)
        waitingForHomeDirectJump = false
        val targetBookNumber = targetBook.sortOrder.coerceAtLeast(1)
        val alreadyActiveTargetChapter =
            booksState.audioBookNumber == targetBookNumber &&
                booksState.audioChapterNumber == chapter &&
                (booksState.audioLoading || booksState.audioUrl.isNotBlank())
        val shouldSeekIntoChapter = !(alreadyActiveTargetChapter && audioIsPlaying)
        pendingHomeListenSeekMs = if (shouldSeekIntoChapter) requestedSeekMs else null
        if (!alreadyActiveTargetChapter) {
            bibleBooksViewModel.loadChapterAudio(
                selectedBibleShortName,
                targetBookNumber,
                chapter,
            )
        }
        onHomeListenJumpConsumed()
    }

    LaunchedEffect(
        pendingHomeListenSeekMs,
        booksState.audioBookNumber,
        booksState.audioChapterNumber,
        booksState.audioDurationMs,
        audioPlayerReportedDurationMs,
    ) {
        val pending = pendingHomeListenSeekMs ?: return@LaunchedEffect
        val bn = selectedBook?.index ?: return@LaunchedEffect
        val cn = selectedChapter ?: return@LaunchedEffect
        if (booksState.audioBookNumber != bn || booksState.audioChapterNumber != cn) return@LaunchedEffect
        val duration = when {
            audioPlayerReportedDurationMs > 0L -> audioPlayerReportedDurationMs
            else -> booksState.audioDurationMs
        }
        if (duration <= 0L) return@LaunchedEffect
        val safeSeek = pending.coerceAtMost((duration - 1_000L).coerceAtLeast(0L))
        bibleBooksViewModel.seekTo(safeSeek)
        pendingHomeListenSeekMs = null
    }

    LaunchedEffect(isGuest) {
        if (isGuest) {
            bibleBooksViewModel.flushBibleReadingEngagement()
            bibleBooksViewModel.stopAudio()
            listenMode = false
            showListenPlayer = false
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showCarMode = false
            showVerseActions = false
        }
    }

    // Mini-bar close (stopAudio) must restore normal reader visuals on the verse screen.
    LaunchedEffect(
        booksState.audioBookNumber,
        booksState.audioChapterNumber,
        booksState.audioLoading,
        booksState.audioUrl,
        audioIsPlaying,
    ) {
        val hasActiveListenSession =
            booksState.audioBookNumber != null &&
                booksState.audioChapterNumber != null &&
                (booksState.audioLoading || booksState.audioUrl.isNotBlank() || audioIsPlaying)
        if (!hasActiveListenSession) {
            listenMode = false
            showListenPlayer = false
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showCarMode = false
        }
    }

    // Load chapters when entering CHAPTERS mode
    LaunchedEffect(uiMode, selectedBook, selectedBibleShortName) {
        if (uiMode == BibleUiMode.CHAPTERS && selectedBook != null) {
            bibleBooksViewModel.loadChapters(selectedBibleShortName, selectedBook!!.index)
        }
    }

    // Chapter metadata (incl. audioUrl for Listen) may be missing if user jumped here via search; fetch without wiping text.
    LaunchedEffect(uiMode, selectedBook, selectedBibleShortName) {
        if (uiMode == BibleUiMode.VERSE_OVERVIEW && selectedBook != null) {
            bibleBooksViewModel.loadChapters(
                selectedBibleShortName,
                selectedBook!!.index,
                preserveChapterContent = true,
            )
        }
    }

    // Load chapter text only when entering VERSE_OVERVIEW (audio loads on Listen click)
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

    // ---- Book / chapter lists -------------------------------------------------------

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

    // ---- Verse content alignment check ----------------------------------------------

    val selectedChapterNumber = selectedChapter
    val chapterContentAligned =
        selectedBookNumber != null &&
            selectedChapterNumber != null &&
            booksState.chapterContentBookNumber == selectedBookNumber &&
            booksState.chapterContentChapterNumber == selectedChapterNumber

    LaunchedEffect(
        uiMode,
        selectedBookNumber,
        selectedChapterNumber,
        booksState.chaptersBookNumber,
        booksState.chapters,
    ) {
        val bn = selectedBookNumber
        val cn = selectedChapterNumber
        if (uiMode != BibleUiMode.VERSE_OVERVIEW) {
            bibleBooksViewModel.onBibleReadingEngagement(null, null, null)
            return@LaunchedEffect
        }
        if (bn == null || cn == null) {
            bibleBooksViewModel.onBibleReadingEngagement(null, null, null)
            return@LaunchedEffect
        }
        if (booksState.chaptersBookNumber != bn) {
            bibleBooksViewModel.onBibleReadingEngagement(bn, cn, null)
            return@LaunchedEffect
        }
        val chapterMeta = booksState.chapters.firstOrNull { it.chapterNumber == cn }
        val cid = chapterMeta?.id?.trim().orEmpty()
        bibleBooksViewModel.onBibleReadingEngagement(
            bn,
            cn,
            cid.takeIf { it.isNotEmpty() },
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            bibleBooksViewModel.flushBibleReadingEngagement()
        }
    }

    val verses = remember(booksState.chapterContentDetail, chapterContentAligned) {
        if (!chapterContentAligned || booksState.chapterContentDetail == null) {
            emptyList()
        } else {
            booksState.chapterContentDetail!!.verses
                .map { VerseUi(id = it.id, number = it.number, text = it.text) }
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

    val maxChapterForNav = remember(selectedBook, booksState.chapters, booksState.chaptersBookNumber) {
        val book = selectedBook ?: return@remember 1
        if (booksState.chaptersBookNumber == book.index && booksState.chapters.isNotEmpty()) {
            booksState.chapters.maxOf { it.chapterNumber }.coerceAtLeast(1)
        } else {
            book.chapterCount.coerceAtLeast(1)
        }
    }

    val timerEndOfChapterCountMax = remember(selectedChapter, maxChapterForNav) {
        val sc = selectedChapter ?: 1
        (maxChapterForNav - sc + 1).coerceAtLeast(1)
    }

    LaunchedEffect(
        showTimerSheet,
        showListenPlayer,
        timerRunning,
        activeTimerSelection,
        timerEndOfChapterCountMax,
    ) {
        if (!showTimerSheet || !showListenPlayer || !timerRunning) return@LaunchedEffect
        val sel = activeTimerSelection ?: return@LaunchedEffect
        bibleTimerOptionName = sel.option.name
        sel.customMinutes?.let { bibleTimerCustomMinutesText = it.toString() }
        sel.endOfChaptersCount?.let { c ->
            bibleTimerChapterCount = c.coerceIn(1, timerEndOfChapterCountMax)
        }
    }

    val chapterContentLoading = chapterContentAligned && booksState.chapterContentLoading
    val chapterContentError = if (chapterContentAligned) booksState.chapterContentError else null

    // Whether the current chapter has an audio URL (drives Listen button enabled state)
    val chapterAudioAvailable = remember(
        booksState.chapters,
        booksState.chaptersBookNumber,
        selectedBookNumber,
        selectedChapterNumber,
    ) {
        if (booksState.chaptersBookNumber != selectedBookNumber) return@remember false
        val ch = booksState.chapters.firstOrNull { it.chapterNumber == selectedChapterNumber }
        !ch?.audioUrl.isNullOrBlank()
    }

    // ---- Real audio state -----------------------------------------------------------

    val audioAligned =
        selectedBookNumber != null &&
            selectedChapterNumber != null &&
            booksState.audioBookNumber == selectedBookNumber &&
            booksState.audioChapterNumber == selectedChapterNumber

    /** API `audio_duration_ms` (may not match decoded file length). */
    val apiAudioDurationMs = if (audioAligned) booksState.audioDurationMs else 0L
    /**
     * Duration for the seek bar / clocks: only ExoPlayer’s decoded length so the UI never mimics
     * progress from API hints before the stream is ready.
     */
    val listenUiDurationMs =
        if (audioAligned) audioPlayerReportedDurationMs else 0L

    val listenMainPlayerShimmer =
        audioAligned &&
            audioIsLoading &&
            booksState.audioError.isNullOrBlank() &&
            audioPlayerError.isNullOrBlank() &&
            (audioPlayerReportedDurationMs <= 0L)
    /** When true, side bar height follows `start_ms`/`end_ms` linearly (no character re-weighting). */
    val listenBarTracksApiTimings =
        audioAligned && booksState.verseTimings.isNotEmpty()
    val listenPositionMs = audioPositionMs.coerceAtMost(listenUiDurationMs.coerceAtLeast(1L))
    val listenProgress =
        if (listenUiDurationMs > 0L) listenPositionMs.toFloat() / listenUiDurationMs.toFloat() else 0f

    // Active verse + within-verse fraction: one source of truth so highlight and bar never desync.
    val (listenActiveVerseIndex, activeVerseFraction) = remember(
        audioAligned,
        audioPositionMs,
        audioPlayerReportedDurationMs,
        booksState.verseTimings,
        verses,
        listenUiDurationMs,
    ) {
        val timings = if (audioAligned) booksState.verseTimings else emptyList()
        if (timings.isNotEmpty() && verses.isNotEmpty()) {
            val actualFileDurationMs = when {
                audioPlayerReportedDurationMs > 0L -> audioPlayerReportedDurationMs
                apiAudioDurationMs > 0L -> apiAudioDurationMs
                else -> 0L
            }
            resolveListenVerseFromApiTimings(
                positionMs = audioPositionMs,
                timings = timings,
                verses = verses,
                actualFileDurationMs = actualFileDurationMs,
            )
        } else {
            // No API timings — character-weighted fallback for index + fraction.
            val n = verses.size
            if (n == 0 || listenUiDurationMs <= 0L) {
                return@remember 0 to 0f
            }
            val charCounts = verses.map { it.text.length.toFloat().coerceAtLeast(1f) }
            val totalChars = charCounts.sum()
            fun fractionForVerseIndex(i: Int): Float {
                var verseStartMs = 0f
                for (j in 0 until i) {
                    verseStartMs += (charCounts[j] / totalChars) * listenUiDurationMs
                }
                val verseDurMs = (charCounts[i] / totalChars) * listenUiDurationMs
                return ((audioPositionMs - verseStartMs) / verseDurMs.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
            var cumMs = 0f
            for (i in verses.indices) {
                cumMs += (charCounts[i] / totalChars) * listenUiDurationMs
                if (audioPositionMs < cumMs) {
                    return@remember i to fractionForVerseIndex(i)
                }
            }
            return@remember (n - 1) to fractionForVerseIndex(n - 1)
        }
    }

    val verseCount = verses.size
    val listenIndexClamped =
        if (verseCount == 0) 0 else listenActiveVerseIndex.coerceIn(0, verseCount - 1)

    val bibleTimerOption =
        BibleTimerOption.entries.find { it.name == bibleTimerOptionName } ?: BibleTimerOption.MIN_45

    LaunchedEffect(maxChapterForNav, selectedChapter, bibleTimerOptionName) {
        if (bibleTimerOptionName != BibleTimerOption.END_OF_CHAPTERS.name) return@LaunchedEffect
        val sc = selectedChapter ?: return@LaunchedEffect
        val cap = (maxChapterForNav - sc + 1).coerceAtLeast(1)
        if (bibleTimerChapterCount > cap) {
            bibleTimerChapterCount = cap
        }
    }
    val activeListenVerse = verses.getOrNull(listenIndexClamped)
    val saveTargetVerse = verses.firstOrNull { it.number == saveVerseNumber } ?: activeListenVerse
    val saveTargetText = saveTargetVerse?.text.orEmpty()
    val saveTargetVerseId = saveTargetVerse?.id.orEmpty()
    val saveTargetReference =
        "${verseBookTitle.ifBlank { selectedBook?.title ?: "" }} ${selectedChapter ?: 1}:${saveTargetVerse?.number ?: 1}"

    fun saveVerseAndOpenBottomSheet(verse: VerseUi?) {
        if (verse == null) return
        if (isGuest) {
            onGuestRequireLogin()
            return
        }
        saveVerseNumber = verse.number
        bibleBooksViewModel.saveVerse(verseId = verse.id) { result ->
            result.fold(
                onSuccess = {
                    saveSheetHeaderText = "Saved to"
                    Toast.makeText(
                        context,
                        context.getString(R.string.bible_verse_saved_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                    showSavePanel = true
                },
                onFailure = { e ->
                    val msg = e.userMessage(context)
                    val alreadySaved = msg.equals(
                        context.getString(R.string.api_error_already_exists),
                        ignoreCase = true,
                    ) || msg.contains("already", ignoreCase = true)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (alreadySaved) {
                        saveSheetHeaderText = "Add to"
                        showSavePanel = true
                    }
                },
            )
        }
    }

    LaunchedEffect(
        timerRunning,
        uiMode,
        selectedBookNumber,
        selectedChapterNumber,
        booksState.audioBookNumber,
        booksState.audioChapterNumber,
    ) {
        if (!timerRunning) return@LaunchedEffect
        val bn = selectedBookNumber ?: return@LaunchedEffect
        val cn = selectedChapterNumber ?: return@LaunchedEffect
        if (uiMode == BibleUiMode.VERSE_OVERVIEW &&
            booksState.audioBookNumber == bn &&
            booksState.audioChapterNumber == cn
        ) {
            listenMode = true
            showListenPlayer = true
        }
    }

    // ---- Back handling --------------------------------------------------------------

    fun onBackPressed() {
        if (launchedFromHome) {
            showSearchOverlay = false
            showCarMode = false
            showListenPlayer = false
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showVerseActions = false
            launchedFromHome = false
            onHomeLaunchHandled()
            onBack()
            return
        }
        if (showSearchOverlay) {
            showSearchOverlay = false
            bibleSearchViewModel.resetForClose()
            return
        }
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
        if (uiMode == BibleUiMode.VERSE_OVERVIEW && listenMode) {
            // In active listening mode, back should collapse Bible to the previous screen
            // and leave playback to the global mini-bar.
            showListenPlayer = false
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showCarMode = false
            onBack()
            return
        }
        if (showListenPlayer) {
            showListenPlayer = false
            // Closing the full player should keep session alive for the persistent mini-bar.
            listenMode = true
            showSpeedSheet = false
            showTimerSheet = false
            showSavePanel = false
            showCarMode = false
            return
        }
        when (uiMode) {
            BibleUiMode.VERSE_OVERVIEW -> {
                if (!timerRunning) {
                    bibleBooksViewModel.stopAudio()
                }
                uiMode = BibleUiMode.CHAPTERS
                selectedVerse = null
                showVerseActions = false
                listenMode = timerRunning
                showListenPlayer = false
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
                showCarMode = false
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

    // ---- UI -------------------------------------------------------------------------

    Box(modifier = modifier.fillMaxSize()) {
        val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // Registered first so inner handlers (listen sheet subpanels, modal sheets) run before this.
        // Mirrors toolbar back and avoids the activity finishing while a Bible timer session is active.
        BackHandler { onBackPressed() }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val horizontalPad =
                if (maxWidth < 360.dp) 16.dp else BibleUiTokens.ScreenHorizontalPadding
            val compactHeight = maxHeight < 560.dp
            val verticalPad = if (compactHeight) 10.dp else 20.dp
            val topSectionGap = if (compactHeight) 10.dp else 16.dp
            val betweenSearchAndToggleGap = if (compactHeight) 12.dp else 20.dp
            val afterToggleGap = if (compactHeight) 14.dp else 24.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = verticalPad + statusBarsTopPadding,
                        bottom = 8.dp,
                    )
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.profile_edit_back_content_description),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(16.dp)
                        .clickable(onClick = { onBackPressed() }),
                    tint = onBackground
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 0.dp)
                        .padding(end = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.bible_home_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.SemiBold
                        ),
                        fontSize = 20.sp,
                        color = onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.bible_home_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        fontSize = 13.sp,
                        color = onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BibleVersionChip(
                    value = selectedBibleShortName,
                    onClick = onOpenSelectBible,
                    showBorder = !isDark,
                )
            }

            Spacer(modifier = Modifier.height(topSectionGap))

            val hasIncomingDirectJump = homeChapterJump != null || homeListenJump != null
            when (uiMode) {
                BibleUiMode.BOOKS -> {
                    when {
                        waitingForHomeDirectJump || hasIncomingDirectJump -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        booksState.isLoading && booksState.books.isEmpty() -> {
                            BibleBooksScreenShimmer(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(bottom = contentBottomPadding)
                            )
                        }

                        booksState.loadError != null -> NetworkErrorState(
                            onRetry = { bibleBooksViewModel.retry(selectedBibleShortName) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )

                        else -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                SearchCard(
                                    showBorder = !isDark,
                                    onClick = { showSearchOverlay = true },
                                )
                                Spacer(modifier = Modifier.height(betweenSearchAndToggleGap))
                                TestamentToggle(
                                    oldTestamentSelected,
                                    onOldSelected = { oldTestamentSelected = true },
                                    onNewSelected = { oldTestamentSelected = false }
                                )
                                Spacer(modifier = Modifier.height(afterToggleGap))
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(bottom = contentBottomPadding),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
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
                }

                BibleUiMode.CHAPTERS -> {
                    val bookNum = selectedBookNumber
                    val aligned = bookNum != null && booksState.chaptersBookNumber == bookNum
                    when {
                        bookNum == null -> {
                            Box(modifier = Modifier.fillMaxSize())
                        }

                        !aligned || (booksState.chaptersLoading && chaptersForUi.isEmpty()) -> {
                            BibleChaptersListShimmer(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = contentBottomPadding)
                            )
                        }

                        aligned && booksState.chaptersError != null -> NetworkErrorState(
                            onRetry = {
                                bibleBooksViewModel.retryChapters(
                                    selectedBibleShortName,
                                    bookNum,
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                contentPadding = PaddingValues(bottom = contentBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            listenActiveVerseIndex = listenIndexClamped,
                            activeVerseFraction = activeVerseFraction,
                            listenBarTracksApiTimings = listenBarTracksApiTimings,
                            showBorder = !isDark,
                            borderColor = outline,
                            selectedVerse = selectedVerse,
                            audioAvailable = chapterAudioAvailable,
                            listenDisabledWhilePlaying = audioAligned && audioIsPlaying,
                            chapterPrevEnabled = cn > 1,
                            chapterNextEnabled = cn < maxChapterForNav,
                            onVerseClick = { verse ->
                                if (listenMode) return@VerseOverviewBody
                                selectedVerse = verse.number
                                showVerseActions = !isGuest
                            },
                            isGuest = isGuest,
                            onGuestListenClick = onGuestRequireLogin,
                            onListenClick = {
                                if (!isNetworkAvailable(context) &&
                                    !bibleBooksViewModel.hasChapterAudioCached(
                                        selectedBibleShortName, bn, cn,
                                    )
                                ) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.bible_audio_network_required),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    return@VerseOverviewBody
                                }
                                showVerseActions = false
                                listenMode = true
                                showListenPlayer = true
                                if (timerRunning &&
                                    audioAligned &&
                                    booksState.audioDurationMs > 0L &&
                                    booksState.audioUrl.isNotBlank()
                                ) {
                                    // Timer session is already active for this chapter; just reopen the player UI.
                                    return@VerseOverviewBody
                                }
                                // Load + auto-play audio only now (on explicit Listen tap)
                                bibleBooksViewModel.loadChapterAudio(
                                    selectedBibleShortName, bn, cn,
                                )
                            },
                            onChapterPrev = {
                                if (cn <= 1) return@VerseOverviewBody
                                val newCn = cn - 1
                                if (listenMode) {
                                    if (!isNetworkAvailable(context) &&
                                        !bibleBooksViewModel.hasChapterAudioCached(
                                            selectedBibleShortName, bn, newCn,
                                        )
                                    ) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.bible_audio_network_required),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        return@VerseOverviewBody
                                    }
                                    selectedChapter = newCn
                                    selectedVerse = null
                                    showVerseActions = false
                                    showSpeedSheet = false
                                    showTimerSheet = false
                                    showSavePanel = false
                                    showCarMode = false
                                    bibleBooksViewModel.loadChapterAudio(
                                        selectedBibleShortName, bn, newCn,
                                    )
                                } else {
                                    bibleBooksViewModel.stopAudio()
                                    selectedChapter = newCn
                                    selectedVerse = null
                                    showVerseActions = false
                                    listenMode = false
                                    showListenPlayer = false
                                    showSpeedSheet = false
                                    showTimerSheet = false
                                    showSavePanel = false
                                    showCarMode = false
                                }
                            },
                            onChapterNext = {
                                if (cn >= maxChapterForNav) return@VerseOverviewBody
                                val newCn = cn + 1
                                if (listenMode) {
                                    if (!isNetworkAvailable(context) &&
                                        !bibleBooksViewModel.hasChapterAudioCached(
                                            selectedBibleShortName, bn, newCn,
                                        )
                                    ) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.bible_audio_network_required),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        return@VerseOverviewBody
                                    }
                                    selectedChapter = newCn
                                    selectedVerse = null
                                    showVerseActions = false
                                    showSpeedSheet = false
                                    showTimerSheet = false
                                    showSavePanel = false
                                    showCarMode = false
                                    bibleBooksViewModel.loadChapterAudio(
                                        selectedBibleShortName, bn, newCn,
                                    )
                                } else {
                                    bibleBooksViewModel.stopAudio()
                                    selectedChapter = newCn
                                    selectedVerse = null
                                    showVerseActions = false
                                    listenMode = false
                                    showListenPlayer = false
                                    showSpeedSheet = false
                                    showTimerSheet = false
                                    showSavePanel = false
                                    showCarMode = false
                                }
                            },
                            contentLoading = chapterContentLoading,
                            contentError = chapterContentError,
                            onRetryContent = if (chapterContentError != null) {
                                {
                                    bibleBooksViewModel.retryChapterContent(
                                        selectedBibleShortName, bn, cn,
                                    )
                                }
                            } else {
                                null
                            },
                            scrollToVerseToken = verseScrollToken,
                            contentBottomPadding = contentBottomPadding,
                        )
                    }
                }
            }
        }
        }

        BibleVerseActionsBottomSheet(
            visible = showVerseActions && uiMode == BibleUiMode.VERSE_OVERVIEW,
            isDark = isDark,
            onDismiss = { showVerseActions = false },
            onSave = {
                val verse = verses.firstOrNull { it.number == selectedVerse }
                showVerseActions = false
                showSpeedSheet = false
                showTimerSheet = false
                showListenPlayer = false
                saveVerseAndOpenBottomSheet(verse)
            },
            onCopy = {
                val verse = verses.firstOrNull { it.number == selectedVerse }
                if (verse != null) {
                    clipboard.setText(AnnotatedString("${verse.number}. ${verse.text}"))
                    Toast.makeText(context, context.getString(R.string.bible_verse_copied_toast), Toast.LENGTH_SHORT).show()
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
                    bibleBooksViewModel.reportBibleVerseShared(verse.id)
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
                // Hide sheet only; keep playback/session running so mini-bar persists across tabs.
                listenMode = true
                showSpeedSheet = false
                showTimerSheet = false
                showSavePanel = false
                showCarMode = false
            },
            isDark = isDark,
            playbackSpeed = playbackSpeed,
            onPlaybackSpeedChange = { speed ->
                playbackSpeed = speed
                bibleBooksViewModel.setPlaybackSpeed(speed)
            },
            progress = listenProgress,
            positionMs = listenPositionMs,
            durationMs = listenUiDurationMs,
            isPlaying = audioIsPlaying,
            onPlayPause = { bibleBooksViewModel.togglePlayPause() },
            onSkipBack = { bibleBooksViewModel.skipBack15() },
            onSkipForward = { bibleBooksViewModel.skipForward15() },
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
                showSpeedSheet = false
                showTimerSheet = false
                saveVerseAndOpenBottomSheet(activeListenVerse)
            },
            timerSelectedOption = bibleTimerOption,
            onTimerOptionSelected = { bibleTimerOptionName = it.name },
            timerEndOfChapterCount = bibleTimerChapterCount,
            onTimerEndOfChapterCountChange = { bibleTimerChapterCount = it },
            timerCustomMinutesText = bibleTimerCustomMinutesText,
            onTimerCustomMinutesTextChange = { bibleTimerCustomMinutesText = it },
            onTimerStart = {
                val advanceChapterWhileTimerRuns: () -> Unit = {
                    val bn = selectedBookNumber
                    val c = selectedChapter
                    if (bn != null && c != null && c < maxChapterForNav) {
                        val next = c + 1
                        selectedChapter = next
                        selectedVerse = null
                        bibleBooksViewModel.loadChapterAudio(
                            selectedBibleShortName,
                            bn,
                            next,
                        )
                    } else {
                        bibleBooksViewModel.startTimer(BibleTimerOption.OFF)
                    }
                }
                var closeTimerSheet = true
                when (bibleTimerOption) {
                    BibleTimerOption.OFF, BibleTimerOption.ON -> {
                        bibleBooksViewModel.startTimer(BibleTimerOption.OFF)
                        Toast.makeText(
                            context,
                            context.getString(R.string.bible_timer_stopped_message),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    BibleTimerOption.END_OF_CHAPTERS -> {
                        val bn = selectedBookNumber
                        val sc = selectedChapter
                        if (bn != null && sc != null) {
                            val remainingInBook = (maxChapterForNav - sc + 1).coerceAtLeast(1)
                            val n = minOf(bibleTimerChapterCount, remainingInBook)
                            bibleBooksViewModel.startTimer(
                                BibleTimerOption.END_OF_CHAPTERS,
                                chaptersCount = n,
                                advanceChapter = advanceChapterWhileTimerRuns,
                            )
                            Toast.makeText(
                                context,
                                context.getString(R.string.bible_timer_started_chapters, n),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                    BibleTimerOption.CUSTOM -> {
                        val m = bibleTimerCustomMinutesText.toIntOrNull()
                        if (m == null || m !in 1..24 * 60) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.bible_timer_custom_minutes_invalid),
                                Toast.LENGTH_SHORT,
                            ).show()
                            closeTimerSheet = false
                        } else {
                            bibleBooksViewModel.startTimer(
                                BibleTimerOption.CUSTOM,
                                customMinutes = m,
                                advanceChapter = advanceChapterWhileTimerRuns,
                            )
                            Toast.makeText(
                                context,
                                context.getString(R.string.bible_timer_started_minutes, m),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                    else -> {
                        bibleBooksViewModel.startTimer(
                            bibleTimerOption,
                            advanceChapter = advanceChapterWhileTimerRuns,
                        )
                        val presetMins = when (bibleTimerOption) {
                            BibleTimerOption.MIN_15 -> 15
                            BibleTimerOption.MIN_20 -> 20
                            BibleTimerOption.MIN_45 -> 45
                            BibleTimerOption.HOUR_1 -> 60
                            else -> null
                        }
                        if (presetMins != null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.bible_timer_started_minutes, presetMins),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                if (closeTimerSheet) showTimerSheet = false
            },
            showMainPlayerShimmer = listenMainPlayerShimmer,
            timerEndOfChapterCountMax = timerEndOfChapterCountMax,
            saveVerseText = saveTargetText,
            saveVerseReference = saveTargetReference,
            savedHeaderText = saveSheetHeaderText,
            timerRunning = timerRunning,
            timerRemainingMs = timerRemainingMs,
            collections = bibleCollections,
            onCreateCollection = onCreateBibleCollection,
            onSaveToCollection = { collectionId, cb ->
                if (saveTargetVerseId.isBlank()) {
                    cb(Result.failure(IllegalStateException("verse")))
                } else {
                    onSaveVerseToCollection(saveTargetVerseId, collectionId, cb)
                }
            },
            onSeek = { fraction ->
                bibleBooksViewModel.seekTo((fraction * listenUiDurationMs).toLong())
            },
        )

        BibleSaveToCollectionBottomSheet(
            visible = showSavePanel && !showListenPlayer && uiMode == BibleUiMode.VERSE_OVERVIEW,
            verseText = saveTargetText,
            verseReference = saveTargetReference,
            savedHeaderText = saveSheetHeaderText,
            collections = bibleCollections,
            onDismiss = { showSavePanel = false },
            onCreateCollection = onCreateBibleCollection,
            onSaveToCollection = { collectionId, cb ->
                if (saveTargetVerseId.isBlank()) {
                    cb(Result.failure(IllegalStateException("verse")))
                } else {
                    onSaveVerseToCollection(saveTargetVerseId, collectionId) { r ->
                        if (r.isSuccess) showSavePanel = false
                        cb(r)
                    }
                }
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
                        activeVerseFraction = activeVerseFraction,
                        listenBarTracksApiTimings = listenBarTracksApiTimings,
                        isPlaying = audioIsPlaying,
                        progress = listenProgress,
                        positionMs = listenPositionMs,
                        durationMs = listenUiDurationMs,
                        onClose = {
                            showCarMode = false
                            showListenPlayer = true
                        },
                        onPlayPause = { bibleBooksViewModel.togglePlayPause() },
                        onRewind30 = { bibleBooksViewModel.seekRelative(-30_000L) },
                        onSave = {
                            showCarMode = false
                            showListenPlayer = true
                            showSpeedSheet = false
                            showTimerSheet = false
                            saveVerseAndOpenBottomSheet(activeListenVerse)
                        },
                        onSeek = { fraction ->
                            bibleBooksViewModel.seekTo((fraction * listenUiDurationMs).toLong())
                        },
                        contentBottomPadding = contentBottomPadding,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (showSearchOverlay) {
            BibleSearchOverlay(
                versionCode = selectedBibleShortName,
                viewModel = bibleSearchViewModel,
                onClose = {
                    showSearchOverlay = false
                    bibleSearchViewModel.resetForClose()
                },
                onResultClick = { hit: BibleSearchHit ->
                    // Keep Bible audio and mini-bar session; search navigation should not interrupt playback.
                    showListenPlayer = false
                    showSpeedSheet = false
                    showTimerSheet = false
                    showSavePanel = false
                    showCarMode = false
                    showVerseActions = false
                    val bookMeta = booksState.books.firstOrNull { it.sortOrder == hit.bookNumber }
                    if (bookMeta != null) {
                        oldTestamentSelected = bookMeta.isOldTestament
                        selectedBook = BibleBookUi(
                            index = bookMeta.sortOrder,
                            title = bookMeta.name,
                            id = bookMeta.id,
                            chapterCount = bookMeta.chapterCount,
                        )
                    } else {
                        selectedBook = BibleBookUi(
                            index = hit.bookNumber,
                            title = hit.bookName,
                            id = "",
                            chapterCount = 1,
                        )
                    }
                    when {
                        hit.verseId.startsWith("book_") -> {
                            selectedChapter = null
                            selectedVerse = null
                            uiMode = BibleUiMode.CHAPTERS
                        }
                        hit.verseId.startsWith("chapter_") -> {
                            selectedChapter = hit.chapterNumber
                            selectedVerse = null
                            uiMode = BibleUiMode.VERSE_OVERVIEW
                        }
                        else -> {
                            selectedChapter = hit.chapterNumber
                            selectedVerse = hit.verseNumber
                            verseScrollToken = verseScrollToken + 1
                            uiMode = BibleUiMode.VERSE_OVERVIEW
                        }
                    }
                    showSearchOverlay = false
                    bibleSearchViewModel.resetForClose()
                },
                contentBottomPadding = contentBottomPadding,
            )
        }
    }
}

/**
 * Maps playback position to list index + fraction using API windows.
 *
 * When [actualFileDurationMs] differs from the API timeline end (`max end_ms`), we remap the
 * player position linearly into API time: `lookupMs = positionMs * apiEnd / actualFileDurationMs`.
 * That fixes backends where verse `end_ms` values are on a compressed scale but the MP3 matches
 * ExoPlayer’s reported length. If both lengths already match, no remap is applied.
 *
 * - Strict half-open window **[startMs, endMs)** on the (possibly remapped) timeline.
 * - Row index: if timing count matches verse count, use **playback order** (Nth timing → Nth verse row);
 *   else match `verse_number` to [VerseUi.number], then fall back to order.
 * - Gaps between windows keep the previous verse highlighted at full progress until the next start.
 */
private fun resolveListenVerseFromApiTimings(
    positionMs: Long,
    timings: List<BibleVerseTiming>,
    verses: List<VerseUi>,
    actualFileDurationMs: Long,
): Pair<Int, Float> {
    val sorted = timings.sortedBy { it.startMs }
    if (sorted.isEmpty() || verses.isEmpty()) return 0 to 0f

    val apiEndMs = sorted.maxOf { it.endMs }.coerceAtLeast(1L)
    val lookupMs = mapPlayerPositionToApiTimeline(
        positionMs = positionMs,
        apiTimelineEndMs = apiEndMs,
        actualFileDurationMs = actualFileDurationMs,
    )

    fun listIndexForTiming(ordinal: Int, timing: BibleVerseTiming): Int {
        if (sorted.size == verses.size) {
            return ordinal.coerceIn(0, verses.lastIndex)
        }
        val byNumber = verses.indexOfFirst { it.number == timing.verseNumber }
        if (byNumber >= 0) return byNumber
        return ordinal.coerceIn(0, verses.lastIndex)
    }

    if (lookupMs < sorted.first().startMs) {
        return listIndexForTiming(0, sorted.first()) to 0f
    }

    var lastFinished: BibleVerseTiming? = null
    var lastOrdinal = 0
    for ((ordinal, timing) in sorted.withIndex()) {
        if (lookupMs < timing.startMs) {
            val anchor = lastFinished ?: sorted.first()
            val ord = if (lastFinished == null) 0 else lastOrdinal
            return listIndexForTiming(ord, anchor) to if (lastFinished == null) 0f else 1f
        }
        if (lookupMs < timing.endMs) {
            val span = (timing.endMs - timing.startMs).coerceAtLeast(1L)
            val frac = ((lookupMs - timing.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            return listIndexForTiming(ordinal, timing) to frac
        }
        lastFinished = timing
        lastOrdinal = ordinal
    }

    val last = sorted.last()
    return listIndexForTiming(sorted.lastIndex, last) to 1f
}

private const val API_VS_FILE_DURATION_EPSILON_MS = 80L

/**
 * Converts ExoPlayer position (real file ms) into the coordinate system of API `start_ms`/`end_ms`.
 */
private fun mapPlayerPositionToApiTimeline(
    positionMs: Long,
    apiTimelineEndMs: Long,
    actualFileDurationMs: Long,
): Long {
    if (actualFileDurationMs <= 0L || apiTimelineEndMs <= 0L) return positionMs
    if (abs(actualFileDurationMs - apiTimelineEndMs) <= API_VS_FILE_DURATION_EPSILON_MS) {
        return positionMs
    }
    val scaled =
        (positionMs.toDouble() * apiTimelineEndMs.toDouble() / actualFileDurationMs.toDouble())
            .roundToLong()
    return scaled.coerceIn(0L, apiTimelineEndMs)
}

private fun isNetworkAvailable(context: android.content.Context): Boolean {
    val connectivityManager = context.getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

