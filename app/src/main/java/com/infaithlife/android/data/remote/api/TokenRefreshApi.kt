package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.TokenRefreshRequest
import com.infaithlife.android.data.remote.dto.TokenRefreshResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Uses a dedicated Retrofit/OkHttp client **without** auth interceptors so refresh does not recurse.
 */
interface TokenRefreshApi {

    @POST("api/v1/auth/token/refresh")
    fun refreshToken(@Body body: TokenRefreshRequest): Call<TokenRefreshResponse>
}
