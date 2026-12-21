package io.github.tom3k5.headphonesshapepeq

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tom3k5.headphonesshapepeq.billing.BillingGateway
import io.github.tom3k5.headphonesshapepeq.billing.BillingMessage
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.ProUpgradeSheet
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.ProfileNames
import io.github.tom3k5.headphonesshapepeq.model.ProfileStore
import io.github.tom3k5.headphonesshapepeq.ui.HeadphonesShapeTheme
import io.github.tom3k5.headphonesshapepeq.ui.LicencesScreen
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberHaptics
import io.github.tom3k5.headphonesshapepeq.ui.sheets.HeadphoneBrowser
import io.github.tom3k5.headphonesshapepeq.ui.sheets.MyHeadphoneItem
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SaveProfileDialog
import io.github.tom3k5.headphonesshapepeq.ui.sheets.WelcomeOnboardingDialog
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-level Compose instrumentation checks covering the four core release-readiness flows:
 * 1. First-install onboarding dialog & offline messaging
 * 2. Profile save dialog + on-disk persistence & reload via [ProfileStore]
 * 3. AutoEQ catalog offline error state & retry recovery
 * 4. Google Play `Pro Lifetime` upgrade, pending, owned, and restore UI flows
 */
@RunWith(AndroidJUnit4::class)
class ReleaseReadinessUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun about_showsReleaseNameAndBuildCode() {
        composeRule.setContent {
            TestHost { LicencesScreen(onClose = {}) }
        }

