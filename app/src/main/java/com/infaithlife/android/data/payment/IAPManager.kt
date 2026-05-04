package com.infaithlife.android.data.payment

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.ProductDetails.SubscriptionOfferDetails
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.IapTransactionRequestDto
import com.infaithlife.android.util.writeLog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class IAPManager @Inject constructor(
    @ApplicationContext context: Context,
    private val api: InFaithApiService,
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases()
        .build()

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _products = MutableStateFlow<List<ProductDetails>>(emptyList())
    val products: StateFlow<List<ProductDetails>> = _products.asStateFlow()

    private val _currentSubscription = MutableStateFlow<ActiveSubscription?>(null)
    val currentSubscription: StateFlow<ActiveSubscription?> = _currentSubscription.asStateFlow()

    private val _pendingPurchaseNotice = MutableStateFlow<String?>(null)
    val pendingPurchaseNotice: StateFlow<String?> = _pendingPurchaseNotice.asStateFlow()

    private var billingConnected = false

    init {
        startBillingConnection()
    }

    private fun startBillingConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    billingConnected = true
                    scope.launch {
                        loadProducts()
                        refreshEntitlements()
                    }
                } else {
                    writeLog("IAPManager: billing setup failed ${result.responseCode} ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                billingConnected = false
            }
        })
    }

    private suspend fun loadProducts() {
        if (!billingClient.isReady) return
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                InFaithProductIds.ALL.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                },
            )
            .build()
        val details = queryProductDetails(params)
        _products.value = details
        writeLog("IAPManager: loaded ${details.size} products")
    }

    private suspend fun queryProductDetails(
        params: QueryProductDetailsParams,
    ): List<ProductDetails> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            billingClient.queryProductDetailsAsync(params) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(list ?: emptyList())
                } else {
                    writeLog("IAPManager: queryProductDetails ${result.responseCode}")
                    cont.resume(emptyList())
                }
            }
        }
    }

    suspend fun refreshEntitlements() {
        if (!billingClient.isReady) return
        val purchases = queryPurchasesSubs()
        val active = purchases.filter { purchase ->
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                purchase.products.any { it in InFaithProductIds.ALL }
        }
        _isPremium.value = active.isNotEmpty()
        _currentSubscription.value = active.firstOrNull()?.let { ActiveSubscription.fromPurchase(it) }
        if (active.isEmpty()) {
            _pendingPurchaseNotice.value = null
        }
    }

    private suspend fun queryPurchasesSubs(): List<Purchase> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build(),
            ) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(purchases ?: emptyList())
                } else {
                    cont.resume(emptyList())
                }
            }
        }
    }

    suspend fun refreshServerMirrorBestEffort() {
        runCatching {
            val me = api.getMeIap()
            if (me.isPremium == true) {
                // Server cross-device hint — does not revoke Play-derived premium if false.
                _isPremium.value = true
            }
        }
    }

    fun resetForSignOut() {
        scope.launch { refreshEntitlements() }
    }

    /**
     * Retries product query until [productId] is available or [maxWaitMs] elapses, then launches billing.
     * Used so the paywall CTA can work while Play Billing is still connecting.
     */
    suspend fun purchaseWhenReady(activity: Activity, productId: String, maxWaitMs: Long = 15_000L) {
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            if (!billingClient.isReady) {
                delay(200L)
                continue
            }
            if (_products.value.none { it.productId == productId }) {
                loadProducts()
                delay(280L)
                continue
            }
            purchase(activity, productId)
            return
        }
        writeLog("IAPManager: purchaseWhenReady timed out for $productId")
    }

    /**
     * Starts [purchaseWhenReady] on the manager scope so billing can continue after a UI
     * (e.g. paywall sheet) that owns a short-lived ViewModel is torn down.
     */
    fun enqueuePurchaseWhenReady(activity: Activity, productId: String, maxWaitMs: Long = 15_000L) {
        scope.launch {
            try {
                purchaseWhenReady(activity, productId, maxWaitMs)
            } catch (e: Exception) {
                writeLog("IAPManager: enqueuePurchaseWhenReady failed ${e.message}")
            }
        }
    }

    suspend fun purchase(activity: Activity, productId: String) {
        if (!billingClient.isReady) return
        val product = _products.value.firstOrNull { it.productId == productId } ?: return
        val offer = pickOffer(product, productId)
        val offerToken = offer?.offerToken.orEmpty()
        if (offerToken.isEmpty()) {
            writeLog("IAPManager: missing offer token for $productId")
            return
        }
        _isProcessing.value = true
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _isProcessing.value = false
        }
        // Terminal clearing happens in onPurchasesUpdated or further billing callbacks.
    }

    suspend fun restore() {
        _isProcessing.value = true
        try {
            refreshEntitlements()
            if (!_isPremium.value) throw IAPError.NothingToRestore
        } finally {
            _isProcessing.value = false
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    purchases?.forEach { processPurchase(it) }
                    refreshEntitlements()
                    _isProcessing.value = false
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> {
                    _isProcessing.value = false
                }
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                    refreshEntitlements()
                    _isProcessing.value = false
                }
                else -> {
                    writeLog("IAPManager: onPurchasesUpdated ${result.responseCode} ${result.debugMessage}")
                    _isProcessing.value = false
                }
            }
        }
    }

    private suspend fun processPurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _pendingPurchaseNotice.value =
                    "Purchase pending — we'll unlock automatically when approved."
                return
            }
            Purchase.PurchaseState.PURCHASED -> {
                _pendingPurchaseNotice.value = null
                acknowledgeIfNeeded(purchase)
                if (purchase.products.any { it in InFaithProductIds.ALL }) {
                    _isPremium.value = true
                    _currentSubscription.value = ActiveSubscription.fromPurchase(purchase)
                }
                scope.launch(Dispatchers.IO) {
                    reportPurchaseToBackend(purchase)
                }
            }
            else -> Unit
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                billingClient.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build(),
                ) { result ->
                    if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                        writeLog("IAPManager: acknowledge ${result.responseCode}")
                    }
                    cont.resume(Unit)
                }
            }
        }
    }

    private suspend fun reportPurchaseToBackend(purchase: Purchase) {
        runCatching {
            api.postIapTransaction(
                IapTransactionRequestDto(
                    jws = purchase.originalJson,
                    productId = purchase.products.firstOrNull(),
                    purchaseToken = purchase.purchaseToken,
                ),
            ).close()
        }.onFailure {
            // Stage often returns 404 — ignore per paywall skill.
        }
    }

    fun clearPendingNotice() {
        _pendingPurchaseNotice.value = null
    }

    companion object {
        internal fun pickOffer(product: ProductDetails, productId: String): SubscriptionOfferDetails? {
            val offers = product.subscriptionOfferDetails ?: return null
            val yearly = productId.contains("yearly", ignoreCase = true)
            return if (yearly) {
                offers.firstOrNull { o ->
                    o.offerTags.any { it.contains("trial", ignoreCase = true) }
                } ?: offers.firstOrNull { o ->
                    o.pricingPhases.pricingPhaseList.size > 1
                } ?: offers.firstOrNull()
            } else {
                offers.minByOrNull { it.pricingPhases.pricingPhaseList.size }
                    ?: offers.firstOrNull()
            }
        }
    }
}
