package com.infaithlife.android.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.DailyVerseRepository
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val verse: DailyVerse? = null,
    val loadError: String? = null,
    val isGuest: Boolean = true,
    val isRentedUser: Boolean = false,
    val greetingName: String = "",
    val savedVerseMomentText: String? = null,
    val savedVerseMomentReference: String? = null,
    /**
     * Verse ids (or audio URL keys) for which [DailyPromiseCard] has completed MediaPlayer prepare.
     * Survives navigation away from Home so the play-button shimmer only runs once per verse.
     */
    val dailyVerseAudioPreparedIds: Set<String> = emptySet(),
    /**
     * When true, [isRentedUser] is ready for Bible cross-session resume policy (guest is always "ready").
     * Used to avoid wiping persisted listen position for premium users before [getMyProfile] returns.
     */
    val bibleResumePolicyResolved: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val bibleRepository: BibleRepository,
    private val dailyVerseRepository: DailyVerseRepository,
    private val engagementRepository: EngagementRepository,
    private val userProfileRepository: UserProfileRepository,
    sessionRepository: SessionRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        combine(
            sessionRepository.observeIsGuest(),
            sessionRepository.observeUserProfile(),
        ) { isGuest, profile ->
            val name = if (isGuest) {
                ""
            } else {
                profile.headerDisplayName()
                    .substringBefore(" ")
                    .trim()
                    .uppercase(Locale.getDefault())
            }
            isGuest to name
        }.onEach { (isGuest, name) ->
            _uiState.update { current ->
                current.copy(
                    isGuest = isGuest,
                    // Keep the last known non-blank signed-in name to avoid flicker when profile
                    // stream emits an empty snapshot transiently.
                    greetingName = when {
                        isGuest -> ""
                        name.isNotBlank() -> name
                        else -> current.greetingName
                    },
                )
            }
        }.launchIn(viewModelScope)

        sessionRepository.observeIsGuest()
            .distinctUntilChanged()
            .onEach { guest ->
                if (guest) {
                    _uiState.update {
                        it.copy(
                            isRentedUser = false,
                            bibleResumePolicyResolved = true,
                        )
                    }
                } else {
                    _uiState.update { it.copy(bibleResumePolicyResolved = false) }
                    viewModelScope.launch {
                        try {
                            userProfileRepository.getMyProfile().onSuccess { profile ->
                                val role = profile.role?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                                val isRented =
                                    role.contains("rent") || role.contains("premium") || role.contains("paid")
                                _uiState.update { it.copy(isRentedUser = isRented) }
                            }
                        } finally {
                            _uiState.update { it.copy(bibleResumePolicyResolved = true) }
                        }
                    }
                }
            }.launchIn(viewModelScope)

        bibleRepository.observeUserSavedContentSnapshot()
            .onEach { snapshot ->
                val seeded = snapshot.verses.firstOrNull()
                _uiState.update {
                    it.copy(
                        savedVerseMomentText = seeded?.text?.trim()?.takeIf { text -> text.isNotBlank() },
                        savedVerseMomentReference = seeded?.verseReference?.trim()?.takeIf { ref -> ref.isNotBlank() },
                    )
                }
            }
            .launchIn(viewModelScope)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    // Keep existing content visible on refresh; shimmer only for first load.
                    isLoading = current.verse == null,
                    loadError = null,
                )
            }
            val lang = Locale.getDefault().language.takeIf { it.isNotBlank() } ?: "en"
            val langParam = lang.take(10)
            dailyVerseRepository.getTodayVerse(langParam).fold(
                onSuccess = { verse ->
                    // null = API explicitly has no verse today (e.g. 404); use placeholder UI, not an error.
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            verse = verse,
                            loadError = null,
                        )
                    }
                    // Pre-cache the audio file in the background so the Play button is ready
                    // instantly when tapped. This never delays the verse display.
                    if (verse != null) {
                        launch {
                            dailyVerseRepository.warmAudioCache(langParam)
                            // warmAudioCache writes localAudioPath into Room. Re-read today's verse
                            // and publish it so HomeScreen switches from remote URL to local file URL.
                            // This keeps initial UI fast while making Play near-instant after warmup.
                            dailyVerseRepository.getTodayVerse(langParam).onSuccess { warmed ->
                                if (warmed != null) {
                                    _uiState.update { current ->
                                        if (current.verse?.id == warmed.id) {
                                            current.copy(verse = warmed)
                                        } else {
                                            current
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                onFailure = { e ->
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            verse = null,
                            loadError = e.userMessage(appContext),
                        )
                    }
                },
            )
        }
    }

    fun reportDailyVerseShared() {
        val id = _uiState.value.verse?.id?.trim().orEmpty()
        if (id.isEmpty()) return
        viewModelScope.launch {
            engagementRepository.recordContentShare(
                contentType = EngagementRepository.CONTENT_TYPE_DAILY_VERSE,
                contentId = id,
                channel = EngagementRepository.SHARE_CHANNEL_SYSTEM,
            )
        }
    }

    fun onDailyPromiseAudioPrepared(cacheKey: String) {
        val key = cacheKey.trim()
        if (key.isEmpty()) return
        _uiState.update { s ->
            if (key in s.dailyVerseAudioPreparedIds) s else s.copy(dailyVerseAudioPreparedIds = s.dailyVerseAudioPreparedIds + key)
        }
    }
}
