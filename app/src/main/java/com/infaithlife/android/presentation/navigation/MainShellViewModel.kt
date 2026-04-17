package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.navigation.GuestLoginReturn
import com.infaithlife.android.navigation.GuestLoginReturnCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainShellViewModel @Inject constructor(
    sessionRepository: SessionRepository,
    private val guestLoginReturnCoordinator: GuestLoginReturnCoordinator,
) : ViewModel() {

    val isGuest: StateFlow<Boolean> = sessionRepository.observeIsGuest()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setGuestLoginReturn(target: GuestLoginReturn) {
        guestLoginReturnCoordinator.setPending(target)
    }

    fun peekGuestLoginReturn(): GuestLoginReturn? = guestLoginReturnCoordinator.peekPending()

    fun consumeGuestLoginReturn(): GuestLoginReturn? = guestLoginReturnCoordinator.consumePending()
}
