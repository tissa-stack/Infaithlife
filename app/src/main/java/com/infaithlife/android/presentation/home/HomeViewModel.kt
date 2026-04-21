package com.infaithlife.android.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.domain.repository.DailyVerseRepository
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val verse: DailyVerse? = null,
    val loadError: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val dailyVerseRepository: DailyVerseRepository,
    private val engagementRepository: EngagementRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            val lang = Locale.getDefault().language.takeIf { it.isNotBlank() } ?: "en"
            val langParam = lang.take(10)
            dailyVerseRepository.getTodayVerse(langParam).fold(
                onSuccess = { verse ->
                    // null = API explicitly has no verse today (e.g. 404); use placeholder UI, not an error.
                    _uiState.update {
                        HomeUiState(isLoading = false, verse = verse, loadError = null)
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        HomeUiState(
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
}
