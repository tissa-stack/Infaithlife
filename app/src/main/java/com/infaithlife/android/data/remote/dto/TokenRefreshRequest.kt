package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TokenRefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String,
)
