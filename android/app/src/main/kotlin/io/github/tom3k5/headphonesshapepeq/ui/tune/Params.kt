package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.annotation.StringRes
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceCapabilities
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.kit.Fmt
import io.github.tom3k5.headphonesshapepeq.ui.kit.Scale
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.isShelf

/** The typed / slid band values. [home] is the value with the stronger haptic tick (1 kHz, 0 dB, Q 1). */
enum class Param(@StringRes val labelRes: Int, val unit: String, val scale: Scale?, val home: Double) {
    FREQ(R.string.param_freq, "Hz", Scale.FREQ, 1000.0),
    GAIN(R.string.param_gain, "dB", Scale.GAIN, 0.0),
    Q(R.string.param_q, "", Scale.Q, 1.0),
    PREAMP(R.string.param_preamp, "dB", null, 0.0);

    /** The name of the value (FREQ, GAIN, Q, PREAMP) as the row, the slider and the number editor call it. */
    val label: UiText get() = UiText.res(labelRes)

    fun of(b: Band): Double = when (this) {
        FREQ -> b.freqHz
        GAIN -> b.gainDb
        Q -> b.q
        PREAMP -> 0.0
    }

    fun set(b: Band, v: Double): Band = when (this) {
        FREQ -> b.copy(freqHz = v)
        GAIN -> b.copy(gainDb = v)
        Q -> b.copy(q = v)
        PREAMP -> b
    }

    /**
     * `20 000 Hz`, `-10.0 dB`, `10.00` - one line, never wrapped. [wholeDb]: the DAC keeps a whole-dB preamp only
     * (DeviceTarget.preampStep 1), so a whole preamp reads `-4 dB`, not `-4.0 dB` that invites typing tenths (user report 11.11.2026).
     */
    fun text(v: Double, wholeDb: Boolean = false): String = when (this) {
        FREQ -> "${Fmt.freq(v)} Hz"
        GAIN -> "${Fmt.gain(v)} dB"
        Q -> Fmt.q(v)
        PREAMP -> "${number(v, wholeDb)} dB"
    }

    /** [text] without the unit: the number the stacked value shows big, [unit] small beside it. */
    fun number(v: Double, wholeDb: Boolean = false): String = when (this) {
        FREQ -> Fmt.freq(v)
        GAIN -> Fmt.gain(v)
        PREAMP -> (fullDb(v) ?: wholeText(v, wholeDb))?.let { if (v > 0) "+$it" else it } ?: Fmt.gain(v)
        Q -> Fmt.q(v)
    }

    /** Plain number for the text field. */
    fun edit(v: Double, wholeDb: Boolean = false): String = when (this) {
        FREQ -> Math.round(v).toString()
        GAIN -> Fmt.gain(v).removePrefix("+")
        Q -> Fmt.q(v)
        PREAMP -> fullDb(v) ?: wholeText(v, wholeDb) ?: Fmt.gain(v).removePrefix("+")
    }

    /** The slider scale for the connected DAC's ranges (Micro/Max: [scale] itself; KA15: gain -12..+12 dB). */
    fun scaleFor(caps: DeviceCapabilities, type: FilterType? = null): Scale? = when (this) {
        FREQ -> Scale.FREQ.bounded(caps.freqMinHz, caps.freqMaxHz)
        // a shelf of a DAC that was measured narrower (caps.shelfLimits) gets its own range; every other band and DAC keeps the device range
        GAIN -> if (type != null && type.isShelf && caps.shelfLimits != null) caps.gainRange(type).let { Scale.GAIN.bounded(it.start, it.endInclusive) } else Scale.GAIN.bounded(caps.gainMinDb, caps.gainMaxDb)
        Q -> if (type != null) caps.qRange(type).let { Scale.Q.bounded(it.start, it.endInclusive) } else Scale.Q.bounded(caps.qMin, caps.qMax)
        PREAMP -> null
    }

    /**
     * Typed text -> the stored value, null if not a number. FREQ and GAIN are clamped and quantized to the device range; a typed Q is only clamped:
     * it keeps the precision the user typed (0.707 stays 0.707) until the family codec builds the register value.
     */
    fun parse(text: String, caps: DeviceCapabilities? = null, type: FilterType? = null): Double? {
        val v = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
        return when (this) {
            PREAMP -> io.github.tom3k5.headphonesshapepeq.core.Preamp.floorTo(v) // range-checked by AppModel.setPreamp (device range minus HS gains), never clamped
            else -> {
                val s = if (caps == null) scale!! else scaleFor(caps, type)!!
                if (this == Q) v.coerceIn(s.min, s.max) else s.quantize(v.coerceIn(s.min, s.max))
            }
        }
    }

    /** Preserve the scale's strong marks (including [home]) instead of downgrading them to a step. */
    fun crossing(a: Double, b: Double): Int = scale?.crossing(a, b) ?: 0

    /** Steps [current] by one fine increment in [direction] (-1 or +1), clamped and quantized to [scale]. */
    fun stepBy(current: Double, direction: Int, scale: Scale, gainStep: Double? = null): Double {
        if (direction == 0) return current.coerceIn(scale.min, scale.max)
        val dir = if (direction > 0) 1 else -1
        val next = when (this) {
            FREQ -> {
                val musical = scale.quantize(current * Math.pow(2.0, dir / 24.0))
                if (musical == current) scale.quantize(current + dir * scale.quantum) else musical
            }
            GAIN -> {
                val step = gainStep ?: scale.quantum.coerceAtLeast(0.1)
                scale.quantize(current + dir * step).onGainGrid(gainStep)
            }
            Q -> {
                val step = if (current >= 2.0) 0.1 else 0.05
                val q = scale.quantize(current + dir * step)
                if (q == current) scale.quantize(current + dir * scale.quantum) else q
            }
            PREAMP -> io.github.tom3k5.headphonesshapepeq.core.Preamp.floorTo(current + dir * (gainStep ?: 0.5), gainStep ?: 0.1)
        }
        return next.coerceIn(scale.min, scale.max)
    }
}

/** Match AppModel's emulated HIGH SHELF grid after the normal tenths quantization. */
internal fun Double.onGainGrid(step: Double?): Double =
    if (step != null && isFinite()) Math.round(this / step) * step else this

/** A stored preamp that is not on a 0.1 dB step (a preserved import) in full, so the row, the editor and a refusal show one number; null otherwise. */
private fun fullDb(v: Double): String? =
    if (v.isFinite() && v != Math.round(v * 10) / 10.0) java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString() else null

/** A whole preamp on a whole-dB DAC without the decimal (`-4`, `0`; the caller adds `+`); null otherwise (`-4.0` stays on a 0.1 dB DAC). */
private fun wholeText(v: Double, wholeDb: Boolean): String? =
    if (wholeDb && v.isFinite() && kotlin.math.abs(v) < 1e9 && v == Math.rint(v)) Math.rint(v).toLong().toString() else null
