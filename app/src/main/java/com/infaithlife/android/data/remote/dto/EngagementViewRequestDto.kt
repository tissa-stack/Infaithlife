package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class EngagementViewRequestDto(
    @SerializedName("content_type") val contentType: String,
    @SerializedName("content_id") val contentId: String,
    @SerializedName("duration_sec") val durationSec: Long,
)
