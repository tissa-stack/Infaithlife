package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import kotlinx.coroutines.flow.Flow

/**
 * Persists onboarding/session flags and syncs tokens to [com.infaithlife.android.data.auth.AuthTokenStore].
 */
interface SessionRepository {

    suspend fun hydrateAuthFromDisk()

    /**
     * Called once at launch while the splash screen is still visible.
     * If a refresh token is stored on disk, exchanges it for a fresh access token so that the
     * very first API call after startup never hits a 401.
     * Returns true on success, false when there is nothing to refresh or a network error occurs
     * (in which case the reactive refresh in [TokenRefreshInterceptor] acts as a fallback).
     * Clears the session and returns false when the server explicitly rejects the refresh token.
     */
    suspend fun proactiveRefresh(): Boolean

    suspend fun resolveStartDestination(): AppStartDestination

    /**
     * @param resetOnboardingProgress Reserved for future use; interest completion is tracked per account
     *   in offline storage and is not reset on each OAuth sign-in.
     */
    suspend fun persistOAuthSession(
        accessToken: String,
        refreshToken: String,
        resetOnboardingProgress: Boolean = true,
    )

    /**
     * Guest session: access token only (no refresh). [observeIsGuest] is true until OAuth sign-in or logout.
     */
    suspend fun persistGuestSession(accessToken: String, expiresInSeconds: Long)

    fun observeIsGuest(): Flow<Boolean>

    fun observeUserProfile(): Flow<GoogleProfileSnapshot>

    suspend fun persistGoogleProfile(profile: GoogleProfileSnapshot)

    suspend fun markInterestsCompleted()

    /**
     * Persists tokens after a successful [api/v1/auth/token/refresh] call. Guest: keeps guest flag;
     * uses [refreshToken] when server returns one, otherwise clears stored refresh.
     */
    suspend fun applyRefreshedTokens(
        accessToken: String?,
        refreshToken: String?,
        expiresInSeconds: Long? = null,
    )

    /** Refresh failed or theft detection — clear auth tokens locally (interest completion lives in offline identity). */
    suspend fun clearAuthAfterRefreshFailure()

    suspend fun clearAll()
}
