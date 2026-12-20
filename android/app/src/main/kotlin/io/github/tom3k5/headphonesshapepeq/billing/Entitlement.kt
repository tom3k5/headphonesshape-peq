package io.github.tom3k5.headphonesshapepeq.billing

/**
 * Distribution-independent entitlement state.
 * FOSS builds (`release`, `beta`) always expose [Pro]; `play` starts in [Free] until Google Play confirms ownership.
 */
sealed interface Entitlement {
    data object Free : Entitlement
    data object Pro : Entitlement
}
