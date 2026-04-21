package com.infaithlife.android.data.remote.interceptor

import com.infaithlife.android.BuildConfig
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.auth.SessionEventBus
import com.infaithlife.android.data.remote.api.TokenRefreshApi
import com.infaithlife.android.data.remote.dto.TokenRefreshRequest
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.util.writeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.internal.notifyAll
import okhttp3.internal.wait
import javax.inject.Inject

/**
 * On **401** or **403** with an auth-style JSON body, exchanges the refresh token for new tokens,
 * persists them, and retries once.
 *
 * When refresh fails due to invalid refresh credentials, the local session is cleared and a
 * [SessionEventBus.sessionExpired] event is emitted so the UI can redirect to the login screen.
 */
class TokenRefreshInterceptor @Inject constructor(
    private val authTokenStore: AuthTokenStore,
    private val tokenRefreshApi: TokenRefreshApi,
    private val sessionRepository: SessionRepository,
    private val sessionEventBus: SessionEventBus,
) : Interceptor {

    private val refreshLock = Any()
    private var refreshInFlight = false
    private var refreshAttemptId = 0L
    private var lastCompletedRefreshId = 0L
    private var lastRefreshSucceeded = false

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(HEADER_INFAITH_ALREADY_REFRESHED) == "true") {
            return chain.proceed(request)
        }

        val response = chain.proceed(request)
        if (!BuildConfig.ENABLE_TOKEN_REFRESH) {
            return response
        }
        if (!shouldRefreshForAuthFailure(response) || !shouldAttemptRefresh(request)) {
            return response
        }

        val sentBearer = request.header("Authorization")
            ?.removePrefix("Bearer")
            ?.trim()
            .orEmpty()

        val observedAccess = sentBearer.ifBlank { authTokenStore.peekToken().orEmpty() }

        val refreshToken = authTokenStore.peekRefreshToken().orEmpty().trim()
        if (refreshToken.isBlank()) {
            val hadAccessToken = authTokenStore.peekToken().orEmpty().isNotBlank() ||
                observedAccess.isNotBlank()
            if (hadAccessToken) {
                writeLog("TokenRefreshInterceptor: no refresh token for authenticated request, expiring session")
                runBlocking(Dispatchers.IO) {
                    sessionRepository.clearAuthAfterRefreshFailure()
                }
                sessionEventBus.notifySessionExpired()
            } else {
                // First install / anonymous usage: no authenticated session exists yet, so
                // avoid forcing navigation away from onboarding.
                writeLog("TokenRefreshInterceptor: no refresh token and no active session, skipping session-expired event")
            }
            return response
        }

        var leaderAttemptId = -1L
        synchronized(refreshLock) {
            val latestAccess = authTokenStore.peekToken().orEmpty()
            if (latestAccess.isNotBlank() && observedAccess.isNotBlank() && latestAccess != observedAccess) {
                // Another concurrent request already refreshed the token while this one was
                // waiting on the lock — just retry with the already-updated token.
                response.close()
                return retryWithAccessToken(chain, request, latestAccess)
            }

            if (refreshInFlight) {
                val waitingForAttempt = refreshAttemptId
                writeLog("TokenRefreshInterceptor: waiting for in-flight refresh #$waitingForAttempt")
                while (refreshInFlight) {
                    try {
                        refreshLock.wait()
                    } catch (interrupted: InterruptedException) {
                        Thread.currentThread().interrupt()
                        writeLog("TokenRefreshInterceptor: interrupted while waiting for refresh")
                        return response
                    }
                }
                val latestAfterWait = authTokenStore.peekToken().orEmpty()
                if (
                    lastCompletedRefreshId >= waitingForAttempt &&
                    lastRefreshSucceeded &&
                    latestAfterWait.isNotBlank()
                ) {
                    writeLog("TokenRefreshInterceptor: joined successful refresh #$waitingForAttempt, retrying request")
                    response.close()
                    return retryWithAccessToken(chain, request, latestAfterWait)
                }
                writeLog("TokenRefreshInterceptor: joined refresh did not produce usable token")
                return response
            }

            refreshInFlight = true
            refreshAttemptId += 1
            leaderAttemptId = refreshAttemptId
            writeLog("TokenRefreshInterceptor: starting refresh #$leaderAttemptId")
        }

        val refreshResult = performRefresh(refreshToken)

        synchronized(refreshLock) {
            refreshInFlight = false
            lastCompletedRefreshId = leaderAttemptId
            lastRefreshSucceeded = refreshResult is RefreshResult.Success
            refreshLock.notifyAll()
        }

        return when (refreshResult) {
            is RefreshResult.Success -> {
                writeLog("TokenRefreshInterceptor: refresh #$leaderAttemptId succeeded")
                runBlocking(Dispatchers.IO) {
                    sessionRepository.applyRefreshedTokens(
                        accessToken = refreshResult.newAccessToken,
                        refreshToken = refreshResult.newRefreshToken,
                        expiresInSeconds = refreshResult.expiresInSeconds,
                    )
                }
                authTokenStore.setSession(
                    refreshResult.newAccessToken,
                    refreshResult.newRefreshToken ?: refreshToken,
                )
                response.close()
                retryWithAccessToken(chain, request, refreshResult.newAccessToken)
            }
            is RefreshResult.Unrecoverable -> {
                writeLog("TokenRefreshInterceptor: refresh #$leaderAttemptId rejected (${refreshResult.reason}), expiring session")
                runBlocking(Dispatchers.IO) {
                    sessionRepository.clearAuthAfterRefreshFailure()
                }
                sessionEventBus.notifySessionExpired()
                response
            }
            is RefreshResult.TransientFailure -> {
                writeLog("TokenRefreshInterceptor: refresh #$leaderAttemptId transient failure (${refreshResult.reason})")
                response
            }
        }
    }

    private fun retryWithAccessToken(
        chain: Interceptor.Chain,
        request: okhttp3.Request,
        accessToken: String,
    ): Response {
        return chain.proceed(
            request.newBuilder()
                .header("Authorization", "Bearer $accessToken")
                .header(HEADER_INFAITH_ALREADY_REFRESHED, "true")
                .build(),
        )
    }

    private fun performRefresh(refreshToken: String): RefreshResult {
        val refreshHttp = try {
            tokenRefreshApi.refreshToken(TokenRefreshRequest(refreshToken = refreshToken)).execute()
        } catch (e: Exception) {
            return RefreshResult.TransientFailure(reason = "network_error:$e")
        }

        if (!refreshHttp.isSuccessful || refreshHttp.body() == null) {
            val httpCode = refreshHttp.code()
            refreshHttp.errorBody()?.close()
            return if (httpCode == 401 || httpCode == 403) {
                RefreshResult.Unrecoverable(reason = "http_$httpCode")
            } else {
                RefreshResult.TransientFailure(reason = "http_$httpCode")
            }
        }

        val body = refreshHttp.body()!!
        val newAccess = body.accessToken?.trim().orEmpty()
        if (newAccess.isBlank()) {
            return RefreshResult.Unrecoverable(reason = "blank_access_token")
        }
        return RefreshResult.Success(
            newAccessToken = newAccess,
            newRefreshToken = body.refreshToken?.trim()?.takeIf { it.isNotBlank() },
            expiresInSeconds = body.expiresIn?.toLong(),
        )
    }

    private fun shouldRefreshForAuthFailure(response: Response): Boolean {
        return when (response.code) {
            401 -> true
            403 -> {
                val snippet = runCatching {
                    response.peekBody(8192).string()
                }.getOrDefault("")
                snippet.contains("not authenticated", ignoreCase = true) ||
                    snippet.contains("could not validate credentials", ignoreCase = true) ||
                    snippet.contains("invalid token", ignoreCase = true)
            }
            else -> false
        }
    }

    private fun shouldAttemptRefresh(request: okhttp3.Request): Boolean {
        val path = request.url.encodedPath
        if (path.contains("auth/oauth", ignoreCase = true)) return false
        if (path.contains("auth/guest", ignoreCase = true)) return false
        if (path.contains("auth/token/refresh", ignoreCase = true)) return false
        if (path.contains("auth/logout", ignoreCase = true)) return false
        return true
    }

    private sealed interface RefreshResult {
        data class Success(
            val newAccessToken: String,
            val newRefreshToken: String?,
            val expiresInSeconds: Long?,
        ) : RefreshResult

        data class Unrecoverable(val reason: String) : RefreshResult
        data class TransientFailure(val reason: String) : RefreshResult
    }
}
