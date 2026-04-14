package com.infaithlife.android.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.data.local.VerseCollectionsLocalStore
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.SavedVerse
import com.infaithlife.android.presentation.bible.audio.BibleAudioPlayer
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val bibleRepository: BibleRepository,
    private val sessionRepository: SessionRepository,
    private val verseCollectionsLocalStore: VerseCollectionsLocalStore,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val audioPlayer = BibleAudioPlayer(appContext, viewModelScope)
    private val audioFetchInFlight = mutableSetOf<String>()
    private val _activeSavedVerseId = MutableStateFlow<String?>(null)
    private val _savedVersePlayback = MutableStateFlow(SavedVersePlaybackUi())
    val savedVersePlayback: StateFlow<SavedVersePlaybackUi> = _savedVersePlayback.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                sessionRepository.observeUserProfile(),
                sessionRepository.observeIsGuest(),
            ) { profile, guest -> profile to guest }
                .distinctUntilChanged()
                .collect { (profile, guest) ->
                    _uiState.update {
                        it.copy(
                            googleProfile = profile,
                            isGuest = guest,
                            profileLoading = false,
                        )
                    }
                    syncVerseCollectionIdsFromServer()
                }
        }
        viewModelScope.launch {
            combine(
                audioPlayer.positionMs,
                audioPlayer.durationMs,
                audioPlayer.isPlaying,
                _activeSavedVerseId,
            ) { pos, dur, playing, verseId ->
                SavedVersePlaybackUi(
                    activeVerseId = verseId,
                    positionMs = pos,
                    durationMs = dur,
                    isPlaying = playing,
                )
            }.collect { _savedVersePlayback.value = it }
        }
        viewModelScope.launch {
            verseCollectionsLocalStore.collectionIds.collectLatest { ids ->
                refreshVerseCollectionsFromIds(ids)
            }
        }
        refreshSavedVersesPreview()
    }

    /**
     * Logout clears DataStore including locally remembered collection UUIDs. Reload id list from
     * the API so save / saved-verses UIs match server state (avoids "already exists" with empty UI).
     * Also runs when the session/profile updates (e.g. OAuth from the main graph).
     */
    private suspend fun syncVerseCollectionIdsFromServer() {
        bibleRepository.listMyCollections().onSuccess { collections ->
            val serverIds = collections.map { it.id }.toSet()
            val existing = verseCollectionsLocalStore.collectionIds.first()
            verseCollectionsLocalStore.replaceCollectionIds(serverIds.union(existing.toSet()))
        }
    }

    fun confirmLogout() {
        viewModelScope.launch {
            _uiState.update { it.copy(logoutInProgress = true, logoutError = null) }
            runCatching { authRepository.logout() }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            logoutError = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                                ?: appContext.getString(R.string.profile_logout_failed),
                        )
                    }
                }
            _events.send(ProfileEvent.SignedOut)
            _uiState.update { it.copy(logoutInProgress = false) }
        }
    }

    fun consumeLogoutError() {
        _uiState.update { it.copy(logoutError = null) }
    }

    fun refreshSavedVersesPreview() {
        viewModelScope.launch {
            _uiState.update { it.copy(savedVersesPreviewLoading = true, savedVersesError = null) }
            bibleRepository.listSavedVerses(page = 1, perPage = 1, sort = "newest")
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            latestSavedVerse = page.items.firstOrNull()?.toListEntry(),
                            savedVersesTotalCount = page.total.coerceAtLeast(0),
                            savedVersesPreviewLoading = false,
                            savedVersesError = null,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            savedVersesPreviewLoading = false,
                            savedVersesError = e.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                                ?: appContext.getString(R.string.bible_verses_load_error),
                        )
                    }
                }
        }
    }

    fun loadAllSavedVerses() {
        val current = _uiState.value
        loadSavedVersesWithFilters(
            search = current.savedVersesSearchQuery,
            filters = current.savedVersesFilters,
        )
    }

    fun setSavedVersesSearchQuery(query: String) {
        _uiState.update { it.copy(savedVersesSearchQuery = query) }
        loadSavedVersesWithFilters(
            search = query,
            filters = _uiState.value.savedVersesFilters,
        )
    }

    fun applySavedVersesFilters(filters: SavedVersesFilters) {
        _uiState.update { it.copy(savedVersesFilters = filters) }
        loadSavedVersesWithFilters(
            search = _uiState.value.savedVersesSearchQuery,
            filters = filters,
        )
    }

    fun ensureVerseAudioLoaded(verseId: String) {
        if (verseId.isBlank()) return
        val snap = _uiState.value.savedVerseAudio[verseId]
        if (snap?.loading == true) return
        if (snap != null && !snap.loading) return
        if (!audioFetchInFlight.add(verseId)) return
        viewModelScope.launch {
            try {
                _uiState.update { s ->
                    val prev = s.savedVerseAudio[verseId] ?: SavedVerseAudioUiState()
                    s.copy(savedVerseAudio = s.savedVerseAudio + (verseId to prev.copy(loading = true)))
                }
                bibleRepository.getVerseAudio(verseId).fold(
                    onSuccess = { audio ->
                        val url = audio.audioUrl?.takeIf { it.isNotBlank() }
                        _uiState.update { s ->
                            s.copy(
                                savedVerseAudio = s.savedVerseAudio + (
                                    verseId to SavedVerseAudioUiState(
                                        url = url,
                                        durationMs = audio.durationMs,
                                        loading = false,
                                    )
                                ),
                            )
                        }
                    },
                    onFailure = {
                        _uiState.update { s ->
                            s.copy(
                                savedVerseAudio = s.savedVerseAudio + (
                                    verseId to SavedVerseAudioUiState(
                                        url = null,
                                        durationMs = 0L,
                                        loading = false,
                                    )
                                ),
                            )
                        }
                    },
                )
            } finally {
                audioFetchInFlight.remove(verseId)
            }
        }
    }

    fun toggleSavedVersePlayback(verseId: String) {
        val audio = _uiState.value.savedVerseAudio[verseId] ?: return
        val url = audio.url ?: return
        if (_activeSavedVerseId.value == verseId) {
            audioPlayer.togglePlayPause()
        } else {
            _activeSavedVerseId.value = verseId
            audioPlayer.prepare(url, audio.durationMs)
        }
    }

    fun createVerseCollection(name: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(collectionsMutating = true) }
            val result = bibleRepository.createCollection(name = name, description = "")
            result.onSuccess { created ->
                verseCollectionsLocalStore.rememberCollectionId(created.id)
            }
            _uiState.update { it.copy(collectionsMutating = false) }
            onResult(result.map { it.id })
        }
    }

    fun addVerseToCollection(
        collectionId: String,
        verseId: String,
        note: String = "",
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(collectionsMutating = true) }
            val r = bibleRepository.addVerseToCollection(
                collectionId = collectionId,
                verseId = verseId,
                note = note,
            )
            _uiState.update { it.copy(collectionsMutating = false) }
            onResult(r)
        }
    }

    fun openCollectionDetail(collection: BibleCollectionItem) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    openCollectionDetail = collection,
                    collectionDetailLoading = true,
                    collectionDetailError = null,
                    collectionDetailVerses = emptyList(),
                )
            }
            bibleRepository.getCollectionDetail(collection.id).fold(
                onSuccess = { detail ->
                    _uiState.update {
                        it.copy(
                            openCollectionDetail = BibleCollectionItem(
                                id = detail.id,
                                name = detail.name,
                                previewVerseText = collection.previewVerseText,
                                previewVerseReference = collection.previewVerseReference,
                            ),
                            collectionDetailVerses = detail.verses.map { v -> v.toListEntry() },
                            collectionDetailLoading = false,
                            collectionDetailError = null,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            collectionDetailLoading = false,
                            collectionDetailError = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                                ?: appContext.getString(R.string.bible_verses_load_error),
                        )
                    }
                },
            )
        }
    }

    fun closeCollectionDetail() {
        _uiState.update {
            it.copy(
                openCollectionDetail = null,
                collectionDetailVerses = emptyList(),
                collectionDetailLoading = false,
                collectionDetailError = null,
                collectionDetailMutating = false,
            )
        }
    }

    fun removeVerseFromCollection(verseId: String) {
        val collectionId = _uiState.value.openCollectionDetail?.id ?: return
        if (verseId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(collectionDetailMutating = true, collectionDetailError = null) }
            bibleRepository.removeVerseFromCollection(collectionId, verseId).fold(
                onSuccess = {
                    _uiState.update { s ->
                        s.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = null,
                            collectionDetailVerses = s.collectionDetailVerses.filterNot { it.verseId == verseId },
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                                ?: appContext.getString(R.string.profile_collection_action_failed),
                        )
                    }
                },
            )
        }
    }

    fun deleteOpenCollection() {
        val open = _uiState.value.openCollectionDetail ?: return
        val id = open.id
        viewModelScope.launch {
            _uiState.update { it.copy(collectionDetailMutating = true, collectionDetailError = null) }
            bibleRepository.deleteCollection(id).fold(
                onSuccess = {
                    verseCollectionsLocalStore.removeCollectionId(id)
                    _uiState.update {
                        it.copy(
                            openCollectionDetail = null,
                            collectionDetailVerses = emptyList(),
                            collectionDetailMutating = false,
                            collectionDetailError = null,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                                ?: appContext.getString(R.string.profile_collection_action_failed),
                        )
                    }
                },
            )
        }
    }

    fun addVersesToCollection(
        collectionId: String,
        verseIds: List<String>,
        note: String = "",
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            if (verseIds.isEmpty()) {
                onResult(Result.success(Unit))
                return@launch
            }
            _uiState.update { it.copy(collectionsMutating = true) }
            for (vid in verseIds) {
                val r = bibleRepository.addVerseToCollection(collectionId, vid, note)
                if (r.isFailure) {
                    _uiState.update { it.copy(collectionsMutating = false) }
                    onResult(r)
                    return@launch
                }
            }
            _uiState.update { it.copy(collectionsMutating = false) }
            onResult(Result.success(Unit))
        }
    }

    private suspend fun refreshVerseCollectionsFromIds(ids: List<String>) {
        if (ids.isEmpty()) {
            _uiState.update {
                it.copy(
                    verseCollections = emptyList(),
                    collectionsLoading = false,
                )
            }
            return
        }
        _uiState.update { it.copy(collectionsLoading = true) }
        val rows = mutableListOf<Pair<BibleCollectionItem, String>>()
        for (id in ids) {
            bibleRepository.getCollectionDetail(id).fold(
                onSuccess = { c ->
                    val (previewText, previewRef) = firstVersePreviewForList(c)
                    rows += BibleCollectionItem(
                        id = c.id,
                        name = c.name,
                        previewVerseText = previewText,
                        previewVerseReference = previewRef,
                    ) to c.updatedAt
                },
                onFailure = {
                    rows += BibleCollectionItem(
                        id = id,
                        name = appContext.getString(R.string.profile_collection_list_placeholder),
                    ) to ""
                },
            )
        }
        val sorted = rows.sortedByDescending { it.second }.map { it.first }
        _uiState.update {
            it.copy(verseCollections = sorted, collectionsLoading = false)
        }
    }

    fun unsaveVerse(verseId: String) {
        viewModelScope.launch {
            if (verseId.isBlank()) return@launch
            if (_activeSavedVerseId.value == verseId) {
                audioPlayer.stop()
                _activeSavedVerseId.value = null
            }
            val before = _uiState.value
            val updatedList = before.allSavedVerses.filterNot { it.verseId == verseId }
            _uiState.update {
                it.copy(
                    savedVersesMutating = true,
                    savedVerseAudio = it.savedVerseAudio - verseId,
                    allSavedVerses = updatedList,
                    latestSavedVerse = if (it.latestSavedVerse?.verseId == verseId) {
                        updatedList.firstOrNull()
                    } else {
                        it.latestSavedVerse
                    },
                    savedVersesTotalCount = (it.savedVersesTotalCount - 1).coerceAtLeast(0),
                )
            }
            val result = bibleRepository.unsaveVerse(verseId)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        savedVersesMutating = false,
                        savedVersesError = result.exceptionOrNull()?.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                            ?: appContext.getString(R.string.profile_logout_failed),
                    )
                }
                loadAllSavedVerses()
                refreshSavedVersesPreview()
            } else {
                _uiState.update { it.copy(savedVersesMutating = false) }
                refreshSavedVersesPreview()
            }
        }
    }

    private fun loadSavedVersesWithFilters(search: String, filters: SavedVersesFilters) {
        viewModelScope.launch {
            _uiState.update { it.copy(allSavedVersesLoading = true, savedVersesError = null) }
            val collected = mutableListOf<SavedVerseListEntry>()
            var pageNumber = 1
            var totalPages = 1
            while (pageNumber <= totalPages) {
                val result = bibleRepository.listSavedVerses(
                    page = pageNumber,
                    perPage = 100,
                    search = search.trim().ifBlank { null },
                    languageCode = filters.languageCode,
                    versionCode = filters.versionCode,
                    chapterNumber = filters.chapterNumber,
                    sort = "newest",
                )
                if (result.isFailure) {
                    _uiState.update {
                        it.copy(
                            allSavedVersesLoading = false,
                            savedVersesError = result.exceptionOrNull()?.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                                ?: appContext.getString(R.string.bible_verses_load_error),
                        )
                    }
                    return@launch
                }
                val page = result.getOrThrow()
                totalPages = page.totalPages.coerceAtLeast(1)
                collected += page.items.map { it.toListEntry() }
                pageNumber++
            }
            _uiState.update {
                it.copy(
                    allSavedVerses = collected,
                    allSavedVersesLoading = false,
                    savedVersesError = null,
                )
            }
        }
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }
}

