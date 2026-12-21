package io.github.tom3k5.headphonesshapepeq.billing

import android.app.Activity
import android.content.Context
import androidx.core.content.edit
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Google Play Billing Library 9 implementation confined to the `play` build type.
 * Verifies ownership offline-first against the Play Store local cache, acknowledges purchases
 * promptly, handles pending transactions explicitly, and revokes entitlement only on an
 * authoritative OK query response without the SKU (refund or cancellation).
 */
private class PlayBillingGateway(context: Context) : BillingGateway {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()

    override val isBillingAvailable: Boolean = true

    private val _entitlement = MutableStateFlow<Entitlement>(
        if (prefs.getBoolean(KEY_CACHED_PRO, false)) Entitlement.Pro else Entitlement.Free,
    )
    override val entitlement: StateFlow<Entitlement> = _entitlement.asStateFlow()

    private val _formattedPrice = MutableStateFlow<String?>(null)
    override val formattedPrice: StateFlow<String?> = _formattedPrice.asStateFlow()

    private val _purchasePending = MutableStateFlow(false)
    override val purchasePending: StateFlow<Boolean> = _purchasePending.asStateFlow()

    private val _busy = MutableStateFlow(false)
    override val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<BillingMessage?>(null)
    override val message: StateFlow<BillingMessage?> = _message.asStateFlow()

