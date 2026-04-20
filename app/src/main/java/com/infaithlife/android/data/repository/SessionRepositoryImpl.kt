package com.infaithlife.android.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.remote.api.TokenRefreshApi
import com.infaithlife.android.data.remote.dto.TokenRefreshRequest
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.util.writeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val authTokenStore: AuthTokenStore,
    private val tokenRefreshApi: TokenRefreshApi,
) : SessionRepository {
    private val proactiveRefreshLock = Any()
    @Volatile
    private var proactiveRefreshInFlight = false

    override suspend fun hydrateAuthFromDisk() {
        val prefs = dataStore.data.first()
        val access = prefs[KEY_ACCESS].orEmpty()
        val refresh = prefs[KEY_REFRESH].orEmpty()
        if (access.isNotEmpty()) {
            authTokenStore.setSession(access, refresh)
        } else {
            authTokenStore.clearSession()
        }
    }

    override suspend fun proactiveRefresh(): Boolean {
        synchronized(proactiveRefreshLock) {
            if (proactiveRefreshInFlight) {
                writeLog("SessionRepository: proactiveRefresh join existing run")
                return false
            }
            proactiveRefreshInFlight = true
        }
        try {
            val prefs = dataStore.data.first()
            val storedRefresh = prefs[KEY_REFRESH].orEmpty()
            // Guests have no refresh token — nothing to do.
            if (storedRefresh.isBlank()) {
                writeLog("SessionRepository: proactiveRefresh skipped (no refresh token)")
                return false
            }
            writeLog("SessionRepository: proactiveRefresh started")

            val result = try {
                withContext(Dispatchers.IO) {
                    tokenRefreshApi.refreshToken(TokenRefreshRequest(refreshToken = storedRefresh)).execute()
                }
            } catch (_: Exception) {
                // Network unavailable at launch — keep the old token; the reactive interceptor will
                // handle the first 401 once connectivity is restored.
                writeLog("SessionRepository: proactiveRefresh transient network failure")
                return false
            }

            if (!result.isSuccessful || result.body() == null) {
                // Server explicitly rejected the refresh token — the session is dead.
                if (result.code() == 401 || result.code() == 403) {
                    writeLog("SessionRepository: proactiveRefresh rejected (${result.code()}); clearing auth")
                    clearAuthAfterRefreshFailure()
                } else {
                    writeLog("SessionRepository: proactiveRefresh transient http=${result.code()}")
                }
                result.errorBody()?.close()
                return false
            }

            val body = result.body()!!
            val newAccess = body.accessToken?.trim().orEmpty()
            val newRefresh = body.refreshToken?.trim().orEmpty()

            if (newAccess.isBlank()) {
                writeLog("SessionRepository: proactiveRefresh invalid body (blank access); clearing auth")
                clearAuthAfterRefreshFailure()
                return false
            }

            val resolvedRefresh = newRefresh.ifBlank { storedRefresh }
            applyRefreshedTokens(
                accessToken = newAccess,
                refreshToken = resolvedRefresh,
                expiresInSeconds = body.expiresIn?.toLong(),
            )
            // applyRefreshedTokens already calls authTokenStore.setSession, but set it
            // again explicitly to guarantee the in-memory store is always up to date.
            authTokenStore.setSession(newAccess, resolvedRefresh)
            writeLog("SessionRepository: proactiveRefresh succeeded")
            return true
        } finally {
            synchronized(proactiveRefreshLock) {
                proactiveRefreshInFlight = false
            }
        }
    }

    override suspend fun resolveStartDestination(): AppStartDestination {
        val prefs = dataStore.data.first()
        val interestsDone = prefs[KEY_INTERESTS_COMPLETED] == true
        if (interestsDone) return AppStartDestination.Main

        val hasAccess = !prefs[KEY_ACCESS].isNullOrEmpty()
        if (!hasAccess) return AppStartDestination.Onboarding
        val isGuest = prefs[KEY_GUEST] == true
        // Guest tokens cannot call /users/me/interests; skip that screen and open main.
        if (isGuest) return AppStartDestination.Main
        return AppStartDestination.SelectInterests
    }

    override suspend fun persistOAuthSession(
        accessToken: String,
        refreshToken: String,
        resetOnboardingProgress: Boolean,
    ) {
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
            p[KEY_REFRESH] = refreshToken
            p[KEY_GUEST] = false
            p.remove(KEY_GUEST_EXPIRES_AT)
            if (resetOnboardingProgress) {
                p[KEY_INTERESTS_COMPLETED] = false
            }
        }
        authTokenStore.setSession(accessToken, refreshToken)
    }

    override suspend fun persistGuestSession(accessToken: String, expiresInSeconds: Long) {
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
            p.remove(KEY_REFRESH)
            p[KEY_GUEST] = true
            p[KEY_GUEST_EXPIRES_AT] = expiresInSeconds
            p[KEY_INTERESTS_COMPLETED] = false
            p.clearUserProfile()
        }
        authTokenStore.setSession(accessToken, "")
    }

    override fun observeIsGuest(): Flow<Boolean> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[KEY_GUEST] == true }

    override fun observeUserProfile(): Flow<GoogleProfileSnapshot> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            GoogleProfileSnapshot(
                displayName = prefs[KEY_USER_DISPLAY_NAME].orEmpty(),
                givenName = prefs[KEY_USER_GIVEN_NAME].orEmpty(),
                familyName = prefs[KEY_USER_FAMILY_NAME].orEmpty(),
                email = prefs[KEY_USER_EMAIL].orEmpty(),
                photoUrl = prefs[KEY_USER_PHOTO_URL],
            )
        }

    override suspend fun persistGoogleProfile(profile: GoogleProfileSnapshot) {
        dataStore.edit { p ->
            p[KEY_USER_DISPLAY_NAME] = profile.displayName
            p[KEY_USER_GIVEN_NAME] = profile.givenName
            p[KEY_USER_FAMILY_NAME] = profile.familyName
            p[KEY_USER_EMAIL] = profile.email
            if (profile.photoUrl.isNullOrBlank()) {
                p.remove(KEY_USER_PHOTO_URL)
            } else {
                p[KEY_USER_PHOTO_URL] = profile.photoUrl
            }
        }
    }

    override suspend fun markInterestsCompleted() {
        dataStore.edit { it[KEY_INTERESTS_COMPLETED] = true }
    }

    override suspend fun applyRefreshedTokens(
        accessToken: String?,
        refreshToken: String?,
        expiresInSeconds: Long?,
    ) {
        val prefs = dataStore.data.first()
        val isGuest = prefs[KEY_GUEST] == true
        val existingRefresh = prefs[KEY_REFRESH].orEmpty()
        val resolvedRefresh = refreshToken?.takeIf { it.isNotBlank() } ?: existingRefresh
        val resolvedAccess = accessToken?.takeIf { it.isNotBlank() } ?: prefs[KEY_ACCESS].orEmpty()
        dataStore.edit { p ->
            if (resolvedAccess.isNotEmpty()) {
                p[KEY_ACCESS] = resolvedAccess
            }
            if (isGuest) {
                if (resolvedRefresh.isBlank()) {
                    p.remove(KEY_REFRESH)
                } else {
                    p[KEY_REFRESH] = resolvedRefresh
                }
                expiresInSeconds?.let { p[KEY_GUEST_EXPIRES_AT] = it }
            } else {
                if (resolvedRefresh.isBlank()) {
                    p.remove(KEY_REFRESH)
                } else {
                    p[KEY_REFRESH] = resolvedRefresh
                }
            }
        }
        authTokenStore.setSession(
            resolvedAccess.takeIf { it.isNotEmpty() },
            resolvedRefresh,
        )
    }

    override suspend fun clearAuthAfterRefreshFailure() {
        dataStore.edit { p ->
            p.remove(KEY_ACCESS)
            p.remove(KEY_REFRESH)
            p[KEY_GUEST] = false
            p.remove(KEY_GUEST_EXPIRES_AT)
            p.clearUserProfile()
        }
        authTokenStore.clearSession()
    }

    override suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.clearUserProfile() {
        remove(KEY_USER_DISPLAY_NAME)
        remove(KEY_USER_GIVEN_NAME)
        remove(KEY_USER_FAMILY_NAME)
        remove(KEY_USER_EMAIL)
        remove(KEY_USER_PHOTO_URL)
    }

    companion object {
        private val KEY_ACCESS = stringPreferencesKey("access_token")
        private val KEY_REFRESH = stringPreferencesKey("refresh_token")
        private val KEY_GUEST = booleanPreferencesKey("is_guest")
        private val KEY_GUEST_EXPIRES_AT = longPreferencesKey("guest_expires_at")
        private val KEY_INTERESTS_COMPLETED = booleanPreferencesKey("interests_completed")

        private val KEY_USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        private val KEY_USER_GIVEN_NAME = stringPreferencesKey("user_given_name")
        private val KEY_USER_FAMILY_NAME = stringPreferencesKey("user_family_name")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_USER_PHOTO_URL = stringPreferencesKey("user_photo_url")
    }
}