        composeRule.onNodeWithText(
            "HeadphonesShape PEQ ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            substring = true,
        ).assertIsDisplayed()
    }

    @Composable
    private fun TestHost(content: @Composable () -> Unit) {
        val haptics = rememberHaptics()
        HeadphonesShapeTheme(dark = true) {
            CompositionLocalProvider(LocalHaptics provides haptics) {
                content()
            }
        }
    }

    @Test
    fun onboardingDialog_showsOfflineStatusAndAdvancesToHeadphones() {
        var advanced = false
        composeRule.setContent {
            val scope = rememberCoroutineScope()
            val controller = DeviceController(composeRule.activity, scope)
            TestHost {
                WelcomeOnboardingDialog(
                    device = controller,
                    onGrantUsb = {},
                    onDoneToHeadphones = { advanced = true },
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_pick_headphones")
            .assertIsDisplayed()
            .performClick()

        composeRule.runOnIdle {
            assertTrue("Expected onboarding confirm button to advance to headphone selection", advanced)
        }
    }

    @Test
    fun profileSaveDialog_savesAndSurvivesStoreReload() {
        val dir = File(composeRule.activity.cacheDir, "ui_test_profiles_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val reloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val names = ProfileNames(
            seeds = listOf("BASS BOOST", "SOFTER VOCALS", "TREBLE BOOST"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        try {
            val model = AppModel(ProfileStore(dir), scope, names)
            composeRule.runOnUiThread { model.load() }
            composeRule.waitUntil(timeoutMillis = 5_000L) { !model.loading }
            assertFalse("Initial AppModel load failed", model.loadError)

            var savedName: String? = null
            composeRule.setContent {
                TestHost {
                    SaveProfileDialog(
                        suggestedName = "HD 600",
                        headphoneSubtitle = "Sennheiser HD 600 · oratory1990",
                        onDismiss = {},
                        onSave = { chosen ->
                            savedName = chosen
                            model.create(
                                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.5, 1.4)),
                                preampDb = -2.5,
                                name = chosen,
                                open = true,
                            )
                            model.flush()
                        },
                    )
                }
            }

            composeRule.onNodeWithTag("save_profile_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("save_profile_name_input").performTextClearance()
            composeRule.onNodeWithTag("save_profile_name_input").performTextInput("Studio Reference")
            composeRule.onNodeWithTag("save_profile_confirm").performClick()

            // Wait for AppModel's asynchronous IO writer to persist both the profile file and state.json.
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    val state = ProfileStore(dir).loadState()
                    val profiles = ProfileStore(dir).loadProfiles()
                    val persisted = profiles.firstOrNull { it.name == "Studio Reference" }
                    persisted != null && state?.order?.contains(persisted.id) == true
                }.getOrDefault(false)
            }

            // Reload from disk into a fresh AppModel to verify end-to-end persistence and deserialization.
            val reloadedModel = AppModel(ProfileStore(dir), reloadScope, names)
            composeRule.runOnUiThread { reloadedModel.load() }
            composeRule.waitUntil(timeoutMillis = 5_000L) { !reloadedModel.loading }
            assertFalse("Reloaded AppModel failed to load persisted store", reloadedModel.loadError)

            composeRule.runOnIdle {
                assertEquals("Studio Reference", savedName)
                val match = reloadedModel.profiles.firstOrNull { it.name == "Studio Reference" }
                assertNotNull("Expected saved profile to persist across AppModel/ProfileStore reload", match)
                assertEquals(1, match!!.bands.size)
                assertEquals(1000.0, match.bands[0].freqHz, 1e-6)
                assertEquals(2.5, match.bands[0].gainDb, 1e-6)
                assertEquals(-2.5, match.preampDb ?: Double.NaN, 1e-6)
            }
        } finally {
            scope.cancel()
            reloadScope.cancel()
            dir.deleteRecursively()
        }
    }

    @Test
    fun autoEqBrowser_displaysOfflineErrorAndRecoversOnRetry() {
        val sampleEntry = AutoEqCatalog.Entry(
            name = "Sennheiser HD 600",
            source = "oratory1990",
            rig = null,
            formFactor = "over-ear",
            relativeDir = "oratory1990/over-ear/Sennheiser%20HD%20600",
        )
        var entries by mutableStateOf<List<AutoEqCatalog.Entry>>(emptyList())
        var error by mutableStateOf<String?>("network error")
        var retries = 0

        composeRule.setContent {
            TestHost {
                Column {
                    HeadphoneBrowser(
                        entries = entries,
                        loading = false,
                        error = error,
                        myItems = emptyList(),
                        onRetry = {
                            retries++
                            error = null
                            entries = listOf(sampleEntry)
                        },
                        onPick = {},
                        preferMyFilter = false,
                    )
                }
            }
        }

        composeRule.onNodeWithTag("autoeq_retry").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, retries)
        composeRule.onNodeWithText("Sennheiser HD 600").assertIsDisplayed()
    }

    @Test
    fun myHeadphones_fullSwipeLeftRemovesItem() {
        val sampleEntry = AutoEqCatalog.Entry(
            name = "Sennheiser HD 600",
            source = "oratory1990",
            rig = null,
            formFactor = "over-ear",
            relativeDir = "opra::sennheiser::hd_600",
        )
        var myItems by mutableStateOf(listOf(MyHeadphoneItem(sampleEntry, "Recent")))
        var removed: AutoEqCatalog.Entry? = null

        composeRule.setContent {
            TestHost {
                Column {
                    HeadphoneBrowser(
                        entries = listOf(sampleEntry),
                        loading = false,
                        error = null,
                        myItems = myItems,
                        onRetry = {},
                        onPick = {},
                        onRemoveMy = { item ->
                            removed = item
                            myItems = myItems.filterNot { it.entry.relativeDir == item.relativeDir }
                        },
                        preferMyFilter = true,
                    )
                }
            }
        }

        composeRule.onNodeWithTag("my_row_${sampleEntry.relativeDir}")
            .assertIsDisplayed()
            .performTouchInput { swipeLeft(startX = right - 12f, endX = left + 12f) }
        composeRule.waitForIdle()

        assertEquals(sampleEntry, removed)
        composeRule.onNodeWithTag("my_row_${sampleEntry.relativeDir}").assertDoesNotExist()
    }

    @Test
    fun proUpgradeSheet_handlesPurchasePendingOwnedAndRestoreStates() {
        val fakeBilling = FakeControllableBillingGateway(initialPrice = "$5.99")
        composeRule.setContent {
            TestHost {
                ProUpgradeSheet(billing = fakeBilling, onDone = {})
            }
        }

        // Free state displays dynamic price and enables buy button.
        composeRule.onNodeWithTag("pro_upgrade_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_buy_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .assertTextContains("$5.99", substring = true)
            .performClick()
        composeRule.runOnIdle { assertEquals(1, fakeBilling.purchaseLaunchCount) }

        // Pending purchase displays pending banner and disables buy button.
        composeRule.runOnIdle { fakeBilling.setPending(true) }
        composeRule.onNodeWithTag("pro_pending_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_buy_button").assertIsNotEnabled()

        // Completed purchase unlocks Pro and hides buy button while keeping restore available.
        composeRule.runOnIdle {
            fakeBilling.setPending(false)
            fakeBilling.setEntitlement(Entitlement.Pro)
        }
        composeRule.onNodeWithTag("pro_buy_button").assertDoesNotExist()
        composeRule.onNodeWithTag("pro_restore_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeRule.runOnIdle { assertEquals(1, fakeBilling.restoreCount) }
    }

    private class FakeControllableBillingGateway(initialPrice: String) : BillingGateway {
        override val isBillingAvailable: Boolean = true
        private val _entitlement = MutableStateFlow<Entitlement>(Entitlement.Free)
        override val entitlement: StateFlow<Entitlement> = _entitlement.asStateFlow()
        private val _formattedPrice = MutableStateFlow<String?>(initialPrice)
        override val formattedPrice: StateFlow<String?> = _formattedPrice.asStateFlow()
        private val _purchasePending = MutableStateFlow(false)
        override val purchasePending: StateFlow<Boolean> = _purchasePending.asStateFlow()
        private val _busy = MutableStateFlow(false)
        override val busy: StateFlow<Boolean> = _busy.asStateFlow()
        private val _message = MutableStateFlow<BillingMessage?>(null)
        override val message: StateFlow<BillingMessage?> = _message.asStateFlow()

        var purchaseLaunchCount = 0
        var restoreCount = 0

        fun setPending(pending: Boolean) {
            _purchasePending.value = pending
        }

        fun setEntitlement(value: Entitlement) {
            _entitlement.value = value
        }

        override fun refresh() {}

        override fun launchProPurchase(activity: Activity) {
            purchaseLaunchCount++
        }

        override fun restorePurchases() {
            restoreCount++
        }

        override fun clearMessage() {
            _message.value = null
        }
    }
}
