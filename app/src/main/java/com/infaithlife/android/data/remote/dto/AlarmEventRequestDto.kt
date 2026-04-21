package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AlarmEventRequestDto(
    @SerializedName("alarm_time") val alarmTime: String,
    @SerializedName("content_type") val contentType: String,
    @SerializedName("content_id") val contentId: String? = null,
    val country: String? = null,
    val region: String? = null,
)

data class AlarmEventResponseDto(
    val success: Boolean?,
    val message: String?,
)
