package io.github.tom3k5.headphonesshapepeq.billing

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.ProfileNames
import io.github.tom3k5.headphonesshapepeq.model.ProfileStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking

class FeatureGateTest {

    private fun testModel(seeds: List<String> = listOf("BASS BOOST", "SOFTER VOCALS", "TREBLE BOOST")): Pair<AppModel, CoroutineScope> {
        val dir = Files.createTempDirectory("hs-feature-gate-test").toFile().apply { deleteOnExit() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = seeds,
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        return AppModel(ProfileStore(dir), scope, names) to scope
    }

    @Test
    fun `Free and Pro FeatureGate enforce exact limits`() {
        val free = FeatureGate(Entitlement.Free)
        assertFalse(free.isPro)
        assertEquals(1, free.maxCustomProfiles)
        assertEquals(1, free.maxMyHeadphones)
        assertFalse(free.canExportFiles)
        assertFalse(free.canImportMultiProfileBackup)
        assertTrue(free.canSaveNewCustomProfile(0))
        assertFalse(free.canSaveNewCustomProfile(1))
        assertFalse(free.canSaveNewCustomProfile(5))

        val pro = FeatureGate(Entitlement.Pro)
        assertTrue(pro.isPro)
        assertNull(pro.maxCustomProfiles)
        assertNull(pro.maxMyHeadphones)
        assertTrue(pro.canExportFiles)
        assertTrue(pro.canImportMultiProfileBackup)
        assertTrue(pro.canSaveNewCustomProfile(0))
        assertTrue(pro.canSaveNewCustomProfile(1))
        assertTrue(pro.canSaveNewCustomProfile(50))
    }

    @Test
    fun `customProfileCount excludes untouched legacy seeds across locale changes and counts archived user profiles`() {
        // App launched in Polish locale while library contains untouched English and Chinese legacy seeds.
        val (model, scope) = testModel(seeds = listOf("PODBICIE BASU", "ŁAGODNIEJSZY WOKAL", "PODBICIE GÓRY"))
        try {
            val free = FeatureGate(Entitlement.Free)
            assertEquals(0, model.customProfileCount())
            assertTrue(free.canSaveNewCustomProfile(model.customProfileCount()))

            model.profiles.add(
                Profile(
                    id = "seed-en",
                    name = "BASS BOOST",
                    subtitle = "",
                    icon = "speaker",
                    bands = listOf(Band("b1", FilterType.LOW_SHELF, 105.0, 5.0, 0.7)),
                    preampDb = null,
                    createdAt = 1L,
                    updatedAt = 1L,
                ),
            )
            model.profiles.add(
                Profile(
                    id = "seed-zh",
                    name = "高频增强",
                    subtitle = "",
                    icon = "sun",
                    bands = listOf(Band("b2", FilterType.HIGH_SHELF, 7000.0, 4.0, 0.7)),
                    preampDb = null,
                    createdAt = 2L,
                    updatedAt = 2L,
                ),
            )
            assertEquals(0, model.customProfileCount())
            assertTrue(free.canSaveNewCustomProfile(model.customProfileCount()))

            // Saving 1 custom profile reaches the Free limit.
            val custom = model.create(
                bands = listOf(Band("b3", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = -2.0,
                name = "HD 600",
                open = false,
            )
            assertEquals(1, model.customProfileCount())
            assertFalse(free.canSaveNewCustomProfile(model.customProfileCount()))

            // Archiving the custom profile must NOT bypass the Free limit.
            model.setArchived(custom.id, true)
            assertEquals(1, model.customProfileCount())
            assertFalse(free.canSaveNewCustomProfile(model.customProfileCount()))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `openDacDraft loads DAC EQ into draft without incrementing saved custom profile count`() {
        val (model, scope) = testModel()
        try {
            val free = FeatureGate(Entitlement.Free)
            val first = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 500.0, 1.5, 1.0)),
                preampDb = -1.5,
                name = "My IEM",
                open = false,
            )
            assertEquals(1, model.customProfileCount())
            assertFalse(free.canSaveNewCustomProfile(model.customProfileCount()))

            model.openDacDraft(
                bands = listOf(Band("b2", FilterType.PEAK, 3000.0, -2.0, 1.4)),
                preampDb = 0.0,
                name = "USER 2",
                open = false,
            )
            assertEquals(1, model.customProfileCount())
            assertNull(model.currentId)
            val draft = assertNotNull(model.draft)
            assertEquals(AppModel.DRAFT_ID, draft.id)
            assertEquals("USER 2", draft.name)
            assertEquals(1, draft.bands.size)
            assertEquals(3000.0, draft.bands[0].freqHz)
            // Existing profile stays intact in the library.
            assertNotNull(model.byId(first.id))
        } finally {
            scope.cancel()
        }
    }

    private data class FakeOffer(
        val purchaseOptionId: String?,
        val priceAmountMicros: Long,
        val offerToken: String?,
    )

    @Test
    fun `selectBestLifetimeOffer picks cheaper promotional offer under buy-lifetime`() {
        val base = FakeOffer("buy-lifetime", 5_990_000L, "token-base")
        val earlySupporter = FakeOffer("buy-lifetime", 3_990_000L, "token-promo")
        val otherOption = FakeOffer("rent-7d", 1_990_000L, "token-rent")

        val chosen = selectBestLifetimeOffer(
            offers = listOf(base, earlySupporter, otherOption),
            purchaseOptionId = { it.purchaseOptionId },
            priceAmountMicros = { it.priceAmountMicros },
            offerToken = { it.offerToken },
        )
        assertEquals(earlySupporter, chosen)
    }

    @Test
    fun `selectBestLifetimeOffer skips blank token and falls back cleanly when buy-lifetime is absent`() {
        val brokenPromo = FakeOffer("buy-lifetime", 3_990_000L, "")
        val validBase = FakeOffer("buy-lifetime", 5_990_000L, "token-base")

        val chosen = selectBestLifetimeOffer(
            offers = listOf(brokenPromo, validBase),
            purchaseOptionId = { it.purchaseOptionId },
            priceAmountMicros = { it.priceAmountMicros },
            offerToken = { it.offerToken },
        )
        assertEquals(validBase, chosen)

        val fallbackCheap = FakeOffer("legacy-option", 4_990_000L, "token-legacy")
        val fallbackExpensive = FakeOffer("other-option", 7_990_000L, "token-other")
        val fallback = selectBestLifetimeOffer(
            offers = listOf(fallbackExpensive, fallbackCheap),
            purchaseOptionId = { it.purchaseOptionId },
            priceAmountMicros = { it.priceAmountMicros },
            offerToken = { it.offerToken },
        )
        assertEquals(fallbackCheap, fallback)
        assertNull(
            selectBestLifetimeOffer(
                offers = emptyList<FakeOffer>(),
                purchaseOptionId = { it.purchaseOptionId },
                priceAmountMicros = { it.priceAmountMicros },
                offerToken = { it.offerToken },
            ),
        )
    }

    @Test
    fun `awaitBillingSetup handles initial success, duplicate disconnect callbacks, failure, and exceptions`() = runBlocking {
        // Success followed by a later disconnect callback must resolve true without double-resuming.
        assertTrue(
            awaitBillingSetup { onResult ->
                onResult(true)
                onResult(false)
            },
        )
        // Disconnect before setup finishes resolves false.
        assertFalse(
            awaitBillingSetup { onResult ->
                onResult(false)
                onResult(true)
            },
        )
        // Synchronous exception during binding resolves false cleanly.
        assertFalse(
            awaitBillingSetup { _ ->
                throw IllegalStateException("Play Store service unavailable")
            },
        )
    }
}
