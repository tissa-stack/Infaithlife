package com.infaithlife.android.presentation.paywall

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.payment.IAPManager
import com.infaithlife.android.data.payment.InFaithProductIds
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaywallViewModel @Inject constructor(
    val iap: IAPManager,
) : ViewModel() {

    val products = iap.products
    val isProcessing = iap.isProcessing
    val pendingNotice = iap.pendingPurchaseNotice

    private val _selectedProductId = MutableStateFlow<String?>(null)
    val selectedProductId: StateFlow<String?> = _selectedProductId.asStateFlow()

    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    init {
        _selectedProductId.value = InFaithProductIds.YEARLY
        viewModelScope.launch {
            products.collect { list ->
                if (list.isEmpty()) return@collect
                val current = _selectedProductId.value
                val stillValid = current != null && list.any { it.productId == current }
                if (!stillValid) {
                    _selectedProductId.value = list.firstOrNull { it.productId.contains("yearly") }?.productId
                        ?: list.firstOrNull()?.productId
                }
            }
        }
    }

    fun selectProduct(productId: String) {
        _selectedProductId.value = productId
    }

    fun clearBanner() {
        _bannerError.value = null
    }

    fun clearPendingNotice() {
        iap.clearPendingNotice()
    }

    fun subscribe(activity: Activity) {
        val pid = _selectedProductId.value ?: InFaithProductIds.YEARLY
        viewModelScope.launch {
            try {
                _bannerError.value = null
                iap.clearPendingNotice()
                iap.purchaseWhenReady(activity, pid)
            } catch (e: Exception) {
                _bannerError.value = e.message ?: "Couldn't start purchase. Try again."
            }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            try {
                _bannerError.value = null
                iap.restore()
            } catch (e: Exception) {
                _bannerError.value = e.message
            }
        }
    }
}
