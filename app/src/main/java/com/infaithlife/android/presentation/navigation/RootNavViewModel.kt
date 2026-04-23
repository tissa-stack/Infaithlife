package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.auth.SessionEventBus
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.CalendarRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.util.writeLog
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
    private val bibleRepository: BibleRepository,
    private val calendarRepository: CalendarRepository,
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
            // 1. Load whatever is persisted on disk into the in-memory token store.
            sessionRepository.hydrateAuthFromDisk()
            // 2. Exchange the refresh token for a brand-new access token while the splash screen
            //    is still visible — no startup 401s.
            sessionRepository.proactiveRefresh()
            hydrated = true
            // 3. Determine where to send the user and reveal the UI.
            _startDestination.value = sessionRepository.resolveStartDestination()
            _isReady.value = true

            // 4. Fire-and-forget background prefetch: warm up the Bible cache so the Bible screen
            //    has instant book data the very first time it is opened.
            launch { bibleRepository.prefetchDefaultBible() }
            launch { calendarRepository.prefetchSurroundingMonths() }
            // 5. Sync saved verses + collection summaries into Room for offline-capable profile lists.
            launch { bibleRepository.syncUserSavedBibleContentToLocal() }
        }
    }

    fun refreshOnForeground() {
        if (!hydrated) return
        viewModelScope.launch {
            writeLog("RootNavViewModel: app foregrounded, proactive refresh")
            sessionRepository.proactiveRefresh()
        }
    }
}
