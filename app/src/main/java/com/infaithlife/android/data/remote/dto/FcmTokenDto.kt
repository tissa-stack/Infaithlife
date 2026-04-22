package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RegisterDeviceRequest(
    @SerializedName("fcm_token") val fcmToken: String,
    @SerializedName("device_type") val deviceType: String = "android",
)

data class RegisterDeviceResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
)
