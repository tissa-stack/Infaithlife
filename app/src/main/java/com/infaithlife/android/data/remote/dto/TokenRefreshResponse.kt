package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Matches token rotation response (new access + new refresh). Extra JSON keys are ignored by Gson.
 */
data class TokenRefreshResponse(
    @SerializedName("access_token") val accessToken: String?,
    @SerializedName("refresh_token") val refreshToken: String?,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
)
