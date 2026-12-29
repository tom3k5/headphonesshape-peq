package io.github.tom3k5.headphonesshapepeq.core.native

/**
 * Identifies DAC hardware settings that belong to a headphone listening profile (amp class, DAC filter, gain,
 * balance, DRE, upsampling, global gain offset, max volume trim), excluding host-interface / rebooting / UI
 * settings (USB UAC mode, listening volume, LED/screen/language/buttons, microphone, EQ slot switch) and
 * EQ-owned preamp registers ([FamilySettings.PRE_GAIN], which EQ sends write directly from `effectivePreampDb`).
 */
object ProfileDacSettings {
    val PLAYBACK_SETTING_IDS: Set<String> = setOf(
        WalkPlaySettings.WORK_MODE,
        "output",
        WalkPlaySettings.DAC_FILTER,
        FamilySettings.FILTER,
        WalkPlaySettings.GAIN_MODE,
        FamilySettings.GAIN,
        FamilySettings.GLOBAL_GAIN,
        VolumeTrim.ID,
        WalkPlaySettings.DRE,
        WalkPlaySettings.BALANCE,
        FamilySettings.UPSAMPLING,
    )

    fun isPlaybackSetting(setting: DacSetting): Boolean =
        setting.id in PLAYBACK_SETTING_IDS && setting.writeEnabled && !setting.reconnectsAfterWrite

    fun isPlaybackSettingId(id: String): Boolean = id in PLAYBACK_SETTING_IDS

    fun isValidValue(setting: DacSetting, value: Int): Boolean = when (setting.kind) {
        SettingKind.TOGGLE -> value in 0..1
        SettingKind.CHOICE -> value in setting.options.indices
        SettingKind.LEVEL -> value in setting.min..DacWrite.hardMax(setting)
        SettingKind.BALANCE -> value in -setting.max..setting.max
    }
}
