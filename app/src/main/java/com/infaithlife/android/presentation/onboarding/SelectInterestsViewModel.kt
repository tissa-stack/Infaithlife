package com.infaithlife.android.presentation.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.InterestTopic
import com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver
import com.infaithlife.android.domain.repository.InterestsRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SelectInterestsUiState(
    val isLoading: Boolean = true,
    val catalog: List<InterestTopic> = emptyList(),
    val selectedSlugs: Set<String> = emptySet(),
    val catalogError: String? = null,
    val saveError: String? = null,
    val isSaving: Boolean = false,
    /** Server already has enough interests — navigate to main without blocking the user. */
    val skipToMainBecauseAlreadyConfigured: Boolean = false,
) {
    val canContinue: Boolean get() = selectedSlugs.size in 2..4
}

@HiltViewModel
class SelectInterestsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val sessionRepository: SessionRepository,
    private val interestsRepository: InterestsRepository,
    private val offlineDownloadOwnerResolver: OfflineDownloadOwnerResolver,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelectInterestsUiState())
    val uiState: StateFlow<SelectInterestsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (offlineDownloadOwnerResolver.isInterestsSelectionDone()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        skipToMainBecauseAlreadyConfigured = true,
                    )
                }
                return@launch
            }
            loadAll()
        }
    }

    fun retryCatalog() {
        loadAll()
    }

    fun toggleSlug(slug: String) {
        _uiState.update { state ->
            val sel = state.selectedSlugs
            val next = when {
                slug in sel -> sel - slug
                sel.size < 4 -> sel + slug
                else -> sel
            }
            state.copy(selectedSlugs = next, saveError = null)
        }
    }

    fun consumeSkipToMain() {
        _uiState.update { it.copy(skipToMainBecauseAlreadyConfigured = false) }
    }

    fun completeInterestsThen(onDone: () -> Unit) {
        viewModelScope.launch {
            val snapshot = _uiState.value
            if (!snapshot.canContinue) return@launch
            _uiState.update { it.copy(isSaving = true, saveError = null) }
            val result = interestsRepository.setMyInterests(snapshot.selectedSlugs.toList())
            if (result.isFailure) {
                val ex = result.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = ex?.userMessage(appContext)
                            ?: appContext.getString(R.string.interest_save_error),
                    )
                }
                return@launch
            }
            sessionRepository.markInterestsCompleted()
            _uiState.update { it.copy(isSaving = false) }
            onDone()
        }
    }

    private fun loadAll() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    catalogError = null,
                    saveError = null,
                )
            }
            val catalogResult = interestsRepository.getCatalog()
            if (catalogResult.isFailure) {
                _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        catalog = emptyList(),
                        selectedSlugs = emptySet(),
                        catalogError = appContext.getString(R.string.interest_catalog_load_error),
                    )
                }
                return@launch
            }
            val catalog = catalogResult.getOrThrow()
            val mySlugsResult = interestsRepository.getMyInterestSlugs()
            val userSlugs = mySlugsResult.getOrElse { emptySet() }
            val orderedSelected = catalog
                .map { it.slug }
                .filter { it in userSlugs }
                .take(4)
                .toSet()
            if (userSlugs.size >= 2) {
                sessionRepository.markInterestsCompleted()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        catalog = catalog,
                        selectedSlugs = orderedSelected,
                        catalogError = null,
                        skipToMainBecauseAlreadyConfigured = true,
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    catalog = catalog,
                    selectedSlugs = orderedSelected,
                    catalogError = null,
                    skipToMainBecauseAlreadyConfigured = false,
                )
            }
        }
    }
}
