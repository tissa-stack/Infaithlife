package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.auth.SessionCallThrottle
import com.infaithlife.android.data.auth.SessionEventBus
import com.infaithlife.android.data.payment.IAPManager
import com.infaithlife.android.data.payment.SubscriptionEntitlementRepository
import com.infaithlife.android.data.local.UserActivityCache
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.CalendarRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.UserActivityRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import com.infaithlife.android.util.writeLog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class RootNavViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionEventBus: SessionEventBus,
    private val bibleRepository: BibleRepository,
    private val calendarRepository: CalendarRepository,
    private val userProfileRepository: UserProfileRepository,
    private val userActivityRepository: UserActivityRepository,
    private val userActivityCache: UserActivityCache,
    private val sessionCallThrottle: SessionCallThrottle,
    private val iapManager: IAPManager,
    private val subscriptionEntitlementRepository: SubscriptionEntitlementRepository,
) : ViewModel() {
    @Volatile
    private var hydrated = false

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
            sessionRepository.hydrateAuthFromDisk()
            sessionRepository.proactiveRefresh()
            val resolvedStart = sessionRepository.resolveStartDestination()
            hydrated = true
            _startDestination.value = resolvedStart
            // Show the UI immediately after auth is resolved — warmup runs in the background.
            _isReady.value = true

            launch { warmAuthenticatedSessionIfNeeded(resolvedStart) }
            launch { bibleRepository.prefetchDefaultBible() }
            launch { calendarRepository.prefetchSurroundingMonths() }
        }
    }

    fun refreshOnForeground() {
        if (!hydrated) return
        viewModelScope.launch {
            if (!sessionCallThrottle.shouldRun(KEY_FOREGROUND_REFRESH, FOREGROUND_REFRESH_MIN_INTERVAL_MS)) {
                return@launch
            }
            writeLog("RootNavViewModel: app foregrounded, proactive refresh")
            sessionRepository.proactiveRefresh()
            withContext(Dispatchers.IO) {
                iapManager.refreshEntitlements()
            }
            subscriptionEntitlementRepository.refreshFromServer()
        }
    }

    /**
     * Splash startup contract for signed-in users:
     * 1) refresh tokens (done before this method),
     * 2) hydrate profile from /users/me,
     * 3) hydrate activity stats from /users/me/activity,
     * 4) sync saved verses to local cache.
     */
    private suspend fun warmAuthenticatedSessionIfNeeded(start: AppStartDestination) {
        if (start == AppStartDestination.Onboarding || start == AppStartDestination.SignIn) return
        val isGuest = sessionRepository.observeIsGuest().first()
        if (isGuest) return

        // Run all three bootstrap calls concurrently to minimise total time.
        coroutineScope {
            if (sessionCallThrottle.shouldRun(KEY_PROFILE_ME_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                launch {
                    userProfileRepository.getMyProfile()
                        .onSuccess { profile ->
                            val snapshot = GoogleProfileSnapshot(
                                displayName = profile.fullName.trim(),
                                givenName = profile.firstName.trim(),
                                familyName = profile.lastName.trim(),
                                email = profile.email.trim(),
                                photoUrl = profile.avatarUrl?.trim()?.takeIf { it.isNotBlank() },
                            )
                            sessionRepository.persistGoogleProfile(snapshot)
                        }
                        .onFailure {
                            writeLog("RootNavViewModel: splash profile hydrate failed")
                        }
                }
            }

            if (sessionCallThrottle.shouldRun(KEY_PROFILE_ACTIVITY_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                launch {
                    userActivityRepository.getMyActivityStats()
                        .onSuccess { stats ->
                            userActivityCache.write(stats)
                        }
                        .onFailure {
                            writeLog("RootNavViewModel: splash activity hydrate failed")
                        }
                }
            }

            if (sessionCallThrottle.shouldRun(KEY_PROFILE_SAVED_SYNC_BOOTSTRAP, PROFILE_BOOTSTRAP_MIN_INTERVAL_MS)) {
                launch {
                    bibleRepository.syncUserSavedBibleContentToLocal()
                        .onFailure {
                            writeLog("RootNavViewModel: splash saved-content sync failed")
                        }
                }
            }
        }
    }

    private companion object {
        private const val KEY_FOREGROUND_REFRESH = "root_foreground_refresh"
        private const val FOREGROUND_REFRESH_MIN_INTERVAL_MS = 2 * 60 * 1000L
        private const val KEY_PROFILE_ME_BOOTSTRAP = "profile_me_bootstrap"
        private const val KEY_PROFILE_ACTIVITY_BOOTSTRAP = "profile_activity_bootstrap"
        private const val KEY_PROFILE_SAVED_SYNC_BOOTSTRAP = "profile_saved_sync_bootstrap"
        private const val PROFILE_BOOTSTRAP_MIN_INTERVAL_MS = 2 * 60 * 1000L
    }
}
