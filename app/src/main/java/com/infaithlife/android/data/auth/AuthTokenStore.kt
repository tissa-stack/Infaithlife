package com.infaithlife.android.data.auth

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds access and refresh tokens after OAuth. [com.infaithlife.android.data.remote.interceptor.AuthInterceptor]
 * uses the access token. Persist with DataStore when you need sessions across restarts.
 */
@Singleton
class AuthTokenStore @Inject constructor() {

    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var refreshToken: String? = null

    fun setSession(accessToken: String?, refreshToken: String?) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
    }

    fun clearSession() {
        accessToken = null
        refreshToken = null
    }

    fun peekToken(): String? = accessToken

    fun peekRefreshToken(): String? = refreshToken
}
