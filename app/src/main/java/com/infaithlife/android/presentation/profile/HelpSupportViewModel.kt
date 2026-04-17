package com.infaithlife.android.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.remote.dto.SupportTicketCreateRequestDto
import com.infaithlife.android.domain.repository.SupportRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HelpFaqItem(
    val question: String,
    val answer: String,
)

data class HelpSupportUiState(
    val faqsLoading: Boolean = false,
    val faqs: List<HelpFaqItem> = emptyList(),
    val faqsError: String? = null,
    val ticketSubmitting: Boolean = false,
    val ticketError: String? = null,
    /** Incremented on each successful ticket submission (one-shot UI signal). */
    val ticketSuccessNonce: Long = 0L,
)

@HiltViewModel
class HelpSupportViewModel @Inject constructor(
    private val supportRepository: SupportRepository,
    private val userProfileRepository: UserProfileRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HelpSupportUiState())
    val uiState: StateFlow<HelpSupportUiState> = _uiState.asStateFlow()

    fun loadFaqs(force: Boolean = true) {
        val snap = _uiState.value
        if (snap.faqsLoading) return
        if (!force && snap.faqs.isNotEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    faqsLoading = true,
                    faqsError = null,
                )
            }
            supportRepository.getFaqs(category = null)
                .onSuccess { list ->
                    val mapped = list
                        .asSequence()
                        .sortedBy { it.sortOrder ?: Int.MAX_VALUE }
                        .mapNotNull { dto ->
                            val q = dto.question.trim()
                            val a = dto.answer.trim()
                            if (q.isBlank() || a.isBlank()) null else HelpFaqItem(question = q, answer = a)
                        }
                        .toList()

                    _uiState.update {
                        it.copy(
                            faqsLoading = false,
                            faqs = mapped,
                            faqsError = null,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            faqsLoading = false,
                            faqsError = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun submitBugReport(message: String) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return
        val snap = _uiState.value
        if (snap.ticketSubmitting) return

        viewModelScope.launch {
            _uiState.update { it.copy(ticketSubmitting = true, ticketError = null) }

            val email = userProfileRepository.getMyProfile()
                .map { it.email.trim() }
                .getOrElse { "" }
                .ifBlank { "unknown@example.com" }

            val request = SupportTicketCreateRequestDto(
                subject = "Bug Report",
                message = trimmed,
                category = "bug",
                email = email,
            )

            supportRepository.createSupportTicket(request)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            ticketSubmitting = false,
                            ticketError = null,
                            ticketSuccessNonce = it.ticketSuccessNonce + 1,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            ticketSubmitting = false,
                            ticketError = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun consumeTicketError() {
        _uiState.update { it.copy(ticketError = null) }
    }

    fun consumeFaqsError() {
        _uiState.update { it.copy(faqsError = null) }
    }
}
