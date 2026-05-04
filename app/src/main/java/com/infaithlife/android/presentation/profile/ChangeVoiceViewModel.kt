package com.infaithlife.android.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.remote.dto.UpdateMyPreferencesRequestDto
import com.infaithlife.android.data.remote.dto.UserPreferencesDto
import com.infaithlife.android.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class ChangeVoiceUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String? = null,
    val selectedVoice: String = "female",
    val preferences: UserPreferencesDto? = null,
)

sealed interface ChangeVoiceEvent {
    /** [maleVoiceComingSoon] is true when the saved preference is male (audio not yet available). */
    data class Saved(val maleVoiceComingSoon: Boolean) : ChangeVoiceEvent
}

@HiltViewModel
class ChangeVoiceViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChangeVoiceUiState())
    val uiState: StateFlow<ChangeVoiceUiState> = _uiState.asStateFlow()

    private val _events = Channel<ChangeVoiceEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun loadPreferences(force: Boolean = false) {
        if (_uiState.value.loading) return
        if (!force && _uiState.value.preferences != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            userPreferencesRepository.getMyPreferences()
                .onSuccess { prefs ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            preferences = prefs,
                            selectedVoice = prefs.voiceGender?.ifBlank { null } ?: "female",
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            errorMessage = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun selectVoice(voice: String) {
        _uiState.update { it.copy(selectedVoice = voice) }
    }

    fun saveVoice() {
        val snap = _uiState.value
        if (snap.saving) return
        val existing = snap.preferences
        val request = UpdateMyPreferencesRequestDto(
            voiceGender = snap.selectedVoice,
            privacyData = existing?.privacyData ?: true,
            privacyLocation = existing?.privacyLocation ?: true,
            privacyMarketing = existing?.privacyMarketing ?: true,
            languageCode = existing?.languageCode?.ifBlank { null } ?: "en",
        )

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, errorMessage = null) }
            userPreferencesRepository.updateMyPreferences(request)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            saving = false,
                            preferences = updated,
                            selectedVoice = updated.voiceGender?.ifBlank { null } ?: it.selectedVoice,
                        )
                    }
                    val savedGender =
                        updated.voiceGender?.ifBlank { null } ?: snap.selectedVoice
                    val maleComingSoon = savedGender.equals("male", ignoreCase = true)
                    _events.send(ChangeVoiceEvent.Saved(maleVoiceComingSoon = maleComingSoon))
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            saving = false,
                            errorMessage = e.userMessage(appContext),
                        )
                    }
                }
        }
    }

    fun consumeError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

