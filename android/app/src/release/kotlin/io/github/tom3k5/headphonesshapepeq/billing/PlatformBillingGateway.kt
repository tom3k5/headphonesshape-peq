package io.github.tom3k5.headphonesshapepeq.billing

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * FOSS builds (`release` and `beta`) ship zero Google Play dependencies and unlock all features unconditionally.
 */
private class NoopBillingGateway : BillingGateway {
    override val isBillingAvailable: Boolean = false
    override val entitlement: StateFlow<Entitlement> = MutableStateFlow(Entitlement.Pro)
    override val formattedPrice: StateFlow<String?> = MutableStateFlow(null)
    override val purchasePending: StateFlow<Boolean> = MutableStateFlow(false)
    override val busy: StateFlow<Boolean> = MutableStateFlow(false)
    override val message: StateFlow<BillingMessage?> = MutableStateFlow(null)

    override fun refresh() {}
    override fun launchProPurchase(activity: Activity) {}
    override fun restorePurchases() {}
    override fun clearMessage() {}
}

object PlatformBillingGateway {
    const val isDebugSwitchable: Boolean = false

    fun create(@Suppress("UNUSED_PARAMETER") context: Context): BillingGateway = NoopBillingGateway()

    fun setDebugTier(@Suppress("UNUSED_PARAMETER") entitlement: Entitlement) {}
}
