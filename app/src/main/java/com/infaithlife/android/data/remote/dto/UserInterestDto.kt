package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserInterestDto(
    @SerializedName("interest_slug") val interestSlug: String,
    @SerializedName("created_at") val createdAt: String,
)
