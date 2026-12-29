package io.github.tom3k5.headphonesshapepeq.ui.tune

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt
import kotlin.math.abs

/** Top-level UX mode on the EQ tab: daily-use Simple vs full Precision Expert (PEQ). */
enum class TuneExperienceMode {
    SIMPLE,
    EXPERT,
}

/** Sub-mode inside Expert (PEQ): vertical Mixer (default on first entry) vs Precision PEQ. */
internal enum class EqEditMode {
    MIXER,
    PEQ,
}

/** Quick mood presets built purely on top of the 3-band Tone Tilt layer (no new solver). */
enum class ToneMood(
    @param:StringRes val labelRes: Int,
    val bassDb: Double,
    val vocalsDb: Double,
    val airDb: Double,
) {
    NEUTRAL(R.string.tune_mood_neutral, 0.0, 0.0, 0.0),
    WARM(R.string.tune_mood_warm, 2.5, -0.5, -1.0),
    VOCAL(R.string.tune_mood_vocal, -0.5, 2.0, 0.5),
    BRIGHT(R.string.tune_mood_bright, -0.5, 0.5, 2.5),
    ;

    fun matches(b: Double, v: Double, a: Double): Boolean =
        abs(bassDb - b) < 0.05 && abs(vocalsDb - v) < 0.05 && abs(airDb - a) < 0.05
}

/** Shared Tone Tilt macro state hoisted above TuneScreen so mood selection stays consistent for saves and never double-stacks. */
@Immutable
data class ToneTiltState(
    val bassDb: Double = 0.0,
    val vocalsDb: Double = 0.0,
    val airDb: Double = 0.0,
) {
    val isNeutral: Boolean get() = abs(bassDb) < 0.05 && abs(vocalsDb) < 0.05 && abs(airDb) < 0.05

    /** Matching non-neutral mood preset (e.g. `WARM`, `VOCAL`, `BRIGHT`), or null when neutral or custom. */
    val activeMood: ToneMood?
        get() = ToneMood.entries.firstOrNull { it != ToneMood.NEUTRAL && it.matches(bassDb, vocalsDb, airDb) }

    fun toProfileToneTilt(): ProfileToneTilt? =
        takeUnless { isNeutral }?.let { ProfileToneTilt(bassDb, vocalsDb, airDb) }

    companion object {
        val NEUTRAL = ToneTiltState()
    }
}

internal fun ProfileToneTilt.toToneTiltState(): ToneTiltState = ToneTiltState(bassDb, vocalsDb, airDb)

/** Label shown in the `SYMULUJ / CEL` pair card: active target/model, active mood (`Warm`/`Vocal`/`Bright`), both combined, `Custom` when EQ differs from flat, or `None`. */
internal fun formatPairTargetDisplayName(
    baseTargetName: String?,
    activeMoodLabel: String?,
    noneLabel: String,
    hasCustomEq: Boolean = false,
    customLabel: String = "",
): String {
    val base = baseTargetName?.trim()?.takeIf { it.isNotEmpty() }
    val mood = activeMoodLabel?.trim()?.takeIf { it.isNotEmpty() }
    val custom = customLabel.trim().takeIf { it.isNotEmpty() }
    return when {
        base != null && mood != null -> "$base + $mood"
        base != null -> base
        mood != null -> mood
        hasCustomEq && custom != null -> custom
        else -> noneLabel
    }
}

/** Live frequency-inspector reading when scrubbing the response graph. */
@Immutable
data class GraphInspectReading(
    val freqHz: Double,
    val origDb: Double,
    val correctedDb: Double,
    val eqDb: Double,
    val hasOriginal: Boolean,
) {
    @StringRes
    fun zoneLabelRes(): Int = when {
        freqHz < 60.0 -> R.string.graph_zone_subbass
        freqHz < 250.0 -> R.string.graph_zone_bass
        freqHz < 2_000.0 -> R.string.graph_zone_mid
        else -> R.string.graph_zone_treble
    }
}

private const val UI_PREFS = "ui"
private const val KEY_EQ_EXPERIENCE_MODE = "eq_experience_mode"
private const val KEY_EQ_EXPERT_MODE = "eq_expert_mode"

internal fun loadTuneExperienceMode(context: Context): TuneExperienceMode {
    val raw = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_EQ_EXPERIENCE_MODE, TuneExperienceMode.SIMPLE.name)
    return if (raw == TuneExperienceMode.EXPERT.name) TuneExperienceMode.EXPERT else TuneExperienceMode.SIMPLE
}

internal fun saveTuneExperienceMode(context: Context, mode: TuneExperienceMode) {
    context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        .edit {
            putString(KEY_EQ_EXPERIENCE_MODE, mode.name)
        }
}

internal fun loadEqEditMode(context: Context): EqEditMode {
    val raw = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_EQ_EXPERT_MODE, EqEditMode.MIXER.name)
    return if (raw == EqEditMode.PEQ.name) EqEditMode.PEQ else EqEditMode.MIXER
}

internal fun saveEqEditMode(context: Context, mode: EqEditMode) {
    context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        .edit {
            putString(KEY_EQ_EXPERT_MODE, mode.name)
        }
}
