package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt
import io.github.tom3k5.headphonesshapepeq.core.SimulationTargetDelta
import kotlin.math.abs
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

private const val EQ_COMPARE_EPS = 1e-6
private const val TONE_NEUTRAL_EPS = 0.05

internal fun sameOptionalDb(a: Double?, b: Double?): Boolean =
    if (a == null || b == null) a == b else abs(a - b) <= EQ_COMPARE_EPS

internal fun sameBandContent(a: Band, b: Band): Boolean =
    a.type == b.type &&
        a.enabled == b.enabled &&
        abs(a.freqHz - b.freqHz) <= EQ_COMPARE_EPS &&
        abs(a.gainDb - b.gainDb) <= EQ_COMPARE_EPS &&
        abs(a.q - b.q) <= EQ_COMPARE_EPS

internal fun sameBandList(a: List<Band>, b: List<Band>): Boolean =
    a.size == b.size && a.indices.all { sameBandContent(a[it], b[it]) }

internal fun ProfileToneTilt?.normalizedToneTilt(): ProfileToneTilt? =
    this?.takeUnless { abs(bassDb) < TONE_NEUTRAL_EPS && abs(vocalsDb) < TONE_NEUTRAL_EPS && abs(airDb) < TONE_NEUTRAL_EPS }

internal fun sameToneTilt(a: ProfileToneTilt?, b: ProfileToneTilt?): Boolean {
    val na = a.normalizedToneTilt()
    val nb = b.normalizedToneTilt()
    if (na == null || nb == null) return na == nb
    return abs(na.bassDb - nb.bassDb) <= EQ_COMPARE_EPS &&
        abs(na.vocalsDb - nb.vocalsDb) <= EQ_COMPARE_EPS &&
        abs(na.airDb - nb.airDb) <= EQ_COMPARE_EPS
}

/** The part of a profile that UNDO / REDO / RESTORE bring back: the bands, preamp, and (for SAVED checkpoints) linked headphones and DAC settings. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EqState(
    val bands: List<Band>,
    val preampDb: Double? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val headphone: ProfileHeadphone? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val dacSettings: Map<String, Int> = emptyMap(),
    @EncodeDefault(EncodeDefault.Mode.NEVER) val targetId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val simulatedModel: ProfileHeadphone? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val simulationTargetDelta: SimulationTargetDelta? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val toneTilt: ProfileToneTilt? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val toneBaseBands: List<Band>? = null,
) {
    constructor(p: Profile) : this(p.bands, p.preampDb, p.headphone, p.dacSettings, p.targetId, p.simulatedModel, p.simulationTargetDelta, p.toneTilt, p.toneBaseBands)

    /** Semantic equality ignoring volatile random [Band.id] UUIDs and normalizing neutral [toneTilt] / base bands. */
    fun sameContentAs(other: EqState): Boolean =
        sameEqAndDacSettingsAs(other) &&
            headphone == other.headphone &&
            targetId == other.targetId &&
            simulatedModel == other.simulatedModel &&
            simulationTargetDelta == other.simulationTargetDelta

    /**
     * Semantic equality on EQ curve, preamp, tone tilt, and DAC playback settings only (ignoring volatile [Band.id]
     * UUIDs and headphone/target overlay fields). Used to detect whether a DAC-loaded draft has been modified.
     */
    fun sameEqAndDacSettingsAs(other: EqState): Boolean {
        val na = toneTilt.normalizedToneTilt()
        val nb = other.toneTilt.normalizedToneTilt()
        val baseSame = if (na == null && nb == null) true
        else sameBandList(toneBaseBands.orEmpty(), other.toneBaseBands.orEmpty())
        return sameBandList(bands, other.bands) &&
            sameOptionalDb(preampDb, other.preampDb) &&
            dacSettings == other.dacSettings &&
            sameToneTilt(na, nb) &&
            baseSame
    }
}

/**
 * One profile's edit history. [undo] ends with the most recent step; [sent] is the SAVED version (every profile has one): the EQ as it was
 * last verified on the DAC, imported (PASTE, a file, FROM DAC) or saved explicitly in the Library (SAVE ALL, SAVE) or when the profile was created;
 * null until one of those happens. (Stored under the name it had before 1.5.0, LAST SENT: existing checkpoints are the SAVED versions.)
 */
@Serializable
data class ProfileHistory(
    val undo: List<EqState> = emptyList(),
    val redo: List<EqState> = emptyList(),
    val sent: EqState? = null,
)

/** filesDir/history.json: every profile's history, by profile id. */
@Serializable
data class HistoryFile(val profiles: Map<String, ProfileHistory> = emptyMap())
