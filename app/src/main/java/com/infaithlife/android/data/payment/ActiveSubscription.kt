package com.infaithlife.android.data.payment

import com.android.billingclient.api.Purchase
import java.time.Instant

data class ActiveSubscription(
    val productId: String,
    val originalPurchaseDate: Instant,
) {
    companion object {
        fun fromPurchase(purchase: Purchase): ActiveSubscription =
            ActiveSubscription(
                productId = purchase.products.firstOrNull().orEmpty(),
                originalPurchaseDate = Instant.ofEpochMilli(purchase.purchaseTime),
            )
    }
}
