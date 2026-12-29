package io.github.tom3k5.headphonesshapepeq.core

import io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings
import io.github.tom3k5.headphonesshapepeq.core.native.ProfileDacSettings
import io.github.tom3k5.headphonesshapepeq.core.native.VolumeTrim
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ProfileDacSettingsTest {

    @Test
    fun `playback setting filter includes class, filter, gain, dre, balance and excludes system UI and USB settings`() {
        val melody = DeviceTarget.MELODY.settings
        val trn = DeviceTarget.TRN.settings

        val melodyPlaybackIds = melody.filter { ProfileDacSettings.isPlaybackSettingId(it.id) }.map { it.id }.toSet()
        assertTrue("output" in melodyPlaybackIds)
        assertTrue("filter" in melodyPlaybackIds)
        assertTrue("gain" in melodyPlaybackIds)
        assertTrue("dre" in melodyPlaybackIds)
        assertTrue("balance" in melodyPlaybackIds)

        assertFalse("uac" in melodyPlaybackIds)
        assertFalse("volume" in melodyPlaybackIds)
        assertFalse("volume-steps" in melodyPlaybackIds)
        assertFalse("buttons" in melodyPlaybackIds)
        assertFalse("light" in melodyPlaybackIds)
        assertFalse("mic" in melodyPlaybackIds)

        val trnPlaybackIds = trn.filter { ProfileDacSettings.isPlaybackSetting(it) }.map { it.id }.toSet()
        assertEquals(setOf(WalkPlaySettings.BALANCE, WalkPlaySettings.WORK_MODE, WalkPlaySettings.GAIN_MODE, WalkPlaySettings.DAC_FILTER), trnPlaybackIds)
        assertTrue(ProfileDacSettings.isPlaybackSetting(VolumeTrim.ROW))
        assertFalse(ProfileDacSettings.isPlaybackSettingId(FamilySettings.USB_MODE))
        assertFalse(ProfileDacSettings.isPlaybackSettingId(FamilySettings.EQ_SWITCH))
        assertFalse(ProfileDacSettings.isPlaybackSettingId(FamilySettings.PRE_GAIN))

        val posPlaybackIds = DeviceTarget.MOONDROP_POSITION.settings
            .filter { ProfileDacSettings.isPlaybackSetting(it) }
            .map { it.id }
            .toSet()
        assertEquals(setOf(FamilySettings.GLOBAL_GAIN), posPlaybackIds)
    }

    @Test
    fun `library backup round-trips profile headphone and dac settings`() {
        val hp = ProfileHeadphone("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val dacCfg = mapOf("output" to 1, "filter" to 4, "gain" to 0, "dre" to 1)
        val p = Profile(
            id = "p-1",
            name = "HD 600 NOS",
            subtitle = "Sennheiser HD 600 · oratory1990",
            icon = "headphones",
            bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
            preampDb = -2.0,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_100_000L,
            headphone = hp,
            dacSettings = dacCfg,
        )
        val saved = LibrarySaved(p.bands, p.preampDb, hp, dacCfg)
        val encoded = LibraryFile.encode(listOf(LibraryEntry(p, saved)), "test", 1_700_000_200_000L)
        val decoded = assertIs<LibraryRead.Library>(LibraryFile.decode(encoded))
        val entry = decoded.entries.single()
        assertEquals(hp, entry.profile.headphone)
        assertEquals(dacCfg, entry.profile.dacSettings)
        assertEquals(hp, entry.saved?.headphone)
        assertEquals(dacCfg, entry.saved?.dacSettings)
    }
}
