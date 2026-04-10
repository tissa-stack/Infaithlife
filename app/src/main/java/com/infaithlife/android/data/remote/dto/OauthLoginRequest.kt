package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class OauthLoginRequest(
    @SerializedName("provider") val provider: String,
    @SerializedName("id_token") val idToken: String,
)
