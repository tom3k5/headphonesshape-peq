package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.SimulationTargetDelta
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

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
) {
    constructor(p: Profile) : this(p.bands, p.preampDb, p.headphone, p.dacSettings, p.targetId, p.simulatedModel, p.simulationTargetDelta)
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
