package io.github.tom3k5.headphonesshapepeq.billing

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Review and development builds (`debug`, `perf`) expose an in-memory Free/Pro toggle for UI reviews,
 * screenshots (`--es tier free|pro`), and DebugScreen testing without contacting Google Play.
 */
private class DebugBillingGateway(
    private val tierState: MutableStateFlow<Entitlement>,
) : BillingGateway {
    override val isBillingAvailable: Boolean = true
    override val entitlement: StateFlow<Entitlement> = tierState.asStateFlow()
    private val _formattedPrice = MutableStateFlow<String?>("$4.99")
    override val formattedPrice: StateFlow<String?> = _formattedPrice.asStateFlow()
    private val _purchasePending = MutableStateFlow(false)
    override val purchasePending: StateFlow<Boolean> = _purchasePending.asStateFlow()
    private val _busy = MutableStateFlow(false)
    override val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _message = MutableStateFlow<BillingMessage?>(null)
    override val message: StateFlow<BillingMessage?> = _message.asStateFlow()

    override fun refresh() {}

    override fun launchProPurchase(activity: Activity) {
        tierState.value = Entitlement.Pro
        _purchasePending.value = false
        _message.value = BillingMessage.PURCHASED
    }

    override fun restorePurchases() {
        _message.value = if (tierState.value == Entitlement.Pro) {
            BillingMessage.RESTORED
        } else {
            BillingMessage.NOTHING_TO_RESTORE
        }
    }

    override fun clearMessage() {
        _message.value = null
    }
}

object PlatformBillingGateway {
    const val isDebugSwitchable: Boolean = true

    private val sharedTier = MutableStateFlow<Entitlement>(Entitlement.Pro)

    fun create(@Suppress("UNUSED_PARAMETER") context: Context): BillingGateway = DebugBillingGateway(sharedTier)

    fun setDebugTier(entitlement: Entitlement) {
        sharedTier.value = entitlement
    }
}
