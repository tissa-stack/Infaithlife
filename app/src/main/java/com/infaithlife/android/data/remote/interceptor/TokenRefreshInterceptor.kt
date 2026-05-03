package com.infaithlife.android.data.remote.interceptor

import com.infaithlife.android.BuildConfig
import com.infaithlife.android.data.auth.AuthRefreshCoordinator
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
import javax.inject.Inject
import javax.inject.Provider

/**
 * On **401** or **403** with an auth-style JSON body, exchanges the refresh token for new tokens,
 * persists them, and retries once.
 *
 * Refresh is serialized with [AuthRefreshCoordinator] so this never runs concurrently with
 * [SessionRepository.proactiveRefresh] (avoids one-time refresh token reuse / session revocation).
 */
class TokenRefreshInterceptor @Inject constructor(
    private val authTokenStore: AuthTokenStore,
    private val tokenRefreshApi: TokenRefreshApi,
    /** [Provider] breaks Dagger cycle: OkHttp → this → SessionRepository → InterestsRepository → API → OkHttp. */
    private val sessionRepository: Provider<SessionRepository>,
    private val sessionEventBus: SessionEventBus,
    private val authRefreshCoordinator: AuthRefreshCoordinator,
) : Interceptor {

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
                // Avoid destructive logout when refresh token is unexpectedly absent (cold-start race,
                // stale in-memory token store, or upstream token response anomaly). Let app-level
                // session bootstrap decide next navigation instead of forcing sign-out here.
                writeLog("TokenRefreshInterceptor: no refresh token for authenticated request; skip forced logout")
            } else {
                writeLog("TokenRefreshInterceptor: no refresh token and no active session, skipping session-expired event")
            }
            return response
        }

        val latestAccess = authTokenStore.peekToken().orEmpty()
        if (latestAccess.isNotBlank() && observedAccess.isNotBlank() && latestAccess != observedAccess) {
            response.close()
            return retryWithAccessToken(chain, request, latestAccess)
        }

        writeLog("TokenRefreshInterceptor: serialized refresh for 401/403")
        val slot = authRefreshCoordinator.runSerializedRefresh {
            when (val r = performRefresh(refreshToken)) {
                is RefreshResult.Success -> {
                    runBlocking(Dispatchers.IO) {
                        sessionRepository.get().applyRefreshedTokens(
                            accessToken = r.newAccessToken,
                            refreshToken = r.newRefreshToken,
                            expiresInSeconds = r.expiresInSeconds,
                        )
                    }
                    authTokenStore.setSession(
                        r.newAccessToken,
                        r.newRefreshToken ?: refreshToken,
                    )
                    AuthRefreshCoordinator.SerializedRefreshResult.Success(r.newAccessToken)
                }
                is RefreshResult.Unrecoverable ->
                    AuthRefreshCoordinator.SerializedRefreshResult.Failure(unrecoverable = true)
                is RefreshResult.TransientFailure ->
                    AuthRefreshCoordinator.SerializedRefreshResult.Failure(unrecoverable = false)
            }
        }

        return when (slot) {
            is AuthRefreshCoordinator.RefreshSlot.Follower -> {
                if (slot.peerSucceeded) {
                    val token = authTokenStore.peekToken().orEmpty()
                    if (token.isNotBlank()) {
                        response.close()
                        retryWithAccessToken(chain, request, token)
                    } else {
                        response
                    }
                } else {
                    response
                }
            }
            is AuthRefreshCoordinator.RefreshSlot.Leader -> when (val res = slot.result) {
                is AuthRefreshCoordinator.SerializedRefreshResult.Success -> {
                    response.close()
                    retryWithAccessToken(chain, request, res.value)
                }
                is AuthRefreshCoordinator.SerializedRefreshResult.Failure -> {
                    if (res.unrecoverable) {
                        writeLog("TokenRefreshInterceptor: refresh rejected, expiring session")
                        runBlocking(Dispatchers.IO) {
                            sessionRepository.get().clearAuthAfterRefreshFailure()
                        }
                        sessionEventBus.notifySessionExpired()
                    } else {
                        writeLog("TokenRefreshInterceptor: refresh transient failure")
                    }
                    response
                }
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
        var attempt = 0
        while (true) {
            val refreshHttp = try {
                tokenRefreshApi.refreshToken(TokenRefreshRequest(refreshToken = refreshToken)).execute()
            } catch (e: Exception) {
                writeLog("TokenRefreshInterceptor: refresh network error (attempt ${attempt + 1}/$REFRESH_MAX_ATTEMPTS): $e")
                if (attempt >= REFRESH_MAX_ATTEMPTS - 1) {
                    return RefreshResult.TransientFailure(reason = "network_error:$e")
                }
                attempt++
                Thread.sleep(REFRESH_RETRY_BASE_MS * attempt)
                continue
            }

            if (!refreshHttp.isSuccessful || refreshHttp.body() == null) {
                val httpCode = refreshHttp.code()
                refreshHttp.errorBody()?.close()
                if (httpCode == 401 || httpCode == 403) {
                    return RefreshResult.Unrecoverable(reason = "http_$httpCode")
                }
                writeLog(
                    "TokenRefreshInterceptor: refresh transient http=$httpCode " +
                        "(attempt ${attempt + 1}/$REFRESH_MAX_ATTEMPTS)",
                )
                if (attempt >= REFRESH_MAX_ATTEMPTS - 1) {
                    return RefreshResult.TransientFailure(reason = "http_$httpCode")
                }
                attempt++
                Thread.sleep(REFRESH_RETRY_BASE_MS * attempt)
                continue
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

    private companion object {
        private const val REFRESH_MAX_ATTEMPTS = 3
        private const val REFRESH_RETRY_BASE_MS = 250L
    }
}
