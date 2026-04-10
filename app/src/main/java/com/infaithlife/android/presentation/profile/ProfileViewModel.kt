package com.infaithlife.android.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                sessionRepository.observeUserProfile(),
                sessionRepository.observeIsGuest(),
            ) { profile, guest -> profile to guest }
                .collect { (profile, guest) ->
                    _uiState.update {
                        it.copy(
                            googleProfile = profile,
                            isGuest = guest,
                            profileLoading = false,
                        )
                    }
                }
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
}

data class ProfileUiState(
    val logoutInProgress: Boolean = false,
    val logoutError: String? = null,
    val googleProfile: GoogleProfileSnapshot = GoogleProfileSnapshot.Empty,
    val isGuest: Boolean = false,
    /** True until first user profile + guest flags are read from DataStore. */
    val profileLoading: Boolean = true,
)

sealed interface ProfileEvent {
    data object SignedOut : ProfileEvent
}
