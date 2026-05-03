package com.infaithlife.android.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.infaithlife.android.data.auth.AccessTokenJwtParser
import com.infaithlife.android.data.auth.AuthRefreshCoordinator
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver
import com.infaithlife.android.data.remote.api.TokenRefreshApi
import com.infaithlife.android.data.remote.dto.TokenRefreshRequest
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.InterestsRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.util.writeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val authTokenStore: AuthTokenStore,
    private val tokenRefreshApi: TokenRefreshApi,
    private val offlineDownloadOwnerResolver: OfflineDownloadOwnerResolver,
    private val authRefreshCoordinator: AuthRefreshCoordinator,
    private val interestsRepository: InterestsRepository,
) : SessionRepository {

    override suspend fun hydrateAuthFromDisk() {
        val prefs = dataStore.data.first()
        val access = prefs[KEY_ACCESS].orEmpty()
        val refresh = prefs[KEY_REFRESH].orEmpty()
        if (access.isNotEmpty() || refresh.isNotEmpty()) {
            authTokenStore.setSession(
                accessToken = access.takeIf { it.isNotBlank() },
                refreshToken = refresh.takeIf { it.isNotBlank() },
            )
        } else {
            authTokenStore.clearSession()
        }
    }

    override suspend fun proactiveRefresh(): Boolean {
        val prefs = dataStore.data.first()
        val storedRefresh = prefs[KEY_REFRESH].orEmpty()
        // Guests have no refresh token — nothing to do.
        if (storedRefresh.isBlank()) {
            writeLog("SessionRepository: proactiveRefresh skipped (no refresh token)")
            return false
        }
        val access = prefs[KEY_ACCESS].orEmpty()
        if (AccessTokenJwtParser.isStillFresh(access)) {
            writeLog("SessionRepository: proactiveRefresh skipped (access JWT still fresh)")
            return true
        }
        writeLog("SessionRepository: proactiveRefresh started")

        return withContext(Dispatchers.IO) {
            val slot = authRefreshCoordinator.runSerializedRefresh {
                var attempt = 0
                while (true) {
                    val result = try {
                        tokenRefreshApi.refreshToken(TokenRefreshRequest(refreshToken = storedRefresh)).execute()
                    } catch (_: Exception) {
                        writeLog(
                            "SessionRepository: proactiveRefresh network error " +
                                "(attempt ${attempt + 1}/$REFRESH_MAX_ATTEMPTS)",
                        )
                        if (attempt >= REFRESH_MAX_ATTEMPTS - 1) {
                            return@runSerializedRefresh AuthRefreshCoordinator.SerializedRefreshResult.Failure(
                                unrecoverable = false,
                            )
                        }
                        attempt++
                        Thread.sleep(REFRESH_RETRY_BASE_MS * attempt)
                        continue
                    }

                    if (!result.isSuccessful || result.body() == null) {
                        val code = result.code()
                        result.errorBody()?.close()
                        if (code == 401 || code == 403) {
                            writeLog("SessionRepository: proactiveRefresh rejected ($code); clearing auth")
                            return@runSerializedRefresh AuthRefreshCoordinator.SerializedRefreshResult.Failure(
                                unrecoverable = true,
                            )
                        }
                        writeLog(
                            "SessionRepository: proactiveRefresh transient http=$code " +
                                "(attempt ${attempt + 1}/$REFRESH_MAX_ATTEMPTS)",
                        )
                        if (attempt >= REFRESH_MAX_ATTEMPTS - 1) {
                            return@runSerializedRefresh AuthRefreshCoordinator.SerializedRefreshResult.Failure(
                                unrecoverable = false,
                            )
                        }
                        attempt++
                        Thread.sleep(REFRESH_RETRY_BASE_MS * attempt)
                        continue
                    }

                    val body = result.body()!!
                    val newAccess = body.accessToken?.trim().orEmpty()
                    val newRefresh = body.refreshToken?.trim().orEmpty()

                    if (newAccess.isBlank()) {
                        writeLog("SessionRepository: proactiveRefresh invalid body (blank access); clearing auth")
                        return@runSerializedRefresh AuthRefreshCoordinator.SerializedRefreshResult.Failure(
                            unrecoverable = true,
                        )
                    }

                    val resolvedRefresh = newRefresh.ifBlank { storedRefresh }
                    runBlocking(Dispatchers.IO) {
                        applyRefreshedTokens(
                            accessToken = newAccess,
                            refreshToken = resolvedRefresh,
                            expiresInSeconds = body.expiresIn?.toLong(),
                        )
                    }
                    authTokenStore.setSession(newAccess, resolvedRefresh)
                    writeLog("SessionRepository: proactiveRefresh succeeded")
                    return@runSerializedRefresh AuthRefreshCoordinator.SerializedRefreshResult.Success(Unit)
                }
                error("SessionRepository: proactiveRefresh exhausted retries without return")
            }
            when (slot) {
                is AuthRefreshCoordinator.RefreshSlot.Follower -> {
                    val ok = slot.peerSucceeded && authTokenStore.peekToken().orEmpty().isNotBlank()
                    if (ok) writeLog("SessionRepository: proactiveRefresh joined peer success")
                    ok
                }
                is AuthRefreshCoordinator.RefreshSlot.Leader -> when (val r = slot.result) {
                    is AuthRefreshCoordinator.SerializedRefreshResult.Success -> true
                    is AuthRefreshCoordinator.SerializedRefreshResult.Failure -> {
                        if (r.unrecoverable) clearAuthAfterRefreshFailure()
                        false
                    }
                }
            }
        }
    }

    override suspend fun resolveStartDestination(): AppStartDestination {
        val prefs = dataStore.data.first()
        val hasAccess = !prefs[KEY_ACCESS].isNullOrEmpty()
        val hasRefresh = !prefs[KEY_REFRESH].isNullOrEmpty()
        if (!hasAccess && !hasRefresh) {
            val seenOnboarding = prefs[KEY_ONBOARDING_SEEN] == true
            return if (seenOnboarding) {
                writeLog("SessionRepository: resolveStartDestination -> SignIn (no session, onboarding already seen)")
                AppStartDestination.SignIn
            } else {
                dataStore.edit { it[KEY_ONBOARDING_SEEN] = true }
                writeLog("SessionRepository: resolveStartDestination -> Onboarding (first app launch)")
                AppStartDestination.Onboarding
            }
        }

        // Legacy single-device flag → per-account set in offline identity (survives logout).
        if (prefs[KEY_INTERESTS_COMPLETED] == true) {
            offlineDownloadOwnerResolver.markInterestsSelectionDone()
            dataStore.edit { it.remove(KEY_INTERESTS_COMPLETED) }
        }

        val isGuest = prefs[KEY_GUEST] == true
        if (isGuest) {
            writeLog("SessionRepository: resolveStartDestination -> Main (guest)")
            return AppStartDestination.Main
        }
        if (offlineDownloadOwnerResolver.isInterestsSelectionDone()) {
            writeLog("SessionRepository: resolveStartDestination -> Main (interests already completed for this account)")
            return AppStartDestination.Main
        }

        val slugResult = fetchMyInterestSlugsWithRetry()
        if (slugResult.isSuccess) {
            val slugs = slugResult.getOrThrow()
            if (slugs.size >= 2) {
                offlineDownloadOwnerResolver.markInterestsSelectionDone()
                writeLog(
                    "SessionRepository: resolveStartDestination -> Main (account already has ${slugs.size} interests on server)",
                )
                return AppStartDestination.Main
            }
        } else {
            writeLog(
                "SessionRepository: resolveStartDestination: could not reach interests API after retries; " +
                    "defaulting to Main to avoid wrongly re-showing Select Interests",
            )
            return AppStartDestination.Main
        }

        writeLog("SessionRepository: resolveStartDestination -> SelectInterests (first-time user, pick 2–4 topics)")
        return AppStartDestination.SelectInterests
    }

    /** Reduces cold-start / sign-in races where a single transient failure sent users to Select Interests. */
    private suspend fun fetchMyInterestSlugsWithRetry(): Result<Set<String>> {
        var last: Result<Set<String>> = Result.failure(IllegalStateException("no attempt"))
        repeat(3) { attempt ->
            last = interestsRepository.getMyInterestSlugs()
            if (last.isSuccess) return last
            if (attempt < 2) {
                val waitMs = 200L * (attempt + 1)
                writeLog(
                    "SessionRepository: getMyInterestSlugs failed (attempt ${attempt + 1}/3), retrying in ${waitMs}ms",
                )
                delay(waitMs)
            }
        }
        return last
    }

    override suspend fun persistOAuthSession(
        accessToken: String,
        refreshToken: String,
        @Suppress("UNUSED_PARAMETER") resetOnboardingProgress: Boolean,
    ) {
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
            p[KEY_REFRESH] = refreshToken
            p[KEY_GUEST] = false
            p.remove(KEY_GUEST_EXPIRES_AT)
        }
        authTokenStore.setSession(accessToken, refreshToken)
    }

    override suspend fun persistGuestSession(accessToken: String, expiresInSeconds: Long) {
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
            p.remove(KEY_REFRESH)
            p[KEY_GUEST] = true
            p[KEY_GUEST_EXPIRES_AT] = expiresInSeconds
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
        offlineDownloadOwnerResolver.markInterestsSelectionDone()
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
        val keepMarketingOnboardingDone = dataStore.data.first()[KEY_ONBOARDING_SEEN] == true
        dataStore.edit { prefs ->
            prefs.clear()
            if (keepMarketingOnboardingDone) {
                prefs[KEY_ONBOARDING_SEEN] = true
            }
        }
        authTokenStore.clearSession()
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
        private val KEY_ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")

        private val KEY_USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        private val KEY_USER_GIVEN_NAME = stringPreferencesKey("user_given_name")
        private val KEY_USER_FAMILY_NAME = stringPreferencesKey("user_family_name")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_USER_PHOTO_URL = stringPreferencesKey("user_photo_url")

        private const val REFRESH_MAX_ATTEMPTS = 3
        private const val REFRESH_RETRY_BASE_MS = 250L
    }
}
