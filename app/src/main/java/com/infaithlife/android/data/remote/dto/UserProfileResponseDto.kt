package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserProfileResponseDto(
    val id: String,
    val phone: String? = null,
    @SerializedName("country_code") val countryCode: String? = null,
    @SerializedName("full_name") val fullName: String,
    val email: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("age_group") val ageGroup: String,
    val country: String,
    val zipcode: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val role: String? = null,
    @SerializedName("is_verified") val isVerified: Boolean,
    @SerializedName("last_login_at") val lastLoginAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)

