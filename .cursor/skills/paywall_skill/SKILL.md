# Paywall + IAP

Subscription paywall and Google Play Billing flow. Aim for the same emotional tone as iOS — large editorial headline, calm gradient backdrop, feature list grounded in reading life. NOT alert-toned.

## Checklist

- [ ] Paywall sheet (modal, full-screen, drag-down to dismiss is allowed)
- [ ] Two products: monthly + yearly (yearly default-selected, has free trial)
- [ ] Continue / Start free trial CTA — adapts to selected product's intro offer
- [ ] Restore purchases link
- [ ] Inline error banner for purchase failures
- [ ] Reactive dismiss on `iap.isPremium` flip from false → true
- [ ] Premium gating across the app (audio Bible, audio plan day, audio saved verse)
- [ ] Server mirror for cross-device entitlement (best-effort, doesn't block UI)
- [ ] Logout resets premium state from server-mirrored grants (Apple's local entitlement is the only post-logout source of truth)

---

## Products

Two auto-renewable subscriptions in Google Play Console:

| Product ID | Period | Notes |
|---|---|---|
| `com.infaithlife.audiobible.monthly.v2` | 1 month | Standard pricing; no intro offer |
| `com.infaithlife.audiobible.yearly` | 1 year | **1-week free trial** as intro offer |

Subscription group: a single group containing both, so users can switch between them via Play Store's "manage subscription" UI.

---

## Paywall sheet

Triggered by:
1. **Audio gate trip** — non-premium user reaches the preview cap (verse 1) → `audioService` posts `audioPreviewEnded` → root scaffold sets `showPaywall = true`
2. **"InFaith Premium" row in Profile** — when not premium
3. **Direct upgrade buttons in Subscription detail / context-specific upsells**

### Sheet presentation
- Full-screen modal (`presentationDetents([.large])` on iOS — match with `ModalBottomSheet(skipPartiallyExpanded = true)` or `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` on Android)
- No drag indicator (clean top edge)
- Drag-down to dismiss allowed — but the dismiss-on-purchase is reactive (see below), not action-based

### Layout (top → bottom)
- Backdrop: light = warm cream → rose gradient; dark = warm graphite. `IconFill.copy(alpha = 0.04f)` overlay tint.
- Grabber (8dp tall pill, 4dp top padding from safe area)
- Hero block:
  - Headline (Playfair Display Bold 32sp): "Unlock InFaith Premium" (or context override e.g. "Unlock the audio Bible")
  - Subtitle (Inter regular 15sp): "Listen to scripture anywhere. Voiced daily verse. Cross-device sync."
- Feature list (4-5 items with checkmark icons):
  - "Listen to every chapter, voiced"
  - "Voiced daily verse with one tap"
  - "Sync across all your devices"
  - "Save unlimited verses, organize into collections"
  - "Cancel anytime"
- Product list (two cards):
  - **Yearly card** (default-selected): 16dp corner, 2dp `IconFill` border (selected) / 1dp neutral (unselected). Plan name "Yearly", price (e.g. "$39.99/yr"), best-value badge, intro-offer pill ("1 week free, then $39.99/yr")
  - **Monthly card**: same layout, no badge, no intro-offer pill
- Error banner (if `bannerError != null`): `AlertDestructive.copy(alpha=0.12f)` background, error message in red
- Primary CTA button: 54dp tall, 16dp corner, `IconFill` background, white text. Label adapts:
  - Default: "Continue"
  - When yearly's free-trial offer is selected: "Start free trial"
  - During processing: spinner + "Working..."
- "Restore purchases" link below the CTA — small text button, `IconFill` color
- Legal row at bottom: "Subscriptions auto-renew. Cancel anytime from your subscription settings inside the app." + Terms / Privacy links (when URLs are configured)

---

## IAP manager (Play Billing v7 wrapper)

```kotlin
@Singleton
class IAPManager @Inject constructor(
    private val billingClient: BillingClient,
    private val authRepo: AuthRepository,
    private val api: APIClient,
) {
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing

    private val _products = MutableStateFlow<List<ProductDetails>>(emptyList())
    val products: StateFlow<List<ProductDetails>> = _products

    private val _currentSubscription = MutableStateFlow<ActiveSubscription?>(null)
    val currentSubscription: StateFlow<ActiveSubscription?> = _currentSubscription

    init {
        connectAndQueryProducts()
        listenForPurchaseUpdates()
    }
    ...
}
```

### Connect + load products
On init, `BillingClient.startConnection(...)`. On connected, query subscription products by SKU list.

### Purchase flow
```kotlin
suspend fun purchase(activity: Activity, productId: String) {
    _isProcessing.value = true
    try {
        val product = _products.value.firstOrNull { it.productId == productId } ?: return
        val offer = product.subscriptionOfferDetails?.firstOrNull()  // pick offer (free-trial-first if present)

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(product)
                    .setOfferToken(offer?.offerToken.orEmpty())
                    .build()
            ))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
        // PurchasesUpdatedListener will call onPurchasesUpdated(...) — handle there.
    } finally {
        _isProcessing.value = false
    }
}

private val purchaseListener = PurchasesUpdatedListener { result, purchases ->
    if (result.responseCode != BillingResponseCode.OK) return@PurchasesUpdatedListener
    purchases?.forEach { purchase ->
        scope.launch { processPurchase(purchase) }
    }
}

private suspend fun processPurchase(purchase: Purchase) {
    if (!purchase.isAcknowledged) {
        billingClient.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        )
    }

    // CRITICAL: flip isPremium IMMEDIATELY from the verified Purchase in hand,
    // not after the backend POST. The paywall observes isPremium and dismisses.
    if (purchase.products.any { it in knownProductIDs } && purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
        _isPremium.value = true
        _currentSubscription.value = ActiveSubscription(
            productID = purchase.products.first(),
            originalPurchaseDate = Instant.ofEpochMilli(purchase.purchaseTime),
            expirationDate = null   // Play Billing doesn't expose this on Purchase; backend will fill in
        )
    }

    // Best-effort backend mirror — does NOT block UI
    scope.launch { reportPurchaseToBackend(purchase) }
}
```

### Why "flip isPremium first"

iOS hit a regression where the paywall stalled because `refreshEntitlements()` was awaited *after* `reportTransactionToBackend()` — when the backend was slow / 404ing, the paywall sat for up to 60s waiting on a hung URLSession before `isPremium` flipped. **Fix: trust the local Purchase, flip the flag immediately, fire the network mirror as a separate detached coroutine.**

### Refresh entitlements

On app launch + foreground + post-purchase (as a sanity check):

```kotlin
suspend fun refreshEntitlements() {
    val purchases = billingClient.queryPurchasesAsync(
        QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build()
    ).purchasesList

    val active = purchases
        .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        .filter { it.products.any { p -> p in knownProductIDs } }
        .filter { !it.isAutoRenewing.not() || /* allow lapsed-but-still-in-grace */ true }

    _isPremium.value = active.isNotEmpty()
    _currentSubscription.value = active.firstOrNull()?.let { ActiveSubscription.from(it) }
}
```

### Restore

```kotlin
suspend fun restore() {
    _isProcessing.value = true
    try {
        refreshEntitlements()
        if (!_isPremium.value) throw IAPError.NothingToRestore
    } finally {
        _isProcessing.value = false
    }
}
```

Play Billing automatically restores active subscriptions on app install for the same Google account, so restore is mostly a manual fallback for the "I think I subscribed but the app says I haven't" case.

### Logout

iOS resets server-mirrored premium grants on logout (Apple's local entitlement is the only authoritative post-logout source). On Android, do the same:

```kotlin
fun resetForSignOut() {
    // Don't clear isPremium based on user identity — Google Play entitlements
    // are tied to the Google account, not our InFaith account. Two users
    // sharing a phone but switching InFaith accounts legitimately keep premium
    // because Play Billing recognizes them as the same Play account.
    // Just re-derive from queryPurchasesAsync — that's already account-correct.
    scope.launch { refreshEntitlements() }
}
```

---

## Paywall ViewModel

```kotlin
@HiltViewModel
class PaywallViewModel @Inject constructor(
    val iap: IAPManager,
    private val authRepo: AuthRepository,
) : ViewModel() {
    val products: StateFlow<List<ProductDetails>> = iap.products
    val isPremium = iap.isPremium
    val isProcessing = iap.isProcessing

    var selectedProductID: MutableStateFlow<String?> = MutableStateFlow(null)
    var bannerError: MutableStateFlow<String?> = MutableStateFlow(null)

    init {
        viewModelScope.launch {
            products.collect { list ->
                if (selectedProductID.value == null) {
                    selectedProductID.value = list.firstOrNull { it.productId.contains("yearly") }?.productId
                        ?: list.firstOrNull()?.productId
                }
            }
        }
    }

    fun subscribe(activity: Activity) {
        val pid = selectedProductID.value ?: return
        viewModelScope.launch {
            try {
                iap.purchase(activity, pid)
            } catch (e: Exception) {
                bannerError.value = e.message ?: "Couldn't start purchase. Try again."
            }
        }
    }

    fun restore() {
        viewModelScope.launch {
            try { iap.restore() } catch (e: Exception) { bannerError.value = e.message }
        }
    }
}
```

---

## Sheet behavior in the host

```kotlin
@Composable
fun MainScaffold(...) {
    val showPaywall by router.showPaywall.collectAsState()
    val isGuest by authRepo.isGuest.collectAsState()
    val isPremium by iap.isPremium.collectAsState()

    if (showPaywall && !isGuest) {
        ModalBottomSheet(
            onDismissRequest = { router.showPaywall.value = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.fillMaxSize(),
            properties = ModalBottomSheetProperties(securePolicy = ...)
        ) {
            PaywallScreen(
                onDismiss = { router.showPaywall.value = false }
            )
        }
    }

    // Reactive dismiss: when isPremium flips true while sheet is up, dismiss
    LaunchedEffect(isPremium) {
        if (isPremium && showPaywall) router.showPaywall.value = false
    }
}
```

Don't put the dismiss inside `PaywallScreen` itself via `LaunchedEffect(isPremium) { dismiss() }` — that couples the screen to the host's sheet state and is fragile across recompositions. Hoist the dismiss to the host.

---

## Audio preview gate

`AudioPlayerService` enforces a `previewEndSeconds` cap for non-premium users. Mid-playback, observes `iap.isPremium`. If false:
- Hard-stop playback at `previewEndSeconds`
- Post `audioPreviewEnded` event (use `SharedFlow<Unit>` from the service)
- Host scaffold sets `showPaywall = true`

```kotlin
class AudioPlayerService {
    private val _previewEnded = MutableSharedFlow<Unit>()
    val previewEnded: SharedFlow<Unit> = _previewEnded

    private fun observePlayheadForGate() {
        scope.launch {
            playheadFlow.collect { positionMs ->
                val cap = currentRules?.previewEndSeconds?.times(1000)?.toLong() ?: return@collect
                if (positionMs >= cap && !iap.isPremium.value) {
                    pause()
                    _previewEnded.tryEmit(Unit)
                }
            }
        }
    }
}
```

---

## API

| When | Endpoint | Notes |
|---|---|---|
| Post-purchase | `POST /api/v1/iap/transaction` | Best-effort, detached, doesn't block UI. Backend mirrors entitlement onto user record for cross-device. ⚠️ stage returns 404 — handle gracefully. |
| Foreground | `GET /api/v1/me/iap` | Pull server-mirrored entitlement (cross-device catchup). Currently returns 404 on stage. |

---

## Edge cases

- **User has subscription via different Google account**: queryPurchasesAsync returns nothing for the active account. Surface "No subscription found for this Google account" via the Restore error path.
- **User refunds**: `Transaction.updates` (Play Billing's `PurchasesUpdatedListener` for renewals/revokes) fires with `purchaseState == REFUNDED`. Set `_isPremium.value = false` on the next `refreshEntitlements()`.
- **Family sharing**: Play Billing supports family-shared subscriptions; treat them as active grants. No special UI.
- **App offline during purchase**: Play Billing handles offline gracefully; the purchase resolves when network returns. Listener fires later. Paywall stays mounted with "Working..." spinner; user can swipe to dismiss.
- **Pending purchases (Ask to Buy)**: `Purchase.PurchaseState.PENDING`. Don't flip isPremium. Show banner: "Purchase pending — we'll unlock automatically when approved." Listener fires when state changes.

---

## Screenshots needed

- `paywall-light.png`
- `paywall-dark.png`
- `paywall-yearly-selected.png`
- `paywall-monthly-selected.png`
- `paywall-processing.png` (CTA spinner state)
- `paywall-error-banner.png`
- `paywall-restore-success.png`
- `paywall-pending.png` (Ask-to-Buy state)
