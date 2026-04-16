package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.model.OauthSession

interface AuthRepository {

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        upgradeFromGuest: Boolean = false,
        googleProfile: GoogleProfileSnapshot? = null,
    ): Result<OauthSession>

    /** Obtains a guest access token from the API and persists it as a guest session. */
    suspend fun signInAsGuest(): Result<Unit>

    /** Calls logout API when a refresh token exists, then clears local session and DataStore. */
    suspend fun logout()

    /** Soft delete account on server, then clear all local user data. */
    suspend fun deleteMyAccount()
}
