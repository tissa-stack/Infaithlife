package com.infaithlife.android.data.auth

import com.infaithlife.android.util.writeLog
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ensures only one [auth/token/refresh] exchange runs at a time process-wide.
 *
 * Prevents refresh-token **reuse** detection when [SessionRepository.proactiveRefresh] and
 * [com.infaithlife.android.data.remote.interceptor.TokenRefreshInterceptor] would otherwise
 * call refresh concurrently with the same one-time refresh token.
 */
@Singleton
class AuthRefreshCoordinator @Inject constructor() {

    /** [wait]/[notifyAll] require [java.lang.Object], not [kotlin.Any]. */
    private val lock = java.lang.Object()
    private var inProgress = false
    @Volatile
    private var lastPeerSucceeded = false

    /**
     * The first caller runs [leaderWork]. Others block until it finishes, then receive
     * [RefreshSlot.Follower] (re-read tokens from [AuthTokenStore] / DataStore).
     */
    fun <T> runSerializedRefresh(leaderWork: () -> SerializedRefreshResult<T>): RefreshSlot<T> {
        synchronized(lock) {
            if (inProgress) {
                while (inProgress) {
                    try {
                        lock.wait()
                    } catch (e: InterruptedException) {
                        Thread.currentThread().interrupt()
                        writeLog("AuthRefreshCoordinator: interrupted while waiting for refresh")
                        return RefreshSlot.Follower(peerSucceeded = false)
                    }
                }
                writeLog("AuthRefreshCoordinator: joined after peer (success=$lastPeerSucceeded)")
                return RefreshSlot.Follower(peerSucceeded = lastPeerSucceeded)
            }
            inProgress = true
        }
        val outcome: SerializedRefreshResult<T> = try {
            leaderWork()
        } catch (e: Throwable) {
            synchronized(lock) {
                lastPeerSucceeded = false
                inProgress = false
                lock.notifyAll()
            }
            throw e
        }
        synchronized(lock) {
            lastPeerSucceeded = outcome is SerializedRefreshResult.Success<*>
            inProgress = false
            lock.notifyAll()
        }
        return RefreshSlot.Leader(outcome)
    }

    sealed class RefreshSlot<out T> {
        data class Leader<T>(val result: SerializedRefreshResult<T>) : RefreshSlot<T>()
        data class Follower(val peerSucceeded: Boolean) : RefreshSlot<Nothing>()
    }

    sealed class SerializedRefreshResult<out T> {
        data class Success<T>(val value: T) : SerializedRefreshResult<T>()
        data class Failure(val unrecoverable: Boolean) : SerializedRefreshResult<Nothing>()
    }
}
