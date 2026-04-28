package com.infaithlife.android.presentation.bible.screens

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseTiming
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.presentation.bible.audio.BibleAudioPlayer
import com.infaithlife.android.presentation.bible.modal.BibleTimerOption
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject

private data class BibleChapterEngagementSession(
    val bookNumber: Int,
    val chapterNumber: Int,
    val chapterId: String,
    val startedAtElapsedMs: Long,
)

/** In-memory session cache so revisiting a chapter skips API + loading shimmer (playback still streams the URL). */
private data class CachedChapterAudio(
    val audioUrl: String,
    val audioDurationMs: Long,
    val verseTimings: List<BibleVerseTiming>,
)

private const val MAX_CACHED_AUDIO_CHAPTERS = 48

data class BibleBooksUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val books: List<BibleBook> = emptyList(),
    /** `book_number` for which [chapters] / loading / error apply. */
    val chaptersBookNumber: Int? = null,
    val chaptersLoading: Boolean = false,
    val chaptersError: String? = null,
    val chapters: List<BibleChapter> = emptyList(),
    /** Book + chapter for which [chapterContentDetail] applies. */
    val chapterContentBookNumber: Int? = null,
    val chapterContentChapterNumber: Int? = null,
    val chapterContentLoading: Boolean = false,
    val chapterContentError: String? = null,
    val chapterContentDetail: BibleChapterDetail? = null,
    /** Book + chapter for which the audio fields apply. */
    val audioBookNumber: Int? = null,
    val audioChapterNumber: Int? = null,
    val audioLoading: Boolean = false,
    val audioError: String? = null,
    /** Actual playback duration from the audio player (updated once ready). */
    val audioDurationMs: Long = 0L,
    /** Remote URL of the loaded chapter audio — retained so the same chapter can be replayed without a re-fetch. */
    val audioUrl: String = "",
    /** Verse timing offsets used to drive the active-verse highlight. */
    val verseTimings: List<BibleVerseTiming> = emptyList(),
)

