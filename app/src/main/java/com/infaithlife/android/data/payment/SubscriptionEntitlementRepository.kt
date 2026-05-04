package com.infaithlife.android.data.payment

import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Combines Google Play entitlement with server profile role (rent / premium / paid), matching [HomeViewModel].
 */
@Singleton
class SubscriptionEntitlementRepository @Inject constructor(
    private val iapManager: IAPManager,
    private val userProfileRepository: UserProfileRepository,
    private val sessionRepository: SessionRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _serverPremiumRole = MutableStateFlow(false)

    val hasFullAudio: StateFlow<Boolean> = combine(
        iapManager.isPremium,
        _serverPremiumRole,
    ) { play, server -> play || server }
        .stateIn(scope, SharingStarted.Eagerly, false)

    init {
        scope.launch {
            sessionRepository.observeIsGuest()
                .distinctUntilChanged()
                .collect { guest ->
                    if (guest) {
                        _serverPremiumRole.value = false
                    } else {
                        refreshFromServer()
                    }
                }
        }
    }

    fun refreshFromServer() {
        scope.launch(Dispatchers.IO) {
            if (sessionRepository.observeIsGuest().first()) return@launch
            userProfileRepository.getMyProfile().onSuccess { profile ->
                val role = profile.role?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                val rented =
                    role.contains("rent") || role.contains("premium") || role.contains("paid")
                _serverPremiumRole.value = rented
            }
            runCatching { iapManager.refreshServerMirrorBestEffort() }
        }
    }
}
