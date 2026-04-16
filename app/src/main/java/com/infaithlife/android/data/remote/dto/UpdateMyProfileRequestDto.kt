package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UpdateMyProfileRequestDto(
    @SerializedName("full_name") val fullName: String,
    val email: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("age_group") val ageGroup: String,
    val country: String,
    val zipcode: String,
    @SerializedName("avatar_url") val avatarUrl: String?,
    @SerializedName("avatar_key") val avatarKey: String?,
)