@HiltViewModel
class BibleBooksViewModel @Inject constructor(
    private val bibleRepository: BibleRepository,
    private val engagementRepository: EngagementRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BibleBooksUiState())
    val uiState: StateFlow<BibleBooksUiState> = _uiState.asStateFlow()

    val audioPlayer = BibleAudioPlayer(appContext, viewModelScope, "infaith_bible_listen")

    /**
     * Real playback position exposed separately so the seekbar doesn't trigger
     * a full BibleBooksUiState recomposition on every 200 ms tick.
     */
    val audioPositionMs: StateFlow<Long> = audioPlayer.positionMs
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    /** Combined audio-loading flag: ViewModel is loading metadata OR player is buffering. */
    val audioIsLoading: StateFlow<Boolean> = combine(
        _uiState,
        audioPlayer.isLoading,
    ) { state, playerLoading ->
        state.audioLoading || playerLoading
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val audioIsPlaying: StateFlow<Boolean> = audioPlayer.isPlaying
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Decoded file length from ExoPlayer (ground truth); may differ from API `audio_duration_ms`. */
    val audioPlayerReportedDurationMs: StateFlow<Long> = audioPlayer.durationMs
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val audioPlayerError: StateFlow<String?> = audioPlayer.error
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var timerJob: Job? = null
    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()
    private val _timerRemainingMs = MutableStateFlow<Long?>(null)
    val timerRemainingMs: StateFlow<Long?> = _timerRemainingMs.asStateFlow()

    /** Sleep timer: pause after N chapter boundaries (each [Player.STATE_ENDED]). */
    private var endOfChaptersTimerActive = false
    private var endOfChaptersRemaining = 0
    private var endOfChaptersAdvance: (() -> Unit)? = null

    /** Fixed-duration timer: advance to next chapter when current track ends while timer still has time left. */
    private var durationTimerAdvanceOnChapterEnd: (() -> Unit)? = null

    private var bibleChapterEngagementSession: BibleChapterEngagementSession? = null

    private val engagementViewJobs = CopyOnWriteArrayList<Job>()

    /** LRU by access order — bounded so long browsing sessions do not grow without limit. */
    private val chapterAudioCache =
        object : LinkedHashMap<String, CachedChapterAudio>(
            MAX_CACHED_AUDIO_CHAPTERS + 1,
            0.75f,
            true,
        ) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedChapterAudio>): Boolean =
                size > MAX_CACHED_AUDIO_CHAPTERS
        }

    init {
        audioPlayer.onPlaybackEnded = {
            when {
                endOfChaptersTimerActive -> onEndOfChaptersTimerPlaybackEnded()
                durationTimerAdvanceOnChapterEnd != null -> onFixedDurationTimerChapterEnded()
            }
        }
    }

    private fun onFixedDurationTimerChapterEnded() {
        val adv = durationTimerAdvanceOnChapterEnd ?: return
        if (timerJob == null) return
        if (!_isTimerRunning.value) return
        val remaining = _timerRemainingMs.value ?: return
        if (remaining <= 0L) return
        adv.invoke()
    }

    private fun audioCacheKey(versionCode: String, bookNumber: Int, chapterNumber: Int): String =
        "${versionCode.trim()}|$bookNumber|$chapterNumber"

    /** True if this chapter's audio metadata was loaded earlier in this session (replay without fetch/shimmer). */
    fun hasChapterAudioCached(versionCode: String, bookNumber: Int, chapterNumber: Int): Boolean {
        val key = audioCacheKey(versionCode, bookNumber, chapterNumber)
        // Use get() so access-order LRU sees this as recently used.
        return chapterAudioCache[key] != null
    }

    private fun clearEndOfChaptersChain() {
        endOfChaptersTimerActive = false
        endOfChaptersRemaining = 0
        endOfChaptersAdvance = null
        durationTimerAdvanceOnChapterEnd = null
        if (timerJob == null) {
            _isTimerRunning.value = false
            _timerRemainingMs.value = null
        }
    }

    private fun onEndOfChaptersTimerPlaybackEnded() {
        if (!endOfChaptersTimerActive) return
        endOfChaptersRemaining--
        if (endOfChaptersRemaining <= 0) {
            clearEndOfChaptersChain()
            audioPlayer.pause()
            _isTimerRunning.value = false
            _timerRemainingMs.value = null
            return
        }
        val adv = endOfChaptersAdvance
        if (adv != null) {
            adv.invoke()
        } else {
            clearEndOfChaptersChain()
        }
    }

    /** Last version [loadBooks] / [ensureBooksForVersion] successfully targeted (for de-duping tab re-entry). */
    private var booksCacheVersion: String? = null

    /**
     * Loads books for [versionCode] only if not already cached for that version (avoids empty-list blink when
     * returning to the Bible tab). Use [loadBooks] for a forced refresh (e.g. retry).
     */
    fun ensureBooksForVersion(versionCode: String) {
        viewModelScope.launch {
            val v = versionCode.trim()
            if (v.isEmpty()) return@launch
            val snap = _uiState.value
            if (booksCacheVersion == v && snap.books.isNotEmpty() && snap.loadError == null) {
                return@launch
            }
            loadBooks(v)
        }
    }

    fun loadBooks(versionCode: String) {
        viewModelScope.launch {
            val v = versionCode.trim()
            val snap = _uiState.value
            if (booksCacheVersion == v && snap.books.isNotEmpty() && snap.loadError == null) {
                return@launch
            }
            booksCacheVersion = v
            _uiState.update { s ->
                s.copy(
                    isLoading = true,
                    loadError = null,
                )
            }
            bibleRepository.listBooks(v).fold(
                onSuccess = { books ->
                    _uiState.update { s ->
                        s.copy(
                            isLoading = false,
                            loadError = null,
                            books = books,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { s ->
                        s.copy(
                            isLoading = false,
                            loadError = e.userMessage(appContext),
                        )
                    }
                },
            )
        }
    }

    /**
     * Loads chapter list for a book (verse counts, audio URLs).
     *
     * @param preserveChapterContent When true, does not clear [BibleBooksUiState.chapterContentDetail] or
     *   related fields — use when opening verse view directly (e.g. search) so text load is not wiped.
     */
    fun loadChapters(
        versionCode: String,
        bookNumber: Int,
        preserveChapterContent: Boolean = false,
    ) {
        viewModelScope.launch {
            val targetBook = bookNumber
            val before = _uiState.value
            if (before.chaptersBookNumber == targetBook &&
                before.chapters.isNotEmpty() &&
                before.chaptersError == null
            ) {
                return@launch
            }
            if (preserveChapterContent &&
                before.chaptersBookNumber == targetBook &&
                before.chapters.isNotEmpty() &&
                !before.chaptersLoading
            ) {
                return@launch
            }
            _uiState.update { s ->
                val cleared = s.copy(
                    chaptersBookNumber = targetBook,
                    chaptersLoading = true,
                    chaptersError = null,
                )
                if (preserveChapterContent) {
                    cleared
                } else {
                    cleared.copy(
                        chapterContentBookNumber = null,
                        chapterContentChapterNumber = null,
                        chapterContentLoading = false,
                        chapterContentError = null,
                        chapterContentDetail = null,
                    )
                }
            }
            bibleRepository.listChapters(bookNumber = targetBook, versionCode = versionCode).fold(
                onSuccess = { list ->
                    _uiState.update { s ->
                        if (s.chaptersBookNumber != targetBook) return@update s
                        s.copy(
                            chaptersLoading = false,
                            chaptersError = null,
                            chapters = list,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { s ->
                        if (s.chaptersBookNumber != targetBook) return@update s
                        s.copy(
                            chaptersLoading = false,
                            chaptersError = e.userMessage(appContext),
                        )
                    }
                },
            )
        }
    }

    fun loadChapterContent(versionCode: String, bookNumber: Int, chapterNumber: Int) {
        viewModelScope.launch {
            val targetBook = bookNumber
            val targetChapter = chapterNumber
            val before = _uiState.value
            if (before.chapterContentBookNumber == targetBook &&
                before.chapterContentChapterNumber == targetChapter &&
                before.chapterContentDetail != null &&
                before.chapterContentError == null
            ) {
                return@launch
            }
            _uiState.update { s ->
                s.copy(
                    chapterContentBookNumber = targetBook,
                    chapterContentChapterNumber = targetChapter,
                    chapterContentLoading = true,
                    chapterContentError = null,
                )
            }
            bibleRepository.getChapter(
                bookNumber = targetBook,
                chapterNumber = targetChapter,
                versionCode = versionCode,
            ).fold(
                onSuccess = { detail ->
                    _uiState.update { s ->
                        if (s.chapterContentBookNumber != targetBook ||
                            s.chapterContentChapterNumber != targetChapter
                        ) {
                            return@update s
                        }
                        s.copy(
                            chapterContentLoading = false,
                            chapterContentError = null,
                            chapterContentDetail = detail,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { s ->
                        if (s.chapterContentBookNumber != targetBook ||
                            s.chapterContentChapterNumber != targetChapter
                        ) {
                            return@update s
                        }
                        s.copy(
                            chapterContentLoading = false,
                            chapterContentError = e.userMessage(appContext),
                            chapterContentDetail = null,
                        )
                    }
                },
            )
        }
    }

    fun loadChapterAudio(versionCode: String, bookNumber: Int, chapterNumber: Int) {
        viewModelScope.launch {
            val targetBook = bookNumber
            val targetChapter = chapterNumber
            val snap = _uiState.value

            // Same chapter already loaded and metadata intact — replay from the start without
            // triggering the shimmer or a redundant network round-trip.
            if (snap.audioBookNumber == targetBook &&
                snap.audioChapterNumber == targetChapter &&
                !snap.audioLoading &&
                snap.audioError == null &&
                snap.audioDurationMs > 0L &&
                snap.audioUrl.isNotBlank()
            ) {
                audioPlayer.replay(snap.audioUrl, snap.audioDurationMs)
                return@launch
            }

            val cacheKey = audioCacheKey(versionCode, targetBook, targetChapter)
            chapterAudioCache[cacheKey]?.let { cached ->
                _uiState.update { s ->
                    s.copy(
                        audioBookNumber = targetBook,
                        audioChapterNumber = targetChapter,
                        audioLoading = false,
                        audioError = null,
                        audioDurationMs = cached.audioDurationMs,
                        audioUrl = cached.audioUrl,
                        verseTimings = cached.verseTimings,
                    )
                }
                audioPlayer.replay(cached.audioUrl, cached.audioDurationMs)
                return@launch
            }

            audioPlayer.stop()
            _uiState.update { s ->
                s.copy(
                    audioBookNumber = targetBook,
                    audioChapterNumber = targetChapter,
                    audioLoading = true,
                    audioError = null,
                    audioDurationMs = 0L,
                    audioUrl = "",
                    verseTimings = emptyList(),
                )
            }
            bibleRepository.getChapterAudio(
                bookNumber = targetBook,
                chapterNumber = targetChapter,
                versionCode = versionCode,
            ).fold(
                onSuccess = { audio ->
                    chapterAudioCache[audioCacheKey(versionCode, targetBook, targetChapter)] =
                        CachedChapterAudio(
                            audioUrl = audio.audioUrl,
                            audioDurationMs = audio.audioDurationMs,
                            verseTimings = audio.verseTimings,
                        )
                    _uiState.update { s ->
                        if (s.audioBookNumber != targetBook || s.audioChapterNumber != targetChapter) {
                            return@update s
                        }
                        s.copy(
                            audioLoading = false,
                            audioError = null,
                            audioDurationMs = audio.audioDurationMs,
                            audioUrl = audio.audioUrl,
                            verseTimings = audio.verseTimings,
                        )
                    }
                    audioPlayer.prepare(audio.audioUrl, audio.audioDurationMs)
                },
                onFailure = { e ->
                    _uiState.update { s ->
                        if (s.audioBookNumber != targetBook || s.audioChapterNumber != targetChapter) {
                            return@update s
                        }
                        s.copy(
                            audioLoading = false,
                            audioError = e.userMessage(appContext),
                            audioDurationMs = 0L,
                            audioUrl = "",
                        )
                    }
                },
            )
        }
    }

    fun retryChapterAudio(versionCode: String, bookNumber: Int, chapterNumber: Int) =
        loadChapterAudio(versionCode, bookNumber, chapterNumber)

    // ---- Playback controls (forwarded to the player) --------------------------------

    fun togglePlayPause() = audioPlayer.togglePlayPause()

    /** Pauses playback without releasing the current chapter (used when leaving Bible or backgrounding). */
    fun pauseBibleAudio() {
        audioPlayer.pause()
    }

    fun skipBack15() = audioPlayer.seekRelative(-15_000L)

    fun skipForward15() = audioPlayer.seekRelative(15_000L)

    fun seekTo(positionMs: Long) = audioPlayer.seekTo(positionMs)

    fun seekRelative(deltaMs: Long) = audioPlayer.seekRelative(deltaMs)

    fun setPlaybackSpeed(speed: Float) = audioPlayer.setSpeed(speed)

    fun stopAudio() {
        timerJob?.cancel()
        timerJob = null
        clearEndOfChaptersChain()
        _isTimerRunning.value = false
        _timerRemainingMs.value = null
        audioPlayer.stop()
    }

    // ---- Timer -----------------------------------------------------------------------

    /**
     * Start (or restart) the sleep timer.
     * - Fixed-duration options pause playback after the given ms have elapsed. While the timer still has
     *   time remaining, finishing the current chapter advances to the next via [advanceChapter].
     * - [BibleTimerOption.END_OF_CHAPTERS] pauses after [chaptersCount] chapter boundaries
     *   (current chapter counts as the first); uses [advanceChapter] to load the next chapter.
     * - [BibleTimerOption.OFF] cancels any running timer.
     */
    fun startTimer(
        option: BibleTimerOption,
        chaptersCount: Int = 1,
        /** Used when [option] is [BibleTimerOption.CUSTOM]; clamped 1…1440 minutes. */
        customMinutes: Int? = null,
        /** Next chapter when a chapter ends under END_OF_CHAPTERS or a fixed-duration timer with time left. */
        advanceChapter: (() -> Unit)? = null,
    ) {
        timerJob?.cancel()
        timerJob = null
        clearEndOfChaptersChain()
        _isTimerRunning.value = false
        _timerRemainingMs.value = null

        when (option) {
            BibleTimerOption.OFF -> return
            BibleTimerOption.ON -> return
            BibleTimerOption.END_OF_CHAPTERS -> {
                val n = chaptersCount.coerceAtLeast(1)
                endOfChaptersRemaining = n
                endOfChaptersTimerActive = true
                endOfChaptersAdvance = advanceChapter
                _isTimerRunning.value = true
                _timerRemainingMs.value = null
                return
            }
            else -> Unit
        }

        val pauseAfterMs: Long? = when (option) {
            BibleTimerOption.MIN_15 -> 15 * 60_000L
            BibleTimerOption.MIN_20 -> 20 * 60_000L
            BibleTimerOption.MIN_45 -> 45 * 60_000L
            BibleTimerOption.HOUR_1 -> 60 * 60_000L
            BibleTimerOption.CUSTOM -> {
                val m = (customMinutes ?: 30).coerceIn(1, 24 * 60)
                m * 60_000L
            }
            else -> null
        }

        if (pauseAfterMs != null) {
            durationTimerAdvanceOnChapterEnd = advanceChapter
            _isTimerRunning.value = true
            _timerRemainingMs.value = pauseAfterMs
            timerJob = viewModelScope.launch {
                var remaining: Long = pauseAfterMs
                while (remaining > 0L) {
                    delay(1_000L)
                    if (audioPlayer.isPlaying.value) {
                        remaining = (remaining - 1_000L).coerceAtLeast(0L)
                        _timerRemainingMs.value = remaining
                    }
                }
                audioPlayer.pause()
                timerJob = null
                _isTimerRunning.value = false
                _timerRemainingMs.value = null
            }
        }
    }

    // ---- Retries / misc --------------------------------------------------------------

    fun retry(versionCode: String) {
        booksCacheVersion = null
        loadBooks(versionCode)
    }

    fun retryChapters(versionCode: String, bookNumber: Int) = loadChapters(versionCode, bookNumber)

    fun retryChapterContent(versionCode: String, bookNumber: Int, chapterNumber: Int) =
        loadChapterContent(versionCode, bookNumber, chapterNumber)

    fun saveVerse(verseId: String, note: String = "", onComplete: ((Result<Unit>) -> Unit)? = null) {
        viewModelScope.launch {
            val result = bibleRepository.saveVerse(verseId = verseId, note = note)
            onComplete?.invoke(result)
        }
    }

    /**
     * Tracks time on the verse-reading screen (read or listen) per bible chapter UUID.
     * Call with `(null, null, null)` when leaving the reading view or the Bible screen.
     */
    fun onBibleReadingEngagement(
        bookNumber: Int?,
        chapterNumber: Int?,
        chapterContentId: String?,
    ) {
        val now = SystemClock.elapsedRealtime()
        val b = bookNumber
        val c = chapterNumber
        val id = chapterContentId?.trim()?.takeIf { it.isNotEmpty() }

        if (b == null || c == null) {
            endBibleChapterEngagement(now)
            return
        }

        if (id == null) {
            val s = bibleChapterEngagementSession
            if (s != null && (s.bookNumber != b || s.chapterNumber != c)) {
                endBibleChapterEngagement(now)
            }
            return
        }

        val s = bibleChapterEngagementSession
        if (s == null) {
            bibleChapterEngagementSession = BibleChapterEngagementSession(b, c, id, now)
            return
        }
        if (s.bookNumber != b || s.chapterNumber != c || s.chapterId != id) {
            endBibleChapterEngagement(now)
            bibleChapterEngagementSession = BibleChapterEngagementSession(b, c, id, now)
        }
    }

    fun flushBibleReadingEngagement() {
        onBibleReadingEngagement(null, null, null)
    }

    /**
     * Blocks until in-flight bible chapter `POST /engagement/view` calls finish (or [timeoutMs]).
     * Call before refreshing Profile activity so counts include the session just left.
     */
    suspend fun awaitPendingEngagementViewUploads(timeoutMs: Long = 5_000L) {
        val pending = engagementViewJobs.toList()
        if (pending.isEmpty()) return
        withTimeoutOrNull(timeoutMs) {
            pending.forEach { it.join() }
        }
    }

    fun reportBibleVerseShared(verseId: String) {
        val trimmed = verseId.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            engagementRepository.recordContentShare(
                contentType = EngagementRepository.CONTENT_TYPE_BIBLE_VERSE,
                contentId = trimmed,
                channel = EngagementRepository.SHARE_CHANNEL_SYSTEM,
            )
        }
    }

    private fun endBibleChapterEngagement(nowElapsedMs: Long) {
        val s = bibleChapterEngagementSession ?: return
        bibleChapterEngagementSession = null
        val elapsed = nowElapsedMs - s.startedAtElapsedMs
        if (elapsed < 500L) return
        val durationSec = (elapsed / 1000L).coerceAtLeast(1L)
        val chapterId = s.chapterId
        val job = viewModelScope.launch {
            engagementRepository.recordContentView(
                contentType = EngagementRepository.CONTENT_TYPE_BIBLE_CHAPTER,
                contentId = chapterId,
                durationSec = durationSec,
            )
        }
        engagementViewJobs.add(job)
        job.invokeOnCompletion { engagementViewJobs.remove(job) }
    }

    override fun onCleared() {
        super.onCleared()
        endBibleChapterEngagement(SystemClock.elapsedRealtime())
        timerJob?.cancel()
        clearEndOfChaptersChain()
        audioPlayer.release()
    }
}
