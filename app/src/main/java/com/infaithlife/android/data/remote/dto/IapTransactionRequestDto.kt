package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Mirrors POST /api/v1/iap/transaction — Android sends Play purchase payload in [jws]. */
data class IapTransactionRequestDto(
    val platform: String = "android",
    /** Play Billing [com.android.billingclient.api.Purchase.originalJson]. */
    val jws: String,
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("purchase_token") val purchaseToken: String? = null,
)
