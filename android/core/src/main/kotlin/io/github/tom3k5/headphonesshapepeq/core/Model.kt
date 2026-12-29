package io.github.tom3k5.headphonesshapepeq.core

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Filter shapes the editor knows. Which of them a device accepts is in its [DeviceCapabilities]. Stored by name, so
 * new shapes are only ever appended.
 */
@Serializable
enum class FilterType { PEAK, LOW_SHELF, HIGH_SHELF, LOW_PASS, HIGH_PASS, BAND_PASS, ALL_PASS, NOTCH, BAND_STOP }

/** Pass and stop filters have no gain of their own (HeadphonesShape PEQ keeps their [Band.gainDb] at 0). */
val FilterType.isPass: Boolean
    get() = this == FilterType.LOW_PASS || this == FilterType.HIGH_PASS ||
        this == FilterType.BAND_PASS || this == FilterType.ALL_PASS ||
        this == FilterType.NOTCH || this == FilterType.BAND_STOP

/** LOW SHELF and HIGH SHELF: the shapes whose Q is a slope and, on some DACs, is scaled or compensated. */
val FilterType.isShelf: Boolean
    get() = this == FilterType.LOW_SHELF || this == FilterType.HIGH_SHELF

/**
 * One EQ band as the user means it (the intended filter, before any device compensation).
 * [gainDb] is ignored by pass and stop filters (HeadphonesShape PEQ stores 0 for them).
 */
@Serializable
data class Band(
    val id: String,
    val type: FilterType,
    val freqHz: Double,
    val gainDb: Double,
    val q: Double,
    val enabled: Boolean = true,
)

/** AutoEQ headphone measurement linked to a library profile so selecting the profile also selects the headphones on the DAC tab. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ProfileHeadphone(
    val name: String,
    val source: String,
    val rig: String? = null,
    val formFactor: String? = null,
    val relativeDir: String,
    /** OPRA EQ id. Omitted from JSON while null so the existing library format stays readable. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val opraEqId: String? = null,
    /** OPRA product id (`vendor::product`). Omitted from JSON while null. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val opraProductId: String? = null,
    /** OPRA `details` text for the linked preset. Omitted from JSON while null. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val details: String? = null,
) {
    fun toEntry(): AutoEqCatalog.Entry = AutoEqCatalog.Entry(
        name = name,
        source = source,
        rig = rig,
        formFactor = formFactor,
        relativeDir = relativeDir,
    )

    companion object {
        fun fromEntry(entry: AutoEqCatalog.Entry): ProfileHeadphone = ProfileHeadphone(
            name = entry.name,
            source = entry.source,
            rig = entry.rig,
            formFactor = entry.formFactor,
            relativeDir = entry.relativeDir,
            opraEqId = entry.relativeDir.takeIf { "::" in it },
            opraProductId = entry.relativeDir.substringBefore("::").replaceFirst(":", "::").takeIf { "::" in entry.relativeDir },
            details = entry.rig,
        )
    }
}

/** A user-provided target difference on the fit or evaluation grid and its attribution. */
@Serializable
data class SimulationTargetDelta(
    val db: List<Double>,
    val attribution: String,
)

/** Saved 3-band macro Tone Tilt state (`Bass` / `Vocals` / `Air`) so mood chips survive save, reload, and restart. */
@Serializable
data class ProfileToneTilt(
    val bassDb: Double = 0.0,
    val vocalsDb: Double = 0.0,
    val airDb: Double = 0.0,
) {
    val isNeutral: Boolean get() =
        kotlin.math.abs(bassDb) < 0.05 && kotlin.math.abs(vocalsDb) < 0.05 && kotlin.math.abs(airDb) < 0.05
}

/**
 * A named profile in the library. [preampDb] = null means auto (see [Preamp.auto]).
 * Times are epoch milliseconds. [archived] is written only when true, so an active profile's file keeps
 * the pre-v1 bytes (older files without the field load as active).
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Profile(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val icon: String = "",
    val bands: List<Band>,
    val preampDb: Double? = null,
    val createdAt: Long,
    val updatedAt: Long,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val archived: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val headphone: ProfileHeadphone? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val dacSettings: Map<String, Int> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER) val targetId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val simulatedModel: ProfileHeadphone? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val simulationTargetDelta: SimulationTargetDelta? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val toneTilt: ProfileToneTilt? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val toneBaseBands: List<Band>? = null,
) {
    /** The preamp that goes with this profile: the stored value, or the auto value when none is stored. AUTO draws the shelves in [form], the one the DAC plays ([ShelfForm]). */
    fun effectivePreampDb(form: ShelfForm): Double = preampDb ?: Preamp.auto(bands, form).toDouble()
}
