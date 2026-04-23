package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.repository.NotificationsRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.navigation.GuestLoginReturn
import com.infaithlife.android.navigation.GuestLoginReturnCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainShellViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val guestLoginReturnCoordinator: GuestLoginReturnCoordinator,
    private val notificationsRepository: NotificationsRepository,
) : ViewModel() {

    val isGuest: StateFlow<Boolean> = sessionRepository.observeIsGuest()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _unreadNotificationCount = MutableStateFlow(0)
    val unreadNotificationCount: StateFlow<Int> = _unreadNotificationCount.asStateFlow()

    init {
        isGuest
            .onEach { guest -> if (guest) _unreadNotificationCount.value = 0 }
            .launchIn(viewModelScope)
    }

    fun refreshUnreadNotificationCount(isGuest: Boolean) {
        if (isGuest) {
            _unreadNotificationCount.value = 0
            return
        }
        viewModelScope.launch {
            refreshSessionThenUnreadCount(isGuest = false)
        }
    }

    /**
     * Runs [SessionRepository.proactiveRefresh] before notification API so the access token is
     * valid — avoids a 401 + second concurrent refresh (refresh-token reuse).
     */
    suspend fun refreshSessionThenUnreadCount(isGuest: Boolean) {
        if (!isGuest) {
            sessionRepository.proactiveRefresh()
        }
        if (isGuest) {
            _unreadNotificationCount.value = 0
            return
        }
        notificationsRepository.unreadCount()
            .onSuccess { _unreadNotificationCount.value = it }
    }

    fun setGuestLoginReturn(target: GuestLoginReturn) {
        guestLoginReturnCoordinator.setPending(target)
    }

    fun peekGuestLoginReturn(): GuestLoginReturn? = guestLoginReturnCoordinator.peekPending()

    fun consumeGuestLoginReturn(): GuestLoginReturn? = guestLoginReturnCoordinator.consumePending()
}
