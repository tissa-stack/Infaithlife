package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import kotlinx.coroutines.flow.Flow

/**
 * Persists onboarding/session flags and syncs tokens to [com.infaithlife.android.data.auth.AuthTokenStore].
 */
interface SessionRepository {

    suspend fun hydrateAuthFromDisk()

    suspend fun resolveStartDestination(): AppStartDestination

    /**
     * @param resetOnboardingProgress When false, keeps [markInterestsCompleted] as-is (e.g. guest upgraded via Google from main).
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

    /** Refresh failed or theft detection — clear auth tokens locally; keeps onboarding/interests flags. */
    suspend fun clearAuthAfterRefreshFailure()

    suspend fun clearAll()
}
