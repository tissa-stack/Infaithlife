package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.auth.SessionCallThrottle
import com.infaithlife.android.data.payment.SubscriptionEntitlementRepository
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
    private val sessionCallThrottle: SessionCallThrottle,
    subscriptionEntitlementRepository: SubscriptionEntitlementRepository,
) : ViewModel() {

    val isGuest: StateFlow<Boolean> = sessionRepository.observeIsGuest()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Play Billing premium OR server role (rent/premium/paid). */
    val hasFullAudio: StateFlow<Boolean> = subscriptionEntitlementRepository.hasFullAudio

    private val _unreadNotificationCount = MutableStateFlow(0)
    val unreadNotificationCount: StateFlow<Int> = _unreadNotificationCount.asStateFlow()

    private val _showPaywall = MutableStateFlow(false)
    val showPaywall: StateFlow<Boolean> = _showPaywall.asStateFlow()

    fun openPaywall() {
        _showPaywall.value = true
    }

    fun dismissPaywall() {
        _showPaywall.value = false
    }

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
     * OAuth: refresh access token before notification API to avoid 401 + concurrent refresh.
     */
    suspend fun refreshSessionThenUnreadCount(isGuest: Boolean) {
        if (!isGuest) {
            if (sessionCallThrottle.shouldRun(KEY_NOTIF_REFRESH, NOTIF_REFRESH_MIN_INTERVAL_MS)) {
                sessionRepository.proactiveRefresh()
            }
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

    private companion object {
        private const val KEY_NOTIF_REFRESH = "shell_notifications_refresh"
        private const val NOTIF_REFRESH_MIN_INTERVAL_MS = 2 * 60 * 1000L
    }
}