data class ProfileUiState(
    val logoutInProgress: Boolean = false,
    val logoutError: String? = null,
    val googleProfile: GoogleProfileSnapshot = GoogleProfileSnapshot.Empty,
    val isGuest: Boolean = false,
    /** True until first user profile + guest flags are read from DataStore. */
    val profileLoading: Boolean = true,
    val latestSavedVerse: SavedVerseListEntry? = null,
    val allSavedVerses: List<SavedVerseListEntry> = emptyList(),
    val savedVersesPreviewLoading: Boolean = false,
    val allSavedVersesLoading: Boolean = false,
    val savedVersesError: String? = null,
    val savedVersesSearchQuery: String = "",
    val savedVersesFilters: SavedVersesFilters = SavedVersesFilters(),
    val savedVersesTotalCount: Int = 0,
    val savedVersesMutating: Boolean = false,
    val savedVerseAudio: Map<String, SavedVerseAudioUiState> = emptyMap(),
    val verseCollections: List<BibleCollectionItem> = emptyList(),
    val collectionsLoading: Boolean = false,
    val collectionsMutating: Boolean = false,
    val openCollectionDetail: BibleCollectionItem? = null,
    val collectionDetailVerses: List<SavedVerseListEntry> = emptyList(),
    val collectionDetailLoading: Boolean = false,
    val collectionDetailError: String? = null,
    val collectionDetailMutating: Boolean = false,
)

sealed interface ProfileEvent {
    data object SignedOut : ProfileEvent
}

data class SavedVerseAudioUiState(
    val url: String? = null,
    val durationMs: Long = 0L,
    val loading: Boolean = false,
)

data class SavedVersePlaybackUi(
    val activeVerseId: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
)

/** Earliest verse in scripture order in this collection, for list preview. */
private fun firstVersePreviewForList(collection: BibleCollection): Pair<String?, String?> {
    val verses = collection.verses
    if (verses.isEmpty()) return null to null
    val v = verses.minWithOrNull(
        compareBy({ it.bookNumber }, { it.chapterNumber }, { it.verseNumber }, { it.id }),
    )!!
    val text = v.text.trim().takeIf { it.isNotBlank() }
    val ref = v.verseReference.trim().takeIf { it.isNotBlank() }
    return text to ref
}

private fun SavedVerse.toListEntry(): SavedVerseListEntry =
    SavedVerseListEntry(
        id = id,
        verseId = verseId,
        title = bookName,
        reference = verseReference,
        body = text,
        languageCode = languageCode,
        versionCode = versionCode,
        bookNumber = bookNumber,
        chapterNumber = chapterNumber,
    )
