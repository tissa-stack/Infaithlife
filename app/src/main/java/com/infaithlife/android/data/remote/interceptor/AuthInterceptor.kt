package com.infaithlife.android.data.remote.interceptor

import com.infaithlife.android.data.auth.AuthTokenStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

internal const val HEADER_INFAITH_ALREADY_REFRESHED = "X-Infaith-Already-Refreshed"

class AuthInterceptor @Inject constructor(
    private val authTokenStore: AuthTokenStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val incoming = chain.request()
        val cleaned = incoming.newBuilder()
            .removeHeader(HEADER_INFAITH_ALREADY_REFRESHED)
            .build()
        val token = authTokenStore.peekToken()
        val request = if (token.isNullOrBlank()) {
            cleaned
        } else {
            cleaned.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
