package io.github.tom3k5.headphonesshapepeq.billing

import android.app.Activity
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class BillingMessage {
    PURCHASED,
    PURCHASE_PENDING,
    RESTORED,
    NOTHING_TO_RESTORE,
    UNAVAILABLE,
    FAILED,
}

/**
 * Variant-isolated billing boundary:
 * - `release` / `beta`: [NoopBillingGateway] (`isBillingAvailable = false`, always [Entitlement.Pro])
 * - `play`: Google Play Billing Library 9 gateway
 * - `debug` / `perf`: switchable review gateway for testing Free and Pro states
 */
interface BillingGateway {
    val isBillingAvailable: Boolean
    val entitlement: StateFlow<Entitlement>
    val formattedPrice: StateFlow<String?>
    val purchasePending: StateFlow<Boolean>
    val busy: StateFlow<Boolean>
    val message: StateFlow<BillingMessage?>

    fun refresh()
    fun launchProPurchase(activity: Activity)
    fun restorePurchases()
    fun clearMessage()
    fun close() {}

    companion object {
        const val SKU_PRO_LIFETIME = "pro_lifetime"
        const val PURCHASE_OPTION_LIFETIME = "buy-lifetime"
    }
}

/**
 * Selects the best one-time purchase offer for [BillingGateway.PURCHASE_OPTION_LIFETIME].
 * When both a base option and a cheaper promotional offer (e.g. Early Supporter) exist under the
 * same purchase option ID, picks the lowest-priced offer with a valid offer token.
 */
internal fun <T> selectBestLifetimeOffer(
    offers: List<T>,
    purchaseOptionId: (T) -> String?,
    priceAmountMicros: (T) -> Long,
    offerToken: (T) -> String?,
): T? {
    if (offers.isEmpty()) return null
    val lifetime = offers.filter { purchaseOptionId(it) == BillingGateway.PURCHASE_OPTION_LIFETIME }
    val pool = lifetime.ifEmpty { offers }
    val withToken = pool.filter { !offerToken(it).isNullOrBlank() }
    val candidates = withToken.ifEmpty { pool }
    return candidates.minByOrNull { priceAmountMicros(it) }
}

/**
 * Awaits a single completion of an asynchronous billing setup handshake (e.g. [BillingClient.startConnection]).
 * Guards against duplicate callbacks (such as `onBillingServiceDisconnected` firing after setup already completed)
 * and synchronous exceptions from the underlying service binding.
 */
internal suspend fun awaitBillingSetup(
    start: (onResult: (Boolean) -> Unit) -> Unit,
): Boolean = suspendCancellableCoroutine { cont ->
    val completed = AtomicBoolean(false)
    fun finish(ok: Boolean) {
        if (completed.compareAndSet(false, true) && cont.isActive) {
            cont.resume(ok)
        }
    }
    try {
        start(::finish)
    } catch (_: Throwable) {
        finish(false)
    }
}
