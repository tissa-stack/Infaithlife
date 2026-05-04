package com.infaithlife.android.data.payment

sealed class IAPError(message: String) : Exception(message) {
    object NothingToRestore : IAPError("No subscription found for this Google account.")
}
