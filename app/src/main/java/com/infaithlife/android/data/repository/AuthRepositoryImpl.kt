package com.infaithlife.android.data.repository

import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.local.db.InFaithDatabase
import com.infaithlife.android.data.payment.IAPManager
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.LogoutRequest
import com.infaithlife.android.data.remote.dto.OauthLoginRequest
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.model.OauthSession
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    private val authTokenStore: AuthTokenStore,
    private val sessionRepository: SessionRepository,
    private val database: InFaithDatabase,
    private val iapManager: IAPManager,
) : AuthRepository {
    private suspend fun clearLocalUserData() {
        authTokenStore.clearSession()
        sessionRepository.clearAll()
        // Wipe all Room-cached bible/calendar/daily-verse data so the next user
        // starts fresh and cannot see a previous user's cached content.
        // Session-scoped cache only. Offline Bible text uses a separate Room DB + identity
        // store (`infaith_offline_identity`) so downloads stay per-account and survive logout.
        runCatching { database.clearAllTables() }
        iapManager.resetForSignOut()
    }

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        upgradeFromGuest: Boolean,
        googleProfile: GoogleProfileSnapshot?,
    ): Result<OauthSession> = runCatching {
        val body = api.oauthLogin(
            OauthLoginRequest(
                provider = PROVIDER_GOOGLE,
                idToken = idToken,
            ),
        )
        sessionRepository.persistOAuthSession(
            accessToken = body.accessToken,
            refreshToken = body.refreshToken.orEmpty(),
            resetOnboardingProgress = !upgradeFromGuest,
        )
        googleProfile?.let { sessionRepository.persistGoogleProfile(it) }
        OauthSession(
            accessToken = body.accessToken,
            refreshToken = body.refreshToken.orEmpty(),
            tokenType = body.tokenType,
            isNewUser = body.isNewUser,
            expiresInSeconds = body.expiresIn.toLong(),
        )
    }

    override suspend fun signInAsGuest(): Result<Unit> = runCatching {
        val body = api.guestToken()
        sessionRepository.persistGuestSession(
            accessToken = body.accessToken,
            expiresInSeconds = body.expiresIn.toLong(),
        )
    }

    override suspend fun logout() {
        val refresh = authTokenStore.peekRefreshToken()
        runCatching {
            if (!refresh.isNullOrBlank()) {
                api.logout(LogoutRequest(refreshToken = refresh))
            }
        }
        clearLocalUserData()
    }

    override suspend fun deleteMyAccount() {
        api.deleteMyAccount()
        clearLocalUserData()
    }

    private companion object {
        const val PROVIDER_GOOGLE = "google"
    }
}
