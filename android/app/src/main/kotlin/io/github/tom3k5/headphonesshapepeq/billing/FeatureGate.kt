package io.github.tom3k5.headphonesshapepeq.billing

/**
 * Single source of truth for Free vs Pro Lifetime feature rules.
 * UI screens and models query [FeatureGate] instead of branching on BuildConfig.BUILD_TYPE.
 */
class FeatureGate(val entitlement: Entitlement) {
    val isPro: Boolean get() = entitlement == Entitlement.Pro
    val maxCustomProfiles: Int? get() = if (isPro) null else FREE_MAX_CUSTOM_PROFILES
    val maxMyHeadphones: Int? get() = if (isPro) null else FREE_MAX_MY_HEADPHONES
    val canExportFiles: Boolean get() = isPro
    val canImportMultiProfileBackup: Boolean get() = isPro

    fun canSaveNewCustomProfile(existingCustomCount: Int): Boolean {
        val limit = maxCustomProfiles ?: return true
        return existingCustomCount < limit
    }

    companion object {
        const val FREE_MAX_CUSTOM_PROFILES = 1
        const val FREE_MAX_MY_HEADPHONES = 1
    }
}
