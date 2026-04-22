package com.infaithlife.android.domain.repository

interface FcmRepository {
    /** Upload [token] to the backend (no-op if the user is not authenticated). */
    suspend fun uploadToken(token: String)

    /** Fetch the current Firebase token and upload it (no-op if not authenticated). */
    suspend fun uploadCurrentToken()
}
