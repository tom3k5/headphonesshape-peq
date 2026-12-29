package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.round

/**
 * Single pure-Kotlin source of truth for direct preamp-matched A/B attenuation across all hardware A/B modes
 * (WalkPlay volatile RAM, MOONDROP Position RAM pre-gain, FiiO/SnowSky volume, Fosi DS3 volume).
 *
 * Matching is strictly attenuation-only: B (Original/Bypass) keeps A's exact preamp / modification dB and is
 * never boosted above the active reference control level. Any remaining gap from hardware clamping or step
 * quantization is reported in `residualDb`.
 */
object AbLoudness {
    /** Computed B-bypass parameters for WalkPlay RAM A/B (`TRN Black Pearl`, `Protocol Micro`, `Truthear KEYX`). */
    data class WalkPlayRamPlan(
        val bypassPreampDb: Int,
        val residualDb: Double,
    )

    /** Computed B-bypass control value and exact residual for slot/switch hardware A/B. */
    data class ControlAbPlan(
        val controlB: Double,
        val residualDb: Double,
    )

    /**
     * Plans flat B-bypass for WalkPlay RAM DACs: flattens all bands to 0 dB while keeping A's exact preamp register.
     * No `01 03` frame is needed on toggle and B is never louder than A's modification dB.
     */
    fun planWalkPlayRam(refPreampDb: Int): WalkPlayRamPlan =
        WalkPlayRamPlan(bypassPreampDb = refPreampDb, residualDb = 0.0)

    /**
     * Plans MOONDROP Position B-bypass PRE_GAIN (`0x23`): matches A's exact pre-gain (clamped <= 0 dB and quantized
     * to [stepDb], default 0.5 dB on FW 0.5).
     */
    fun planPositionAb(
        refPreGainDb: Double,
        minDb: Double,
        stepDb: Double = Dsp.POSITION_PRE_GAIN_STEP_DB,
    ): ControlAbPlan {
        val target = minOf(0.0, refPreGainDb)
        val controlB = (round(target / stepDb) * stepDb).coerceIn(minDb, 0.0)
        return ControlAbPlan(
            controlB = controlB,
            residualDb = target - controlB,
        )
    }

    /**
     * Plans attenuating volume for slot/switch hardware A/B (`FiiO/SnowSky`, `Fosi DS3`) directly from A's
     * [refPreampDb] and any known hardware [bypassOffsetDb] (e.g. `+3.0 dB` on Fosi DS3 UAC1, where EQ OFF is louder).
     * Never boosts above [currentVolDb].
     */
    fun planVolumeAb(
        currentVolDb: Double,
        refPreampDb: Double,
        bypassOffsetDb: Double = 0.0,
        stepDb: Double,
        minDb: Double,
    ): ControlAbPlan {
        val targetAttenDb = minOf(0.0, refPreampDb)
        val netDeltaDb = targetAttenDb - bypassOffsetDb
        val rawB = currentVolDb + minOf(0.0, netDeltaDb)
        val controlB = (round(rawB / stepDb) * stepDb).coerceIn(minDb, currentVolDb)
        return ControlAbPlan(
            controlB = controlB,
            residualDb = (currentVolDb + targetAttenDb) - (controlB + bypassOffsetDb),
        )
    }
}