    @Volatile
    private var cachedProductDetails: ProductDetails? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch { processUpdatedPurchases(purchases) }
                } else {
                    refresh()
                }
            }
            BillingResponseCode.USER_CANCELED -> {
                _busy.value = false
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch { queryExistingPurchases(announceRestore = false) }
            }
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.NETWORK_ERROR,
            -> {
                _busy.value = false
                _message.value = BillingMessage.UNAVAILABLE
            }
            else -> {
                _busy.value = false
                _message.value = BillingMessage.FAILED
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        refresh()
    }

    override fun refresh() {
        scope.launch {
            if (!ensureConnected()) return@launch
            queryProductDetailsInternal()
            queryExistingPurchases(announceRestore = false)
        }
    }

    override fun launchProPurchase(activity: Activity) {
        if (_entitlement.value == Entitlement.Pro) return
        scope.launch {
            _busy.value = true
            if (!ensureConnected()) {
                _busy.value = false
                _message.value = BillingMessage.UNAVAILABLE
                return@launch
            }
            val details = cachedProductDetails ?: queryProductDetailsInternal()
            if (details == null) {
                _busy.value = false
                _message.value = BillingMessage.UNAVAILABLE
                return@launch
            }
            val offer = selectOffer(details)
            val paramsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
            offer?.offerToken?.takeIf { it.isNotEmpty() }?.let { paramsBuilder.setOfferToken(it) }
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(paramsBuilder.build()))
                .build()
            val result: BillingResult = withContext(Dispatchers.Main) {
                billingClient.launchBillingFlow(activity, flowParams)
            }
            if (result.responseCode != BillingResponseCode.OK) {
                _busy.value = false
                _message.value = when (result.responseCode) {
                    BillingResponseCode.USER_CANCELED -> null
                    BillingResponseCode.ITEM_ALREADY_OWNED -> {
                        scope.launch { queryExistingPurchases(announceRestore = false) }
                        null
                    }
                    BillingResponseCode.BILLING_UNAVAILABLE,
                    BillingResponseCode.SERVICE_UNAVAILABLE,
                    BillingResponseCode.NETWORK_ERROR,
                    -> BillingMessage.UNAVAILABLE
                    else -> BillingMessage.FAILED
                }
            }
        }
    }

    override fun restorePurchases() {
        scope.launch {
            _busy.value = true
            if (!ensureConnected()) {
                _message.value = BillingMessage.UNAVAILABLE
                _busy.value = false
                return@launch
            }
            queryProductDetailsInternal()
            queryExistingPurchases(announceRestore = true)
            _busy.value = false
        }
    }

    override fun clearMessage() {
        _message.value = null
    }

    override fun close() {
        scope.cancel()
        billingClient.endConnection()
    }

    /**
     * Establishes the initial Google Play Billing service connection via [BillingClient.startConnection]
     * as documented for Billing Library 9, serializing concurrent callers so startup/onResume/tap flows
     * share one setup handshake. Subsequent mid-session disconnects are handled by
     * [BillingClient.Builder.enableAutoServiceReconnection], and any future call made while disconnected
     * re-enters [BillingClient.startConnection] cleanly.
     */
    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        return connectMutex.withLock {
            if (billingClient.isReady) return@withLock true
            if (billingClient.connectionState == BillingClient.ConnectionState.CLOSED) return@withLock false
            awaitBillingSetup { onResult ->
                billingClient.startConnection(
                    object : BillingClientStateListener {
                        override fun onBillingSetupFinished(billingResult: BillingResult) {
                            onResult(billingResult.responseCode == BillingResponseCode.OK)
                        }

                        override fun onBillingServiceDisconnected() {
                            onResult(false)
                        }
                    },
                )
            }
        }
    }

    private fun selectOffer(details: ProductDetails): ProductDetails.OneTimePurchaseOfferDetails? =
        selectBestLifetimeOffer(
            offers = details.oneTimePurchaseOfferDetailsList.orEmpty(),
            purchaseOptionId = { it.purchaseOptionId },
            priceAmountMicros = { it.priceAmountMicros },
            offerToken = { it.offerToken },
        )

    private fun Purchase.containsProduct(productId: String): Boolean =
        productsList.any { it.productId == productId }

    private suspend fun queryProductDetailsInternal(): ProductDetails? {
        if (!ensureConnected()) return cachedProductDetails
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BillingGateway.SKU_PRO_LIFETIME)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        val result = billingClient.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingResponseCode.OK) return cachedProductDetails
        val details = result.productDetailsList
            ?.firstOrNull { it.productId == BillingGateway.SKU_PRO_LIFETIME }
            ?: return cachedProductDetails
        cachedProductDetails = details
        _formattedPrice.value = selectOffer(details)?.formattedPrice
        return details
    }

    private suspend fun queryExistingPurchases(announceRestore: Boolean) {
        if (!ensureConnected()) {
            if (announceRestore) _message.value = BillingMessage.UNAVAILABLE
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val result = billingClient.queryPurchasesAsync(params)
        if (result.billingResult.responseCode != BillingResponseCode.OK) {
            if (announceRestore) _message.value = BillingMessage.UNAVAILABLE
            return
        }
        val matching = result.purchasesList.filter { it.containsProduct(BillingGateway.SKU_PRO_LIFETIME) }
        val purchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (purchased != null) {
            val granted = ensureAcknowledged(purchased)
            if (granted) {
                setPro(true)
                _purchasePending.value = false
                if (announceRestore) _message.value = BillingMessage.RESTORED
            } else if (announceRestore) {
                _message.value = BillingMessage.FAILED
            }
            return
        }
        val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        _purchasePending.value = pending
        // Authoritative OK response with no PURCHASED item: revoke cached Pro (refund / cancellation).
        setPro(false)
        if (announceRestore) {
            _message.value = if (pending) BillingMessage.PURCHASE_PENDING else BillingMessage.NOTHING_TO_RESTORE
        }
    }

    private suspend fun processUpdatedPurchases(purchases: List<Purchase>) {
        val matching = purchases.filter { it.containsProduct(BillingGateway.SKU_PRO_LIFETIME) }
        val purchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (purchased != null) {
            val granted = ensureAcknowledged(purchased)
            _busy.value = false
            if (granted) {
                setPro(true)
                _purchasePending.value = false
                _message.value = BillingMessage.PURCHASED
            } else {
                _message.value = BillingMessage.FAILED
            }
            return
        }
        if (matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }) {
            _busy.value = false
            _purchasePending.value = true
            _message.value = BillingMessage.PURCHASE_PENDING
            return
        }
        _busy.value = false
    }

    private suspend fun ensureAcknowledged(purchase: Purchase): Boolean {
        if (purchase.isAcknowledged) return true
        if (!ensureConnected()) return false
        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        val result = billingClient.acknowledgePurchase(ackParams)
        return result.responseCode == BillingResponseCode.OK
    }

    private fun setPro(pro: Boolean) {
        _entitlement.value = if (pro) Entitlement.Pro else Entitlement.Free
        prefs.edit { putBoolean(KEY_CACHED_PRO, pro) }
    }

    companion object {
        private const val PREFS_NAME = "play_billing_cache"
        private const val KEY_CACHED_PRO = "pro_lifetime_owned"
    }
}

object PlatformBillingGateway {
    const val isDebugSwitchable: Boolean = false

    fun create(context: Context): BillingGateway = PlayBillingGateway(context)

    fun setDebugTier(@Suppress("UNUSED_PARAMETER") entitlement: Entitlement) {}
}
