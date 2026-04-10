package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class OauthLoginResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String?,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("is_new_user") val isNewUser: Boolean,
    @SerializedName("expires_in") val expiresIn: Int,
)
