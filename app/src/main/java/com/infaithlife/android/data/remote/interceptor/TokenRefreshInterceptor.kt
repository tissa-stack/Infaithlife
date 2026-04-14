package com.infaithlife.android.data.remote.interceptor

import com.infaithlife.android.BuildConfig
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.remote.api.TokenRefreshApi
import com.infaithlife.android.data.remote.dto.TokenRefreshRequest
import com.infaithlife.android.domain.repository.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * On **401** or **403** with an auth-style JSON body, optionally exchanges refresh token (OAuth) or
 * current access token (guest) for new tokens, persists them, and retries once.
 *
 * - [BuildConfig.ENABLE_TOKEN_REFRESH]: when `false` (debug by default), no refresh is attempted;
 *   the original response is returned (login token only until it expires on the server).
 * - When refresh is enabled but fails, the session is **not** cleared (soft fail); the original
 *   error response is returned so the user can retry or sign in again without a silent full logout.
 */
class TokenRefreshInterceptor @Inject constructor(
    private val authTokenStore: AuthTokenStore,
    private val tokenRefreshApi: TokenRefreshApi,
    private val sessionRepository: SessionRepository,
) : Interceptor {

    private val refreshLock = Any()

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
        val currentAccess = authTokenStore.peekToken().orEmpty()
        val effectiveSentBearer = sentBearer.ifBlank { currentAccess }
        val canRefresh = effectiveSentBearer.isNotBlank() ||
            !authTokenStore.peekRefreshToken().isNullOrBlank()
        if (!canRefresh) {
            return response
        }

        synchronized(refreshLock) {
            val latestAccess = authTokenStore.peekToken().orEmpty()

            if (latestAccess.isNotBlank() && effectiveSentBearer.isNotBlank() && latestAccess != effectiveSentBearer) {
                response.close()
                val retry = request.newBuilder()
                    .removeHeader("Authorization")
                    .header(HEADER_INFAITH_ALREADY_REFRESHED, "true")
                    .build()
                return chain.proceed(retry)
            }

            val refreshBody = refreshCredential(effectiveSentBearer)
            if (refreshBody.isBlank()) {
                return response
            }

            val refreshHttp = try {
                tokenRefreshApi.refreshToken(TokenRefreshRequest(refreshToken = refreshBody)).execute()
            } catch (_: Exception) {
                null
            }

            if (refreshHttp == null || !refreshHttp.isSuccessful || refreshHttp.body() == null) {
                refreshHttp?.raw()?.close()
                return response
            }

            val body = try {
                refreshHttp.body()!!
            } finally {
                refreshHttp.raw().close()
            }

            val newAccess = body.accessToken?.trim().orEmpty()
            if (newAccess.isEmpty()) {
                return response
            }
            runBlocking(Dispatchers.IO) {
                sessionRepository.applyRefreshedTokens(
                    accessToken = newAccess,
                    refreshToken = body.refreshToken,
                    expiresInSeconds = body.expiresIn?.toLong(),
                )
            }
            val newRefresh = body.refreshToken?.trim().orEmpty()
            val refreshForStore =
                newRefresh.ifBlank { authTokenStore.peekRefreshToken().orEmpty() }
            authTokenStore.setSession(newAccess, refreshForStore)

            response.close()
            val retry = request.newBuilder()
                .removeHeader("Authorization")
                .header(HEADER_INFAITH_ALREADY_REFRESHED, "true")
                .build()
            return chain.proceed(retry)
        }
    }

    private fun refreshCredential(sentAccessToken: String): String {
        val storedRefresh = authTokenStore.peekRefreshToken()
        if (!storedRefresh.isNullOrBlank()) return storedRefresh
        return sentAccessToken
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
}
