package io.github.tom3k5.headphonesshapepeq.billing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SheetFrame
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SheetTitle

/**
 * Transparent one-time upgrade paywall for the Google Play `Pro Lifetime` unlock.
 * Displays the dynamic price returned by Play Billing, explains the one-time purchase clearly,
 * handles pending purchase states, and provides a one-tap Restore Purchases action.
 */
@Composable
fun ProUpgradeSheet(
    billing: BillingGateway,
    onDone: () -> Unit,
) {
    val c = pal
    val context = LocalContext.current
    val entitlement by billing.entitlement.collectAsState()
    val price by billing.formattedPrice.collectAsState()
    val pending by billing.purchasePending.collectAsState()
    val busy by billing.busy.collectAsState()
    val isPro = entitlement == Entitlement.Pro

    SheetFrame(onDone, doneHandle = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_upgrade_sheet"),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val badgeTint = if (isPro) c.ok else c.accent
                val badgeShape = RoundedCornerShape(Radii.M)
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(badgeShape)
                        .background(badgeTint.copy(alpha = 0.14f))
                        .border(1.dp, badgeTint.copy(alpha = 0.42f), badgeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MaterialIcons.Outlined.GraphicEq, contentDescription = null, tint = badgeTint, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SheetTitle(
                        stringResource(
                            if (isPro) R.string.pro_sheet_owned_title else R.string.pro_sheet_title,
                        ),
                    )
                    Text(
                        text = stringResource(
                            if (isPro) R.string.pro_sheet_owned_body else R.string.pro_sheet_subtitle,
                        ),
                        style = Type.small,
                        color = c.textDim,
                    )
                }
            }

            ProtoCard(spacing = 8.dp) {
                BenefitLine(stringResource(R.string.pro_benefit_profiles))
                BenefitLine(stringResource(R.string.pro_benefit_headphones))
                BenefitLine(stringResource(R.string.pro_benefit_export))
                BenefitLine(stringResource(R.string.pro_benefit_backup))
            }

            if (pending && !isPro) {
                val bannerShape = RoundedCornerShape(Radii.M)
                Text(
                    text = stringResource(R.string.pro_purchase_pending_banner),
                    style = Type.small,
                    color = c.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bannerShape)
                        .background(c.surface2)
                        .border(1.dp, c.accent.copy(alpha = 0.45f), bannerShape)
                        .padding(12.dp)
                        .testTag("pro_pending_banner"),
                )
            }

            if (!isPro) {
                Text(
                    text = stringResource(R.string.pro_one_time_note),
                    style = Type.small,
                    color = c.textMute,
                )

                val buyLabel = when {
                    pending -> stringResource(R.string.pro_buy_pending)
                    price != null -> stringResource(R.string.pro_buy_with_price, price!!)
                    else -> stringResource(R.string.pro_buy_loading)
                }
                AppButton(
                    text = buyLabel,
                    onClick = {
                        context.findActivity()?.let { billing.launchProPurchase(it) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pro_buy_button"),
                    enabled = !busy && !pending && billing.isBillingAvailable,
                    primary = true,
                )
            }

            AppButton(
                text = stringResource(R.string.pro_restore_button),
                onClick = { billing.restorePurchases() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_restore_button"),
                enabled = !busy && billing.isBillingAvailable,
            )
        }
    }
}

@Composable
private fun BenefitLine(text: String) {
    val c = pal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("•", style = Type.small, color = c.accent)
        Text(text, style = Type.small, color = c.text, modifier = Modifier.weight(1f))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
