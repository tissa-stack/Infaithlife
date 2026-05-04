package com.infaithlife.android.presentation.bible.screens

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseTiming
import com.infaithlife.android.data.bible.BiblePlaybackForegroundService
import com.infaithlife.android.data.payment.SubscriptionEntitlementRepository
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.presentation.bible.audio.BibleAudioPlayer
import com.infaithlife.android.presentation.bible.modal.BibleActiveTimerSelection
import com.infaithlife.android.presentation.bible.modal.BibleTimerOption
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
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
    private val dataStore: DataStore<Preferences>,
    private val subscriptionEntitlementRepository: SubscriptionEntitlementRepository,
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

    val miniPlayerTitle: StateFlow<String> = _uiState
        .map { state ->
            val bookNumber = state.audioBookNumber ?: return@map ""
            val chapter = state.audioChapterNumber ?: return@map ""
            val bookName = state.books.firstOrNull { it.sortOrder == bookNumber }?.name ?: "Bible"
            "$bookName $chapter"
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val miniPlayerSubtitle: StateFlow<String> = _uiState
        .map { state ->
            if (state.audioBookNumber == null || state.audioChapterNumber == null) return@map "InFaith"
            val version = booksCacheVersion?.ifBlank { "Bible" } ?: "Bible"
            "$version • Audio"
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "InFaith")

    private var timerJob: Job? = null
    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()
    private val _timerRemainingMs = MutableStateFlow<Long?>(null)
    val timerRemainingMs: StateFlow<Long?> = _timerRemainingMs.asStateFlow()

    private val _activeTimerSelection = MutableStateFlow<BibleActiveTimerSelection?>(null)
    val activeTimerSelection: StateFlow<BibleActiveTimerSelection?> = _activeTimerSelection.asStateFlow()

    /** Sleep timer: pause after N chapter boundaries (each [Player.STATE_ENDED]). */
    private var endOfChaptersTimerActive = false
    private var endOfChaptersRemaining = 0
    private var endOfChaptersAdvance: (() -> Unit)? = null

    /** Fixed-duration timer: advance to next chapter when current track ends while timer still has time left. */
    private var durationTimerAdvanceOnChapterEnd: (() -> Unit)? = null

    private var bibleChapterEngagementSession: BibleChapterEngagementSession? = null

    private val engagementViewJobs = CopyOnWriteArrayList<Job>()

    private val _audioPreviewEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val audioPreviewEnded: SharedFlow<Unit> = _audioPreviewEnded.asSharedFlow()

    private var previewGateSessionKey: String? = null
    private var previewGateEmitted: Boolean = false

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

    private val playbackMemoryHydrated = CompletableDeferred<Unit>()

    init {
        audioPlayer.onPlaybackEnded = {
            when {
                endOfChaptersTimerActive -> onEndOfChaptersTimerPlaybackEnded()
                durationTimerAdvanceOnChapterEnd != null -> onFixedDurationTimerChapterEnded()
            }
        }
        viewModelScope.launch {
            try {
                hydratePlaybackMemory()
            } finally {
                playbackMemoryHydrated.complete(Unit)
            }
        }
        viewModelScope.launch {
            audioPlayer.durationMs.collect { duration ->
                if (duration <= 0L) return@collect
                val resumeMs = pendingResumePositionMs ?: return@collect
                val safeSeek = resumeMs.coerceAtMost((duration - 1_000L).coerceAtLeast(0L))
                audioPlayer.seekTo(safeSeek)
                pendingResumePositionMs = null
                pendingResumeSpeed?.let {
                    audioPlayer.setSpeed(it)
                    pendingResumeSpeed = null
                }
            }
        }
        viewModelScope.launch {
            combine(audioPositionMs, audioPlayerReportedDurationMs, audioPlayer.playbackSpeed) { pos, dur, speed ->
                Triple(pos, dur, speed)
            }.collect { (positionMs, durationMs, speed) ->
                persistPlaybackMemory(positionMs, durationMs, speed)
            }
        }
        viewModelScope.launch {
            combine(
                audioPositionMs,
                subscriptionEntitlementRepository.hasFullAudio,
                _uiState,
            ) { pos, full, state -> Triple(pos, full, state) }
                .collect { (positionMs, fullAudio, state) ->
                    if (fullAudio) return@collect
                    val v = booksCacheVersion ?: return@collect
                    val bn = state.audioBookNumber ?: return@collect
                    val cn = state.audioChapterNumber ?: return@collect
                    val key = "$v|$bn|$cn"
                    if (key != previewGateSessionKey) {
                        previewGateSessionKey = key
                        previewGateEmitted = false
                    }
                    val endV1 = state.verseTimings.firstOrNull { it.verseNumber == 1 }?.endMs
                        ?: return@collect
                    if (positionMs < endV1 - 400L) {
                        previewGateEmitted = false
                        return@collect
                    }
                    if (!previewGateEmitted && positionMs >= endV1) {
                        previewGateEmitted = true
                        audioPlayer.pause()
                        _audioPreviewEnded.emit(Unit)
                    }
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
            clearActiveTimerSelection()
            return
        }
        val adv = endOfChaptersAdvance
        if (adv != null) {
            adv.invoke()
        } else {
            clearEndOfChaptersChain()
            clearActiveTimerSelection()
        }
    }

    private fun clearActiveTimerSelection() {
        _activeTimerSelection.value = null
    }

    /** Last version [loadBooks] / [ensureBooksForVersion] successfully targeted (for de-duping tab re-entry). */
    private var booksCacheVersion: String? = null
    private var pendingResumePositionMs: Long? = null
    private var pendingResumeSpeed: Float? = null
    private val playbackMemory = mutableMapOf<String, PlaybackMemorySnapshot>()
    private var lastMemoryPersistedAtMs: Long = 0L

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
                val memory = playbackMemory[memoryKey(versionCode, targetBook, targetChapter)]
                pendingResumePositionMs = memory?.lastTimeMs
                pendingResumeSpeed = memory?.speed
                audioPlayer.replay(
                    url = snap.audioUrl,
                    knownDurationMs = snap.audioDurationMs,
                    title = resolveLockscreenTitle(targetBook, targetChapter),
                    album = versionCode,
                )
                return@launch
            }

            val cacheKey = audioCacheKey(versionCode, targetBook, targetChapter)
            chapterAudioCache[cacheKey]?.let { cached ->
                val memory = playbackMemory[memoryKey(versionCode, targetBook, targetChapter)]
                pendingResumePositionMs = memory?.lastTimeMs
                pendingResumeSpeed = memory?.speed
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
                audioPlayer.replay(
                    url = cached.audioUrl,
                    knownDurationMs = cached.audioDurationMs,
                    title = resolveLockscreenTitle(targetBook, targetChapter),
                    album = versionCode,
                )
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
                    val memory = playbackMemory[memoryKey(versionCode, targetBook, targetChapter)]
                    pendingResumePositionMs = memory?.lastTimeMs
                    pendingResumeSpeed = memory?.speed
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
                    audioPlayer.prepare(
                        url = audio.audioUrl,
                        durationHintMs = audio.audioDurationMs,
                        title = resolveLockscreenTitle(targetBook, targetChapter),
                        album = versionCode,
                    )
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

    /**
     * Mini-bar transport behavior:
     * - If already playing -> pause.
     * - If paused/idle but a chapter session exists -> resume that session.
     */
    fun toggleMiniBarPlayPause() {
        if (audioPlayer.isPlaying.value) {
            audioPlayer.pause()
            return
        }
        val state = _uiState.value
        val book = state.audioBookNumber ?: return
        val chapter = state.audioChapterNumber ?: return
        val url = state.audioUrl
        if (url.isNotBlank() && audioPlayer.durationMs.value <= 0L) {
            // Rehydrate player pipeline if it got into idle while UI session still exists.
            audioPlayer.replay(
                url = url,
                knownDurationMs = state.audioDurationMs.coerceAtLeast(1L),
                title = resolveLockscreenTitle(book, chapter),
                album = booksCacheVersion,
            )
            return
        }
        audioPlayer.play()
    }

    /** Pauses playback without releasing the current chapter (used when leaving Bible or backgrounding). */
    fun pauseBibleAudio() {
        audioPlayer.pause()
    }

    fun skipBack15() = audioPlayer.seekRelative(-15_000L)

    fun skipForward15() = audioPlayer.seekRelative(15_000L)

    fun seekTo(positionMs: Long) = audioPlayer.seekTo(positionMs)

    fun seekRelative(deltaMs: Long) = audioPlayer.seekRelative(deltaMs)

    fun currentAudioPositionMs(): Long = audioPlayer.positionMs.value.coerceAtLeast(0L)

    fun setPlaybackSpeed(speed: Float) = audioPlayer.setSpeed(speed)

    /**
     * After process start, [hydratePlaybackMemory] runs first; then the shell calls this so non-premium
     * users do not resume from an invisible persisted position (mini-bar missing until opening Listen).
     * Premium signed-in users pass [allowPersistedResume] true so Home "Continue listening" still works.
     */
    suspend fun applyCrossSessionPlaybackMemoryPolicy(allowPersistedResume: Boolean) {
        playbackMemoryHydrated.await()
        if (allowPersistedResume) return
        clearAllPersistedPlaybackMemory()
    }

    fun clearAllPersistedPlaybackMemory() {
        playbackMemory.clear()
        pendingResumePositionMs = null
        pendingResumeSpeed = null
        val key = stringPreferencesKey("audio_playback_memory")
        viewModelScope.launch {
            dataStore.edit { prefs -> prefs[key] = "" }
        }
    }

    fun stopAudio(clearCurrentChapterResume: Boolean = false) {
        if (clearCurrentChapterResume) {
            clearCurrentChapterPlaybackMemory()
        }
        timerJob?.cancel()
        timerJob = null
        clearEndOfChaptersChain()
        _isTimerRunning.value = false
        _timerRemainingMs.value = null
        clearActiveTimerSelection()
        audioPlayer.stop()
        audioPlayer.resetSessionActivityToDefault()
        pendingResumePositionMs = null
        pendingResumeSpeed = null
        _uiState.update { s ->
            s.copy(
                audioBookNumber = null,
                audioChapterNumber = null,
                audioLoading = false,
                audioError = null,
                audioDurationMs = 0L,
                audioUrl = "",
                verseTimings = emptyList(),
            )
        }
    }

    private fun clearCurrentChapterPlaybackMemory() {
        val state = _uiState.value
        val bookNumber = state.audioBookNumber ?: return
        val chapterNumber = state.audioChapterNumber ?: return
        val suffix = "|$bookNumber|$chapterNumber"
        val removed = playbackMemory.keys.removeAll { it.endsWith(suffix) }
        if (!removed) return

        val key = stringPreferencesKey("audio_playback_memory")
        val encoded = playbackMemory.entries.joinToString(";") { (ctx, mem) ->
            "$ctx=${mem.lastTimeMs},${mem.durationMs},${mem.updatedAtEpochMs},${mem.speed}"
        }
        viewModelScope.launch {
            dataStore.edit { prefs ->
                if (encoded.isBlank()) {
                    prefs[key] = ""
                } else {
                    prefs[key] = encoded
                }
            }
        }
    }

    /** Skill-aligned "session exists" gate for mini-bar visibility. */
    fun hasMiniBarSession(): Boolean {
        val s = _uiState.value
        return s.audioBookNumber != null &&
            s.audioChapterNumber != null &&
            (
                s.audioLoading ||
                    s.audioUrl.isNotBlank() ||
                    audioPlayer.isPlaying.value ||
                    audioPlayer.durationMs.value > 0L ||
                    audioPlayer.positionMs.value > 0L
                )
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
            BibleTimerOption.OFF, BibleTimerOption.ON -> {
                clearActiveTimerSelection()
                return
            }
            BibleTimerOption.END_OF_CHAPTERS -> {
                val n = chaptersCount.coerceAtLeast(1)
                endOfChaptersRemaining = n
                endOfChaptersTimerActive = true
                endOfChaptersAdvance = advanceChapter
                _isTimerRunning.value = true
                _timerRemainingMs.value = null
                _activeTimerSelection.value = BibleActiveTimerSelection(
                    option = BibleTimerOption.END_OF_CHAPTERS,
                    endOfChaptersCount = n,
                )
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
            val customM = if (option == BibleTimerOption.CUSTOM) {
                (customMinutes ?: 30).coerceIn(1, 24 * 60)
            } else {
                null
            }
            _activeTimerSelection.value = BibleActiveTimerSelection(
                option = option,
                customMinutes = customM,
            )
            durationTimerAdvanceOnChapterEnd = advanceChapter
            _isTimerRunning.value = true
            _timerRemainingMs.value = pauseAfterMs
            updateTimerForegroundNotification(pauseAfterMs)
            timerJob = viewModelScope.launch {
                var remaining: Long = pauseAfterMs
                while (remaining > 0L) {
                    delay(1_000L)
                    if (audioPlayer.isPlaying.value) {
                        remaining = (remaining - 1_000L).coerceAtLeast(0L)
                        _timerRemainingMs.value = remaining
                        updateTimerForegroundNotification(remaining)
                    }
                }
                audioPlayer.pause()
                timerJob = null
                _isTimerRunning.value = false
                _timerRemainingMs.value = null
                clearActiveTimerSelection()
                BiblePlaybackForegroundService.stop(appContext)
            }
        }
    }

    private fun updateTimerForegroundNotification(remainingMs: Long) {
        val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
        val mm = totalSec / 60L
        val ss = totalSec % 60L
        val timerText = String.format("Timer remaining %02d:%02d", mm, ss)
        val state = _uiState.value
        val bookName = state.audioBookNumber?.let { bn ->
            state.books.firstOrNull { it.sortOrder == bn }?.name
        }.orEmpty()
        BiblePlaybackForegroundService.start(
            context = appContext,
            timerText = timerText,
            bookName = bookName,
            chapterNumber = state.audioChapterNumber ?: -1,
            isPlaying = audioPlayer.isPlaying.value,
            sessionToken = audioPlayer.sessionCompatToken(),
        )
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

    private fun resolveLockscreenTitle(bookNumber: Int, chapterNumber: Int): String {
        val bookName = _uiState.value.books.firstOrNull { it.sortOrder == bookNumber }?.name ?: "Bible"
        return "$bookName $chapterNumber"
    }

    private fun memoryKey(versionCode: String, bookNumber: Int, chapterNumber: Int): String =
        "${versionCode.trim()}|$bookNumber|$chapterNumber"

    private suspend fun hydratePlaybackMemory() {
        val key = stringPreferencesKey("audio_playback_memory")
        val raw = dataStore.data.first()[key].orEmpty()
        if (raw.isBlank()) return
        raw.split(";").forEach { chunk ->
            val kv = chunk.split("=")
            if (kv.size != 2) return@forEach
            val ctx = kv[0].trim()
            val pieces = kv[1].split(",")
            if (pieces.size < 4) return@forEach
            val last = pieces[0].toLongOrNull() ?: return@forEach
            val dur = pieces[1].toLongOrNull() ?: 0L
            val updated = pieces[2].toLongOrNull() ?: 0L
            val speed = pieces[3].toFloatOrNull() ?: 1f
            playbackMemory[ctx] = PlaybackMemorySnapshot(last, dur, updated, speed)
        }
    }

    private fun persistPlaybackMemory(positionMs: Long, durationMs: Long, speed: Float) {
        val bookNumber = _uiState.value.audioBookNumber ?: return
        val chapterNumber = _uiState.value.audioChapterNumber ?: return
        val versionCode = booksCacheVersion ?: return
        if (durationMs <= 0L) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastMemoryPersistedAtMs < 3_000L) return
        lastMemoryPersistedAtMs = now
        playbackMemory[memoryKey(versionCode, bookNumber, chapterNumber)] = PlaybackMemorySnapshot(
            lastTimeMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            updatedAtEpochMs = Instant.now().toEpochMilli(),
            speed = speed,
        )
        val key = stringPreferencesKey("audio_playback_memory")
        val encoded = playbackMemory.entries.joinToString(";") { (ctx, mem) ->
            "$ctx=${mem.lastTimeMs},${mem.durationMs},${mem.updatedAtEpochMs},${mem.speed}"
        }
        viewModelScope.launch {
            dataStore.edit { prefs -> prefs[key] = encoded }
        }
    }

    override fun onCleared() {
        super.onCleared()
        endBibleChapterEngagement(SystemClock.elapsedRealtime())
        timerJob?.cancel()
        clearEndOfChaptersChain()
        audioPlayer.release()
    }
}

private data class PlaybackMemorySnapshot(
    val lastTimeMs: Long,
    val durationMs: Long,
    val updatedAtEpochMs: Long,
    val speed: Float,
)
