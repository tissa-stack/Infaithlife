package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class EngagementShareRequestDto(
    @SerializedName("content_type") val contentType: String,
    @SerializedName("content_id") val contentId: String,
    val channel: String,
)
