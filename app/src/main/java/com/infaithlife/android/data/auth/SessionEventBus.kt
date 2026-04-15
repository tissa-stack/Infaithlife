package com.infaithlife.android.data.auth

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide bus for auth lifecycle events emitted from the network layer (OkHttp interceptors)
 * that need to be acted on by the navigation layer.
 */
@Singleton
class SessionEventBus @Inject constructor() {

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /**
     * Emits when the session is unrecoverably expired (refresh failed or no valid tokens remain).
     * Collectors should navigate the user to the login screen.
     */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    fun notifySessionExpired() {
        _sessionExpired.tryEmit(Unit)
    }
}
