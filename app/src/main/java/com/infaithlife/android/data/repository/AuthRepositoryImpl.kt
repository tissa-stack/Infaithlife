package com.infaithlife.android.data.repository

import com.infaithlife.android.data.auth.AuthTokenStore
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
) : AuthRepository {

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
        authTokenStore.clearSession()
        sessionRepository.clearAll()
    }

    private companion object {
        const val PROVIDER_GOOGLE = "google"
    }
}
