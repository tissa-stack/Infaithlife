package com.infaithlife.android.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val authTokenStore: AuthTokenStore,
) : SessionRepository {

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
        dataStore.edit { p ->
            p[KEY_INTERESTS_COMPLETED] = true
        }
    }

    override suspend fun applyRefreshedTokens(
        accessToken: String,
        refreshToken: String?,
        expiresInSeconds: Long?,
    ) {
        val prefs = dataStore.data.first()
        val isGuest = prefs[KEY_GUEST] == true
        val existingRefresh = prefs[KEY_REFRESH].orEmpty()
        val resolvedRefresh = refreshToken?.takeIf { it.isNotBlank() } ?: existingRefresh
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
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
        authTokenStore.setSession(accessToken, resolvedRefresh)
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

    private companion object {
        val KEY_ACCESS = stringPreferencesKey("access_token")
        val KEY_REFRESH = stringPreferencesKey("refresh_token")
        val KEY_INTERESTS_COMPLETED = booleanPreferencesKey("interests_completed")
        val KEY_GUEST = booleanPreferencesKey("guest_session")
        val KEY_GUEST_EXPIRES_AT = longPreferencesKey("guest_expires_in_seconds")
        val KEY_USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val KEY_USER_GIVEN_NAME = stringPreferencesKey("user_given_name")
        val KEY_USER_FAMILY_NAME = stringPreferencesKey("user_family_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_USER_PHOTO_URL = stringPreferencesKey("user_photo_url")
    }
}
