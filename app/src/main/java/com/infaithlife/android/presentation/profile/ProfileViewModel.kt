package com.infaithlife.android.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.data.auth.SessionCallThrottle
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.data.local.ProfileOfflineContentCache
import com.infaithlife.android.data.local.UserActivityCache
import com.infaithlife.android.data.local.VerseCollectionsLocalStore
import com.infaithlife.android.domain.model.UserActivityStats
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.UserActivityRepository
import com.infaithlife.android.domain.repository.UserPreferencesRepository
import com.infaithlife.android.data.payment.SubscriptionEntitlementRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.SavedVerse
import com.infaithlife.android.presentation.bible.audio.BibleAudioPlayer
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val bibleRepository: BibleRepository,
    private val sessionRepository: SessionRepository,
    private val userActivityCache: UserActivityCache,
    private val userActivityRepository: UserActivityRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val userProfileRepository: UserProfileRepository,
    private val verseCollectionsLocalStore: VerseCollectionsLocalStore,
    private val profileOfflineContentCache: ProfileOfflineContentCache,
    private val sessionCallThrottle: SessionCallThrottle,
    private val subscriptionEntitlementRepository: SubscriptionEntitlementRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val audioPlayer = BibleAudioPlayer(appContext, viewModelScope, "infaith_profile_verse_playback")
    private val audioFetchInFlight = mutableSetOf<String>()
    private val _activeSavedVerseId = MutableStateFlow<String?>(null)
    private val _savedVersePlayback = MutableStateFlow(SavedVersePlaybackUi())
    val savedVersePlayback: StateFlow<SavedVersePlaybackUi> = _savedVersePlayback.asStateFlow()
    private var pendingSavedVerseAutoPlayId: String? = null

    private var activityStatsJob: Job? = null
    private var serverProfileJob: Job? = null
    private var refreshActivityStatsJob: Job? = null
    private val collectionDetailCache = mutableMapOf<String, List<SavedVerseListEntry>>()

    init {
        viewModelScope.launch {
            sessionRepository.observeIsGuest()
                .distinctUntilChanged()
                .flatMapLatest { guest ->
                    if (guest) {
                        flow {
                            userActivityCache.clear()
                            emit(UserActivityStats(daysActive = 0, totalVersesRead = 0))
                        }
                    } else {
                        userActivityCache.snapshot.map { it ?: UserActivityStats(0, 0) }
                    }
                }
                .collectLatest { stats ->
                    _uiState.update {
                        it.copy(
                            daysActive = stats.daysActive,
                            versesRead = stats.totalVersesRead,
                        )
                    }
                }
        }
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
                    if (guest) {
                        activityStatsJob?.cancel()
                        activityStatsJob = null
                        serverProfileJob?.cancel()
                        serverProfileJob = null
                        _uiState.update {
                            it.copy(
                                activityStatsLoading = false,
                                serverProfileLoading = false,
                                preferencesLoading = false,
                                preferencesSaving = false,
                            )
                        }
                    } else {
                        activityStatsJob?.cancel()
                        if (sessionCallThrottle.shouldRun(KEY_PROFILE_ACTIVITY_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                            activityStatsJob = viewModelScope.launch { fetchAndCacheActivityStats(initialSync = true) }
                        }
                        serverProfileJob?.cancel()
                        if (sessionCallThrottle.shouldRun(KEY_PROFILE_ME_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                            serverProfileJob = viewModelScope.launch { refreshServerProfileSnapshot(profile) }
                        }
                        loadPrivacyPreferences()
                        viewModelScope.launch { restoreActivityStatsFromOfflineCache() }
                    }
                    if (sessionCallThrottle.shouldRun(KEY_PROFILE_SAVED_SYNC_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                        syncVerseCollectionIdsFromServer()
                    }
                }
        }
        viewModelScope.launch {
            combine(
                audioPlayer.positionMs,
                audioPlayer.durationMs,
                audioPlayer.isPlaying,
                audioPlayer.isLoading,
                _activeSavedVerseId,
            ) { pos, dur, playing, preparing, verseId ->
                SavedVersePlaybackUi(
                    activeVerseId = verseId,
                    positionMs = pos,
                    durationMs = dur,
                    isPlaying = playing,
                    playerPreparing = preparing,
                )
            }.collect { _savedVersePlayback.value = it }
        }
        viewModelScope.launch {
            uiState
                .map { s ->
                    s.allSavedVerses.map { it.verseId }.take(8) to s.latestSavedVerse?.verseId
                }
                .distinctUntilChanged()
                .collect { (headIds, latestId) ->
                    if (_uiState.value.isGuest) return@collect
                    headIds.forEach { id ->
                        if (id.isNotBlank()) ensureVerseAudioLoaded(id)
                    }
                    val latest = latestId?.trim().orEmpty()
                    if (latest.isNotEmpty()) ensureVerseAudioLoaded(latest)
                }
        }
        viewModelScope.launch {
            combine(
                sessionRepository.observeIsGuest(),
                bibleRepository.observeUserSavedContentSnapshot(),
                uiState.map { it.savedVersesSearchQuery to it.savedVersesFilters }.distinctUntilChanged(),
            ) { guest, snap, filters -> Triple(guest, snap, filters) }
                .collectLatest { (guest, snap, filters) ->
                    if (guest) return@collectLatest
                    val (q, f) = filters
                    val facets = buildSavedVerseFilterFacets(snap.verses)
                    _uiState.update { s ->
                        val withFacets = s.copy(
                            savedVersesFilterLanguages = facets.first,
                            savedVersesFilterVersions = facets.second,
                            savedVersesFilterChapters = facets.third,
                        )
                        if (q.isNotBlank() || f.hasAnySelection) {
                            withFacets
                        } else {
                            val entries = snap.verses.map { it.toListEntry() }
                            withFacets.copy(
                                allSavedVerses = entries,
                                latestSavedVerse = entries.firstOrNull(),
                                savedVersesTotalCount = snap.serverTotal.coerceAtLeast(entries.size),
                                allSavedVersesLoading = false,
                                savedVersesError = null,
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            combine(
                sessionRepository.observeIsGuest(),
                bibleRepository.observeUserCollectionSummariesForCache(),
            ) { guest, cols -> guest to cols }
                .collectLatest { (guest, cols) ->
                    if (guest) return@collectLatest
                    val items = cols.map { c ->
                        val (pt, pr) = latestVersePreviewForList(c)
                        BibleCollectionItem(
                            id = c.id,
                            name = c.name,
                            previewVerseText = pt,
                            previewVerseReference = pr,
                            verseCount = c.verseCount.takeIf { it > 0 },
                        )
                    }
                    _uiState.update {
                        it.copy(verseCollections = items, collectionsLoading = false)
                    }
                }
        }
        refreshSavedVersesPreview()
    }

    fun refreshSavedContentFromServer() {
        if (_uiState.value.isGuest) return
        viewModelScope.launch {
            bibleRepository.syncUserSavedBibleContentToLocal()
        }
    }

    /**
     * Logout clears DataStore including locally remembered collection UUIDs. Reload id list from
     * the API so save / saved-verses UIs match server state (avoids "already exists" with empty UI).
     * Also runs when the session/profile updates (e.g. OAuth from the main graph).
     */
    private suspend fun syncVerseCollectionIdsFromServer() {
        bibleRepository.syncUserSavedBibleContentToLocal()
            .onSuccess {
                val fromRoom = bibleRepository.getCachedCollectionIdsOrdered()
                val existing = verseCollectionsLocalStore.collectionIds.first()
                verseCollectionsLocalStore.replaceCollectionIds(fromRoom.toSet().union(existing.toSet()))
            }
            .onFailure {
                restoreVerseCollectionIdsFromOfflineCacheIfSessionEmpty()
            }
    }

    /** Session store loses collection ids on logout; offline cache can repopulate them when the network list fails. */
    private suspend fun restoreVerseCollectionIdsFromOfflineCacheIfSessionEmpty() {
        if (verseCollectionsLocalStore.collectionIds.first().isNotEmpty()) return
        val cached = profileOfflineContentCache.readCollections().orEmpty()
        if (cached.isEmpty()) return
        verseCollectionsLocalStore.replaceCollectionIds(cached.map { it.id })
    }

    private suspend fun fetchAndCacheActivityStats(initialSync: Boolean) {
        userActivityRepository.getMyActivityStats()
            .onSuccess { stats ->
                applyRemoteStatsIfChanged(stats, shimmerIfChanged = !initialSync)
            }
            .onFailure {
                restoreActivityStatsFromOfflineCache()
            }
    }

    private suspend fun restoreActivityStatsFromOfflineCache() {
        if (_uiState.value.isGuest) return
        if (userActivityCache.read() != null) return
        val disk = profileOfflineContentCache.readActivityStats() ?: return
        userActivityCache.write(disk)
    }

    /**
     * Writes [remote] to local cache only when values differ. The UI observes the cache, so numbers
     * update automatically. Shimmer runs only when something actually changed and we already had a
     * prior snapshot (not on first populate after login).
     */
    private suspend fun applyRemoteStatsIfChanged(
        remote: UserActivityStats,
        shimmerIfChanged: Boolean,
    ) {
        val previous = userActivityCache.read()
        val changed = previous == null ||
            previous.daysActive != remote.daysActive ||
            previous.totalVersesRead != remote.totalVersesRead
        if (!changed) return
        val showShimmer = shimmerIfChanged && previous != null
        if (showShimmer) {
            _uiState.update { it.copy(activityStatsLoading = true) }
        }
        try {
            userActivityCache.write(remote)
            profileOfflineContentCache.writeActivityStats(remote)
            if (showShimmer) {
                delay(ACTIVITY_SHIMMER_MIN_MS)
            }
        } finally {
            if (showShimmer) {
                _uiState.update { it.copy(activityStatsLoading = false) }
            }
        }
    }

    /**
     * Refetch activity when opening the Profile tab or resuming the app there.
     * Shimmer only if the server returns different values than the local cache.
     */
    fun refreshActivityStats() {
        if (_uiState.value.isGuest) return
        refreshActivityStatsJob?.cancel()
        refreshActivityStatsJob = viewModelScope.launch {
            try {
                delay(ENGAGEMENT_SETTLE_MS)
                if (_uiState.value.isGuest) return@launch
                userActivityRepository.getMyActivityStats()
                    .onSuccess { applyRemoteStatsIfChanged(it, shimmerIfChanged = true) }
                    .onFailure { restoreActivityStatsFromOfflineCache() }

                delay(ACTIVITY_RECONCILE_MS)
                ensureActive()
                if (_uiState.value.isGuest) return@launch
                userActivityRepository.getMyActivityStats()
                    .onSuccess { applyRemoteStatsIfChanged(it, shimmerIfChanged = true) }
                    .onFailure { restoreActivityStatsFromOfflineCache() }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(activityStatsLoading = false) }
                throw e
            }
        }
    }

    private companion object {
        /** Let `POST /engagement/view` finish before `GET .../activity` (tab switch disposes Bible). */
        private const val ENGAGEMENT_SETTLE_MS = 200L
        /** Second read for backends that update counts asynchronously. */
        private const val ACTIVITY_RECONCILE_MS = 800L
        private const val ACTIVITY_SHIMMER_MIN_MS = 180L
        private const val KEY_PROFILE_ME_BOOTSTRAP = "profile_me_bootstrap"
        private const val KEY_PROFILE_ACTIVITY_BOOTSTRAP = "profile_activity_bootstrap"
        private const val KEY_PROFILE_SAVED_SYNC_BOOTSTRAP = "profile_saved_sync_bootstrap"
        private const val PROFILE_BOOTSTRAP_MIN_INTERVAL_MS = 2 * 60 * 1000L
    }

    private suspend fun refreshServerProfileSnapshot(existing: GoogleProfileSnapshot) {
        _uiState.update { it.copy(serverProfileLoading = true) }
        userProfileRepository.getMyProfile()
            .onSuccess { p ->
                val serverAvatar = p.avatarUrl?.trim().orEmpty()
                val serverFullName = p.fullName?.trim().orEmpty()
                val serverFirst = p.firstName?.trim().orEmpty()
                val serverLast = p.lastName?.trim().orEmpty()
                val serverEmail = p.email?.trim().orEmpty()

                val resolvedPhoto = serverAvatar.ifBlank { existing.photoUrl.orEmpty() }.ifBlank { null }
                val resolvedDisplayName = serverFullName.ifBlank { existing.displayName }
                val resolvedGiven = serverFirst.ifBlank { existing.givenName }
                val resolvedFamily = serverLast.ifBlank { existing.familyName }
                val resolvedEmail = serverEmail.ifBlank { existing.email }

                sessionRepository.persistGoogleProfile(
                    GoogleProfileSnapshot(
                        displayName = resolvedDisplayName,
                        givenName = resolvedGiven,
                        familyName = resolvedFamily,
                        email = resolvedEmail,
                        photoUrl = resolvedPhoto,
                    ),
                )
            }
            .onFailure {
                // If this fails, keep whatever we had (Google snapshot) but stop the shimmer.
            }
        _uiState.update { it.copy(serverProfileLoading = false) }
    }

    fun confirmLogout() {
        viewModelScope.launch {
            _uiState.update { it.copy(logoutInProgress = true, logoutError = null) }
            runCatching { authRepository.logout() }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            logoutError = e.userMessage(appContext)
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

    fun loadPrivacyPreferences(force: Boolean = false) {
        val s = _uiState.value
        if (s.preferencesLoading) return
        if (!force && s.preferencesLoaded) return

        viewModelScope.launch {
            _uiState.update { it.copy(preferencesLoading = true, preferencesError = null) }
            userPreferencesRepository.getMyPreferences()
                .onSuccess { p ->
                    _uiState.update {
                        it.copy(
                            preferencesLoaded = true,
                            preferencesLoading = false,
                            preferencesError = null,
                            privacyData = p.privacyData ?: true,
                            privacyLocation = p.privacyLocation ?: true,
                            privacyMarketing = p.privacyMarketing ?: true,
                            languageCode = p.languageCode?.ifBlank { null } ?: "en",
                            voiceGender = p.voiceGender?.ifBlank { null } ?: "female",
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            preferencesLoaded = true,
                            preferencesLoading = false,
                            preferencesError = null,
                        )
                    }
                }
        }
    }

    private fun updatePrivacyPreferences(
        privacyData: Boolean = _uiState.value.privacyData,
        privacyLocation: Boolean = _uiState.value.privacyLocation,
        privacyMarketing: Boolean = _uiState.value.privacyMarketing,
    ) {
        val before = _uiState.value
        _uiState.update {
            it.copy(
                privacyData = privacyData,
                privacyLocation = privacyLocation,
                privacyMarketing = privacyMarketing,
                preferencesSaving = true,
                preferencesError = null,
            )
        }
        viewModelScope.launch {
            val request = com.infaithlife.android.data.remote.dto.UpdateMyPreferencesRequestDto(
                voiceGender = before.voiceGender,
                privacyData = privacyData,
                privacyLocation = privacyLocation,
                privacyMarketing = privacyMarketing,
                languageCode = before.languageCode,
            )
            userPreferencesRepository.updateMyPreferences(request)
                .onSuccess { p ->
                    _uiState.update {
                        it.copy(
                            preferencesSaving = false,
                            preferencesError = null,
                            privacyData = p.privacyData ?: privacyData,
                            privacyLocation = p.privacyLocation ?: privacyLocation,
                            privacyMarketing = p.privacyMarketing ?: privacyMarketing,
                            languageCode = p.languageCode?.ifBlank { null } ?: before.languageCode,
                            voiceGender = p.voiceGender?.ifBlank { null } ?: before.voiceGender,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        val current = it
                        it.copy(
                            preferencesSaving = false,
                            // Revert only values changed by this request; keep newer user toggles intact.
                            privacyData = if (privacyData != before.privacyData) before.privacyData else current.privacyData,
                            privacyLocation = if (privacyLocation != before.privacyLocation) before.privacyLocation else current.privacyLocation,
                            privacyMarketing = if (privacyMarketing != before.privacyMarketing) before.privacyMarketing else current.privacyMarketing,
                            preferencesError = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun setPrivacyData(enabled: Boolean) = updatePrivacyPreferences(privacyData = enabled)
    fun setPrivacyLocation(enabled: Boolean) = updatePrivacyPreferences(privacyLocation = enabled)
    fun setPrivacyMarketing(enabled: Boolean) = updatePrivacyPreferences(privacyMarketing = enabled)
    fun consumePreferencesError() {
        _uiState.update { it.copy(preferencesError = null) }
    }

    fun deleteMyAccount() {
        if (_uiState.value.deleteAccountInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(deleteAccountInProgress = true, preferencesError = null) }
            runCatching { authRepository.deleteMyAccount() }
                .onSuccess {
                    _events.send(ProfileEvent.SignedOut)
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            deleteAccountInProgress = false,
                            preferencesError = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun refreshSavedVersesPreview() {
        viewModelScope.launch {
            val seed = profileOfflineContentCache.readSavedVerses()
            if (seed != null) {
                val (verses, total) = seed
                _uiState.update {
                    it.copy(
                        latestSavedVerse = verses.firstOrNull(),
                        savedVersesTotalCount = total.coerceAtLeast(verses.size),
                        savedVersesPreviewLoading = true,
                        savedVersesError = null,
                    )
                }
            } else {
                _uiState.update { it.copy(savedVersesPreviewLoading = true, savedVersesError = null) }
            }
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
                    val cached = profileOfflineContentCache.readSavedVerses()
                    if (cached != null) {
                        val (verses, total) = cached
                        _uiState.update {
                            it.copy(
                                savedVersesPreviewLoading = false,
                                savedVersesError = null,
                                latestSavedVerse = verses.firstOrNull(),
                                savedVersesTotalCount = total,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                savedVersesPreviewLoading = false,
                                savedVersesError = e.userMessage(appContext),
                            )
                        }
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
        // Cache successful audio once; failed loads can retry on demand.
        if (snap != null && !snap.loading && !snap.url.isNullOrBlank()) return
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
                        val next = SavedVerseAudioUiState(
                            url = url,
                            durationMs = audio.durationMs,
                            loading = false,
                        )
                        _uiState.update { s ->
                            s.copy(savedVerseAudio = s.savedVerseAudio + (verseId to next))
                        }
                        if (pendingSavedVerseAutoPlayId == verseId && !url.isNullOrBlank()) {
                            pendingSavedVerseAutoPlayId = null
                            _activeSavedVerseId.value = verseId
                            startSavedVerseAudio(url, next.durationMs)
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
                        if (pendingSavedVerseAutoPlayId == verseId) {
                            pendingSavedVerseAutoPlayId = null
                        }
                    },
                )
            } finally {
                audioFetchInFlight.remove(verseId)
            }
        }
    }

    fun toggleSavedVersePlayback(verseId: String) {
        if (!subscriptionEntitlementRepository.hasFullAudio.value) {
            viewModelScope.launch { _events.send(ProfileEvent.ShowPaywall) }
            return
        }
        val audio = _uiState.value.savedVerseAudio[verseId]
        if (audio?.loading == true) return
        val url = audio?.url
        if (!url.isNullOrBlank()) {
            pendingSavedVerseAutoPlayId = null
            if (_activeSavedVerseId.value == verseId) {
                audioPlayer.togglePlayPause()
            } else {
                _activeSavedVerseId.value = verseId
                startSavedVerseAudio(url, audio.durationMs)
            }
            return
        }
        // First tap queues playback and loads audio if needed.
        pendingSavedVerseAutoPlayId = verseId
        ensureVerseAudioLoaded(verseId)
    }

    /** Uses [BibleAudioPlayer.replay] when we know duration so the clock/UI does not reset to 0 during buffer. */
    private fun startSavedVerseAudio(url: String, durationMs: Long) {
        if (durationMs > 0L) {
            audioPlayer.replay(url, durationMs)
        } else {
            audioPlayer.prepare(url, durationMs)
        }
    }

    fun createVerseCollection(name: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(collectionsMutating = true) }
            val result = bibleRepository.createCollection(name = name, description = "")
            result.onSuccess { created ->
                verseCollectionsLocalStore.rememberCollectionId(created.id)
                launch { bibleRepository.syncUserSavedBibleContentToLocal() }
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
            if (r.isSuccess) {
                onResult(r)
                launch { bibleRepository.syncUserSavedBibleContentToLocal() }
                return@launch
            }
            onResult(r)
        }
    }

    fun openCollectionDetail(collection: BibleCollectionItem) {
        viewModelScope.launch {
            val roomDetail = bibleRepository.peekCachedCollectionDetail(collection.id)
            val roomVerses = roomDetail?.verses?.map { v -> v.toListEntry() }
            val mem = collectionDetailCache[collection.id]
            val disk = profileOfflineContentCache.readCollectionVerses(collection.id)
            val cached = mem ?: disk ?: roomVerses
            val header = if (roomDetail != null) {
                val (pt, pr) = latestVersePreviewForList(roomDetail)
                BibleCollectionItem(
                    id = roomDetail.id,
                    name = roomDetail.name,
                    previewVerseText = pt,
                    previewVerseReference = pr,
                    verseCount = roomDetail.verseCount.takeIf { it > 0 },
                )
            } else {
                collection
            }
            _uiState.update {
                it.copy(
                    openCollectionDetail = header,
                    collectionDetailLoading = cached == null,
                    collectionDetailError = null,
                    collectionDetailVerses = cached ?: emptyList(),
                )
            }
            bibleRepository.getCollectionDetail(collection.id).fold(
                onSuccess = { detail ->
                    val mapped = detail.verses.map { v -> v.toListEntry() }
                    collectionDetailCache[collection.id] = mapped
                    profileOfflineContentCache.writeCollectionVerses(collection.id, mapped)
                    _uiState.update {
                        it.copy(
                            openCollectionDetail = BibleCollectionItem(
                                id = detail.id,
                                name = detail.name,
                                previewVerseText = latestVersePreviewForList(detail).first,
                                previewVerseReference = latestVersePreviewForList(detail).second,
                                verseCount = detail.verseCount.takeIf { it > 0 },
                            ),
                            collectionDetailVerses = mapped,
                            collectionDetailLoading = false,
                            collectionDetailError = null,
                        )
                    }
                },
                onFailure = { e ->
                    if (cached != null) {
                        _uiState.update {
                            it.copy(
                                collectionDetailLoading = false,
                                collectionDetailError = null,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                collectionDetailLoading = false,
                                collectionDetailError = e.userMessage(appContext),
                            )
                        }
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
                    val updatedDetailVerses =
                        _uiState.value.collectionDetailVerses.filterNot { it.verseId == verseId }
                    _uiState.update { s ->
                        val nextPreview = updatedDetailVerses
                            .minWithOrNull(
                                compareBy(
                                    { it.bookNumber },
                                    { it.chapterNumber },
                                    { it.reference },
                                    { it.id },
                                ),
                            )
                        val nextPreviewText = nextPreview?.body?.trim()?.takeIf { it.isNotBlank() }
                        val nextPreviewRef = nextPreview?.reference?.trim()?.takeIf { it.isNotBlank() }
                        s.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = null,
                            collectionDetailVerses = updatedDetailVerses,
                            openCollectionDetail = s.openCollectionDetail?.copy(
                                previewVerseText = nextPreviewText,
                                previewVerseReference = nextPreviewRef,
                            ),
                            verseCollections = s.verseCollections.map { row ->
                                if (row.id == collectionId) {
                                    row.copy(
                                        previewVerseText = nextPreviewText,
                                        previewVerseReference = nextPreviewRef,
                                    )
                                } else {
                                    row
                                }
                            },
                        )
                    }
                    collectionDetailCache[collectionId] = updatedDetailVerses
                    profileOfflineContentCache.writeCollectionVerses(collectionId, updatedDetailVerses)
                    launch { bibleRepository.syncUserSavedBibleContentToLocal() }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = e.userMessage(appContext),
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
                    collectionDetailCache.remove(id)
                    profileOfflineContentCache.removeCollectionFromCache(id)
                    verseCollectionsLocalStore.removeCollectionId(id)
                    _uiState.update {
                        it.copy(
                            openCollectionDetail = null,
                            collectionDetailVerses = emptyList(),
                            collectionDetailMutating = false,
                            collectionDetailError = null,
                            verseCollections = it.verseCollections.filterNot { c -> c.id == id },
                        )
                    }
                    launch { bibleRepository.syncUserSavedBibleContentToLocal() }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            collectionDetailMutating = false,
                            collectionDetailError = e.userMessage(appContext),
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
            // Fire all add-verse API calls concurrently so N verses cost 1 round-trip
            // worth of latency instead of N sequential round-trips.
            val results = coroutineScope {
                verseIds.map { vid ->
                    async { bibleRepository.addVerseToCollection(collectionId, vid, note) }
                }.awaitAll()
            }
            _uiState.update { it.copy(collectionsMutating = false) }
            val firstFailure = results.firstOrNull { it.isFailure }
            if (firstFailure != null) {
                onResult(firstFailure)
                return@launch
            }
            // Notify the UI immediately — sync runs in the background so it never
            // adds to the perceived response time.
            onResult(Result.success(Unit))
            launch { bibleRepository.syncUserSavedBibleContentToLocal() }
        }
    }

    fun unsaveVerse(verseId: String) {
        viewModelScope.launch {
            if (verseId.isBlank()) return@launch
            if (_activeSavedVerseId.value == verseId) {
                audioPlayer.stop()
                _activeSavedVerseId.value = null
            }
            if (pendingSavedVerseAutoPlayId == verseId) {
                pendingSavedVerseAutoPlayId = null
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
                        savedVersesError = result.exceptionOrNull()?.userMessage(appContext)
                            ?: appContext.getString(R.string.profile_logout_failed),
                    )
                }
                loadAllSavedVerses()
                refreshSavedVersesPreview()
            } else {
                _uiState.update { it.copy(savedVersesMutating = false) }
                bibleRepository.removeCachedSavedVerse(verseId)
                refreshSavedVersesPreview()
            }
        }
    }

    private fun loadSavedVersesWithFilters(search: String, filters: SavedVersesFilters) {
        viewModelScope.launch {
            val defaultFilters = search.isBlank() && !filters.hasAnySelection
            if (defaultFilters) {
                _uiState.update {
                    it.copy(
                        allSavedVersesLoading = true,
                        savedVersesError = null,
                    )
                }
                bibleRepository.syncUserSavedBibleContentToLocal()
                    .onFailure { e ->
                        _uiState.update {
                            it.copy(
                                allSavedVersesLoading = false,
                                savedVersesError = e.userMessage(appContext)
                                    ?: appContext.getString(R.string.bible_verses_load_error),
                            )
                        }
                    }
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                allSavedVersesLoading = false,
                                savedVersesError = null,
                            )
                        }
                    }
                return@launch
            }
            _uiState.update {
                it.copy(
                    allSavedVersesLoading = true,
                    savedVersesError = null,
                )
            }
            val collected = mutableListOf<SavedVerseListEntry>()
            var pageNumber = 1
            var totalPages = 1
            var serverTotalCount = 0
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
                            savedVersesError = result.exceptionOrNull()?.userMessage(appContext)
                                ?: appContext.getString(R.string.bible_verses_load_error),
                            )
                    }
                    return@launch
                }
                val page = result.getOrThrow()
                totalPages = page.totalPages.coerceAtLeast(1)
                serverTotalCount = page.total.coerceAtLeast(0)
                collected += page.items.map { it.toListEntry() }
                pageNumber++
            }
            // Backend may return rows that do not honor query filters; enforce locally so UI matches chips.
            val refined = collected.filter { matchesSavedVersesFilters(it, filters) }
            // Do not write filtered results to offline cache or overwrite global [savedVersesTotalCount];
            // those power the hub screen “View all” and offline preview for the full library.
            _uiState.update {
                it.copy(
                    allSavedVerses = refined,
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
    val activityStatsLoading: Boolean = false,
    /** True while GET /users/me is syncing server profile into DataStore. */
    val serverProfileLoading: Boolean = false,
    val preferencesLoaded: Boolean = false,
    val preferencesLoading: Boolean = false,
    val preferencesSaving: Boolean = false,
    val deleteAccountInProgress: Boolean = false,
    val preferencesError: String? = null,
    val privacyData: Boolean = true,
    val privacyLocation: Boolean = true,
    val privacyMarketing: Boolean = true,
    val languageCode: String = "en",
    val voiceGender: String = "female",
    val daysActive: Int = 0,
    val versesRead: Int = 0,
    val latestSavedVerse: SavedVerseListEntry? = null,
    val allSavedVerses: List<SavedVerseListEntry> = emptyList(),
    val savedVersesPreviewLoading: Boolean = false,
    val allSavedVersesLoading: Boolean = false,
    val savedVersesError: String? = null,
    val savedVersesSearchQuery: String = "",
    val savedVersesFilters: SavedVersesFilters = SavedVersesFilters(),
    /** Distinct filter choices from locally synced saved verses (full library, not the filtered subset). */
    val savedVersesFilterLanguages: List<SavedVerseFilterOption> = emptyList(),
    val savedVersesFilterVersions: List<SavedVerseFilterOption> = emptyList(),
    val savedVersesFilterChapters: List<Int> = emptyList(),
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
    data object ShowPaywall : ProfileEvent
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
    /** ExoPlayer buffering / preparing — combined with [isPlaying] for stable transport UI. */
    val playerPreparing: Boolean = false,
)

/** Earliest verse in scripture order in this collection, for list preview. */
private fun latestVersePreviewForList(collection: BibleCollection): Pair<String?, String?> {
    val verses = collection.verses
    if (verses.isEmpty()) return null to null
    val v = verses.maxWithOrNull(
        compareBy<SavedVerse>({ it.createdAt }, { it.id }),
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

private fun matchesSavedVersesFilters(entry: SavedVerseListEntry, filters: SavedVersesFilters): Boolean {
    val lang = filters.languageCode?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.getDefault())
    if (lang != null) {
        val v = entry.languageCode.trim().lowercase(Locale.getDefault())
        if (v != lang) return false
    }
    val ver = filters.versionCode?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.getDefault())
    if (ver != null) {
        val v = entry.versionCode.trim().lowercase(Locale.getDefault())
        if (v != ver) return false
    }
    val ch = filters.chapterNumber
    if (ch != null && entry.chapterNumber != ch) return false
    return true
}

private fun buildSavedVerseFilterFacets(
    verses: List<SavedVerse>,
): Triple<List<SavedVerseFilterOption>, List<SavedVerseFilterOption>, List<Int>> {
    val languages = verses
        .asSequence()
        .filter { it.languageCode.isNotBlank() }
        .distinctBy { it.languageCode }
        .map { v ->
            SavedVerseFilterOption(
                value = v.languageCode,
                label = v.languageName.takeIf { it.isNotBlank() } ?: v.languageCode,
            )
        }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
        .toList()
    val versions = verses
        .asSequence()
        .filter { it.versionCode.isNotBlank() }
        .distinctBy { it.versionCode }
        .map { v ->
            val code = v.versionCode.trim()
            SavedVerseFilterOption(
                value = code,
                label = code.uppercase(Locale.US),
            )
        }
        .sortedBy { it.label.lowercase(Locale.US) }
        .toList()
    val chapters = verses
        .map { it.chapterNumber }
        .filter { it > 0 }
        .distinct()
        .sorted()
    return Triple(languages, versions, chapters)
}
