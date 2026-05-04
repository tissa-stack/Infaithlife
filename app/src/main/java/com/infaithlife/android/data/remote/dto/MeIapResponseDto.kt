package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MeIapResponseDto(
    @SerializedName("is_premium") val isPremium: Boolean? = null,
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("expiration_date") val expirationDate: String? = null,
)
