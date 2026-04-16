package com.infaithlife.android.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.repository.LegalContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LegalContentUiState(
    val loading: Boolean = false,
    val payload: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class LegalContentViewModel @Inject constructor(
    private val legalContentRepository: LegalContentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LegalContentUiState())
    val uiState: StateFlow<LegalContentUiState> = _uiState.asStateFlow()

    private var pendingDocumentKey: String? = null

    fun load(documentKey: String) {
        if (!AboutLegalRoute.isValid(documentKey)) return
        pendingDocumentKey = documentKey

        viewModelScope.launch {
            _uiState.update { LegalContentUiState(loading = true) }
            val result = when (documentKey) {
                AboutLegalRoute.PRIVACY -> legalContentRepository.getPrivacyPolicy()
                AboutLegalRoute.TERMS -> legalContentRepository.getTermsOfService()
                AboutLegalRoute.LICENSES -> legalContentRepository.getLicenses()
                else -> Result.failure(IllegalArgumentException("Unknown legal document"))
            }
            result.fold(
                onSuccess = { text ->
                    _uiState.update {
                        LegalContentUiState(
                            loading = false,
                            payload = text,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        LegalContentUiState(
                            loading = false,
                            payload = null,
                            errorMessage = e.localizedMessage ?: "Couldn't load this page.",
                        )
                    }
                },
            )
        }
    }

    fun retry() {
        val key = pendingDocumentKey ?: return
        load(key)
    }
}
