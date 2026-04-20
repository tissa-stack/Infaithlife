package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Matches both refresh response shapes:
 * 1) Flat:   { "access_token": "...", "refresh_token": "...", ... }
 * 2) Wrapped:{ "success": true, "data": { "access_token": "...", ... } }
 */
data class TokenRefreshResponse(
    @SerializedName("access_token") private val directAccessToken: String? = null,
    @SerializedName("refresh_token") private val directRefreshToken: String? = null,
    @SerializedName("token_type") private val directTokenType: String? = null,
    @SerializedName("expires_in") private val directExpiresIn: Int? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("data") private val data: TokenRefreshPayload? = null,
) {
    val accessToken: String?
        get() = directAccessToken ?: data?.accessToken

    val refreshToken: String?
        get() = directRefreshToken ?: data?.refreshToken

    val tokenType: String?
        get() = directTokenType ?: data?.tokenType

    val expiresIn: Int?
        get() = directExpiresIn ?: data?.expiresIn
}

data class TokenRefreshPayload(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
)
