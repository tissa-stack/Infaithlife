package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LogoutResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
)
