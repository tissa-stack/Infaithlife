package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.auth.SessionEventBus
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootNavViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionEventBus: SessionEventBus,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _startDestination = MutableStateFlow(AppStartDestination.Onboarding)
    val startDestination: StateFlow<AppStartDestination> = _startDestination.asStateFlow()

    private val _forceLogout = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the session expired and the user must be sent back to the login screen. */
    val forceLogout: SharedFlow<Unit> = _forceLogout.asSharedFlow()

    init {
        viewModelScope.launch {
            sessionEventBus.sessionExpired.collect {
                _forceLogout.emit(Unit)
            }
        }
    }

    fun hydrate() {
        viewModelScope.launch {
            // 1. Load whatever is persisted on disk into the in-memory token store so that the
            //    refresh call below has access to the stored refresh token.
            sessionRepository.hydrateAuthFromDisk()
            // 2. Exchange the refresh token for a brand-new access token while the splash screen
            //    is still visible.  This guarantees that every API call fired after the app
            //    navigates to its first screen starts with a valid token — no startup 401s.
            sessionRepository.proactiveRefresh()
            // 3. Determine where to send the user and reveal the UI.
            _startDestination.value = sessionRepository.resolveStartDestination()
            _isReady.value = true
        }
    }
}