package io.github.tom3k5.headphonesshapepeq

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tom3k5.headphonesshapepeq.billing.BillingGateway
import io.github.tom3k5.headphonesshapepeq.billing.BillingMessage
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.Page
import io.github.tom3k5.headphonesshapepeq.model.ProfileNames
import io.github.tom3k5.headphonesshapepeq.model.ProfileStore
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.HeadphonesShapeApp
import io.github.tom3k5.headphonesshapepeq.ui.HeadphonesShapeTheme
import io.github.tom3k5.headphonesshapepeq.ui.LicencesScreen
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberHaptics
import io.github.tom3k5.headphonesshapepeq.ui.sheets.FrImportSheet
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end Compose instrumentation UAT tests verifying full app navigation,
 * Simple mode mood selection + Save Profile truth table + mood suffix replacement,
 * Expert mode switching, and the Licences screen NOTICE cleanup.
 */
@RunWith(AndroidJUnit4::class)
class EndToEndUatUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun launchFullApp(
        storeDir: File,
        scope: CoroutineScope,
        onboarded: Boolean = true,
    ): AppModel {
        val ctx = composeRule.activity
        ctx.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().clear().putBoolean("onboarded_v1", onboarded).commit()
        ctx.getSharedPreferences("last_dac", Context.MODE_PRIVATE).edit().clear().commit()
        val offlineKey = DeviceTarget.recordIdOf(DeviceTarget.MICRO) ?: DeviceTarget.MICRO.caps.name
        AutoEqRepository.setConnectedHeadphone(ctx, offlineKey, null)
        AutoEqRepository.setSimulatedModel(ctx, offlineKey, null)
        AutoEqRepository.setSelectedTargetId(ctx, offlineKey, AutoEqTargets.DEFAULT.id)
        AutoEqRepository.setMorphPct(ctx, offlineKey, 100)

        val names = ProfileNames(
            seeds = listOf("BASS BOOST", "SOFTER VOCALS", "TREBLE BOOST"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        val model = AppModel(ProfileStore(storeDir), scope, names)
        composeRule.runOnUiThread { model.load() }
        composeRule.waitUntil(timeoutMillis = 5_000L) { !model.loading }

        val billing = FakeProBillingGateway()
        composeRule.setContent {
            val uiScope = rememberCoroutineScope()
            val device = remember { DeviceController(composeRule.activity, uiScope) }
            val sender = remember { Sender(model, device, uiScope) }
            val editor = remember { DacEditor(model, device, uiScope) { true } }
            DisposableEffect(device) { onDispose { device.stop() } }
            HeadphonesShapeTheme(dark = true) {
                HeadphonesShapeApp(
                    model = model,
                    device = device,
                    sender = sender,
                    editor = editor,
                    billing = billing,
                    initialPage = Page.TUNE,
                    sheetRequest = null,
                    onSheetRequestTaken = {},
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("page_tune").fetchSemanticsNodes().isNotEmpty()
        }
        return model
    }

    @Test
    fun tuneSimpleFlow_moodSelectionSaveProfileAndMoodReplacement() {
        val dir = File(composeRule.activity.cacheDir, "e2e_uat_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            val model = launchFullApp(dir, scope)
            val vocalLabel = composeRule.activity.getString(R.string.tune_mood_vocal)
            val warmLabel = composeRule.activity.getString(R.string.tune_mood_warm)

            // 1. Flat draft: Save icon rejects opening Save dialog; headphone picker shows Flat (no OPRA) at the top.
            composeRule.onNodeWithTag("tune_quick_save").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("save_profile_dialog").assertDoesNotExist()
            composeRule.onNodeWithTag("pair_headphones").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("headphones_default_option").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("headphones_default_option").assertIsDisplayed().performClick()
            composeRule.waitForIdle()

            // 2. Tap Vocal -> Strength slider scales mood curve -> Save becomes active -> opens SaveProfileDialog -> saves cleanly.
            composeRule.onNodeWithTag("mood_vocal").performClick()
            composeRule.waitForIdle()
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            val vocalPeakGain = model.effectiveProfile!!.bands.maxOf { kotlin.math.abs(it.gainDb) }
            composeRule.onNodeWithTag("strength_minus").performClick()
            composeRule.waitForIdle()
            val scaledPeakGain = model.effectiveProfile!!.bands.maxOf { kotlin.math.abs(it.gainDb) }
            assertTrue("Expected Strength minus to reduce mood curve ($scaledPeakGain < $vocalPeakGain)", scaledPeakGain < vocalPeakGain)
            composeRule.onNodeWithTag("strength_plus").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("tune_quick_save").performClick()
            composeRule.onNodeWithTag("save_profile_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("save_profile_confirm").performClick()
            composeRule.waitForIdle()
            assertEquals(1, model.profiles.size)
            assertFalse(model.canSaveOnTune(model.current))

            // 3. Neutral (flat) -> blocked; back to Vocal (unchanged) -> blocked.
            composeRule.onNodeWithTag("mood_neutral").performClick()
            composeRule.waitForIdle()
            assertFalse(model.canSaveOnTune(model.current))
            composeRule.onNodeWithTag("mood_vocal").performClick()
            composeRule.waitForIdle()
            assertFalse(model.canSaveOnTune(model.current))

            // 4. Switch to Warm -> Save enabled -> SaveChangesDialog replaces mood suffix without stacking.
            composeRule.onNodeWithTag("mood_warm").performClick()
            composeRule.waitForIdle()
            assertTrue(model.canSaveOnTune(model.current))
            composeRule.onNodeWithTag("tune_quick_save").performClick()
            composeRule.onNodeWithTag("save_changes_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("save_changes_as_new").performClick()
            composeRule.waitForIdle()

            assertEquals(2, model.profiles.size)
            val newName = model.current!!.name
            assertTrue("Expected Warm suffix in '$newName'", newName.contains(warmLabel))
            assertFalse("Expected old Vocal suffix stripped from '$newName'", newName.contains(vocalLabel))
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    @Test
    fun tuneExpertSwitch_andBottomNavigationTabsWorkEndToEnd() {
        val dir = File(composeRule.activity.cacheDir, "e2e_nav_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            launchFullApp(dir, scope)
            composeRule.onNodeWithTag("tune_exp_1").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tune_exp_0").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("page_bar_dac").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("page_dac").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("page_bar_library").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("page_library").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("page_bar_tune").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("page_tune").fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    @Test
    fun licencesScreen_expandsAllThreeDocsAndNoticeHasNoRawFilenames() {
        composeRule.setContent {
            val haptics = rememberHaptics()
            HeadphonesShapeTheme(dark = true) {
                CompositionLocalProvider(LocalHaptics provides haptics) {
                    LicencesScreen(onClose = {})
                }
            }
        }
        val noticeTitle = composeRule.activity.getString(R.string.licence_doc_notice)
        val thirdPartyTitle = composeRule.activity.getString(R.string.licence_doc_third_party)
        val apacheTitle = composeRule.activity.getString(R.string.licence_doc_apache)

        composeRule.onNodeWithTag("licences_list").performScrollToNode(hasTestTag("about_licences_card"))
        composeRule.onNodeWithText(noticeTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("licences_list").performScrollToNode(hasText("Copyright 2026 tom3k5", substring = true))
        composeRule.onNodeWithText("Copyright 2026 tom3k5", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("THIRD_PARTY_NOTICES.md", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("research/protocol/", substring = true).assertDoesNotExist()

        composeRule.onNodeWithTag("licences_list").performScrollToNode(hasText(thirdPartyTitle))
        composeRule.onNodeWithText(thirdPartyTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("licences_list").performScrollToNode(hasText(apacheTitle))
        composeRule.onNodeWithText(apacheTitle).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun customTargetAndFlatReset_workEndToEnd() {
        val dir = File(composeRule.activity.cacheDir, "e2e_custom_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            val model = launchFullApp(dir, scope)
            val noneLabel = composeRule.activity.getString(R.string.tune_target_none)
            val customLabel = composeRule.activity.getString(R.string.tune_target_custom)

            // 1. Flat draft starts with None label.
            composeRule.onNodeWithTag("pair_target", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithText(noneLabel, substring = true).assertIsDisplayed()

            // 2. Manual band edit switches SIMULATE/TARGET to Custom and enables Save.
            composeRule.runOnUiThread {
                val p = model.effectiveProfile!!
                model.setBand(0, p.bands[0].copy(gainDb = 3.0))
            }
            composeRule.waitForIdle()
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            composeRule.onNodeWithText(customLabel, substring = true).assertIsDisplayed()

            // 3. Choosing None in the target sheet restores flat EQ and disables Save.
            composeRule.onNodeWithTag("pair_target").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("autoeq_target_none").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("autoeq_target_none").performClick()
            composeRule.waitForIdle()
            assertTrue(model.isEffectivelyFlatEq(model.effectiveProfile!!))
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
            composeRule.onNodeWithText(noneLabel, substring = true).assertIsDisplayed()
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    @Test
    fun onboardingUseFlat_andHeadphonePickerFlatOption_workEndToEnd() {
        val dir = File(composeRule.activity.cacheDir, "e2e_flat_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            launchFullApp(dir, scope, onboarded = false)
            val flatTitle = composeRule.activity.getString(R.string.headphones_flat_option_title)

            // 1. Onboarding displays skip-flat button and dismisses cleanly to Flat (no OPRA).
            composeRule.onNodeWithTag("onboarding_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("onboarding_use_flat").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding_dialog").assertDoesNotExist()
            composeRule.onNodeWithText(flatTitle, substring = true).assertIsDisplayed()

            // 2. Flat (no OPRA) is pinned at the top of MY (even when empty) and ALL, and hides during search.
            composeRule.onNodeWithTag("pair_headphones").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("headphones_default_option").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("headphones_default_option").assertIsDisplayed()

            composeRule.onNodeWithTag("source_chip___my__").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("headphones_default_option").assertIsDisplayed()

            composeRule.onNodeWithTag("source_chip_all").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("headphones_default_option").assertIsDisplayed()

            composeRule.onNodeWithTag("autoeq_search").performTextInput("EW300")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("headphones_default_option").assertDoesNotExist()
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    @Test
    fun frImportSheet_displaysPluralizedSubtitleAndRigOptions() {
        val dir = File(composeRule.activity.cacheDir, "e2e_fr_${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            val names = ProfileNames(
                seeds = listOf("BASS BOOST", "SOFTER VOCALS", "TREBLE BOOST"),
                profile = { "Profile $it" },
                fromDac = "From DAC",
            )
            val model = AppModel(ProfileStore(dir), scope, names)
            composeRule.runOnUiThread { model.load() }
            composeRule.waitUntil(timeoutMillis = 5_000L) { !model.loading }
            val target = model.importTarget
            val expectedSubtitle = composeRule.activity.resources.getQuantityString(
                R.plurals.fr_import_subtitle,
                target.caps.bands,
                target.caps.name,
                target.caps.bands,
            )

            composeRule.setContent {
                val haptics = rememberHaptics()
                HeadphonesShapeTheme(dark = true) {
                    CompositionLocalProvider(LocalHaptics provides haptics) {
                        FrImportSheet(model = model, onDone = {})
                    }
                }
            }
            composeRule.onNodeWithText(expectedSubtitle).assertIsDisplayed()
            composeRule.onNodeWithTag("fr_import_pick_file").assertIsDisplayed()
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    private class FakeProBillingGateway : BillingGateway {
        override val isBillingAvailable: Boolean = true
        override val entitlement: StateFlow<Entitlement> = MutableStateFlow(Entitlement.Pro).asStateFlow()
        override val formattedPrice: StateFlow<String?> = MutableStateFlow("$5.99").asStateFlow()
        override val purchasePending: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
        override val busy: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
        override val message: StateFlow<BillingMessage?> = MutableStateFlow(null).asStateFlow()
        override fun refresh() {}
        override fun launchProPurchase(activity: Activity) {}
        override fun restorePurchases() {}
        override fun clearMessage() {}
    }
}
