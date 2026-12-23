package io.github.tom3k5.headphonesshapepeq.core

import java.util.Locale
import kotlin.math.pow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** Supported file export formats for a saved or shared EQ profile. */
enum class ExportFormat {
    APO_TXT,
    EASYEFFECTS_JSON,
    BIQUAD_SOS,
}

/**
 * Exports a [Profile] to Equalizer APO `.txt`, Linux PipeWire/EasyEffects `equalizer#0` `.json`,
 * or normalized RBJ Second-Order Section (SOS) biquad coefficients (`b0, b1, b2, 1.0, a1, a2`).
 */
object EqExport {
    private val prettyJson = Json { prettyPrint = true }

    fun mimeType(format: ExportFormat): String = when (format) {
        ExportFormat.EASYEFFECTS_JSON -> "application/json"
        ExportFormat.APO_TXT, ExportFormat.BIQUAD_SOS -> "text/plain"
    }

    fun fileNameFor(profileName: String, format: ExportFormat): String {
        val base = ApoText.fileNameFor(profileName).removeSuffix(" Filters.txt")
        return when (format) {
            ExportFormat.APO_TXT -> "$base Filters.txt"
            ExportFormat.EASYEFFECTS_JSON -> "$base EasyEffects.json"
            ExportFormat.BIQUAD_SOS -> "$base Biquad SOS.txt"
        }
    }

    fun fileText(
        profile: Profile,
        target: DeviceTarget,
        format: ExportFormat,
        fs: Double = 48_000.0,
        attribution: List<String> = emptyList(),
    ): String = when (format) {
        ExportFormat.APO_TXT -> withAttribution(ApoText.fileText(profile, target), attribution)
        ExportFormat.EASYEFFECTS_JSON -> easyEffectsJson(profile, target, attribution)
        ExportFormat.BIQUAD_SOS -> withAttribution(biquadSosText(profile, target, fs), attribution)
    }

    private fun withAttribution(text: String, attribution: List<String>): String {
        if (attribution.isEmpty()) return text
        val header = attribution.joinToString(separator = "\n", postfix = "\n")
        return header + text
    }

    /** Formats a PipeWire / EasyEffects v7+ output preset containing a single IIR `equalizer#0` block. */
    fun easyEffectsJson(profile: Profile, target: DeviceTarget, attribution: List<String> = emptyList()): String {
        val normalized = normalizeForTarget(profile, target)
        val bands = normalized.bands
        val preampDb = target.shownPreamp(normalized)
        val bandMap = buildJsonObject {
            bands.forEachIndexed { idx, b ->
                putJsonObject("band$idx") {
                    put("frequency", b.freqHz)
                    put("gain", if (b.type.isPass) 0.0 else b.gainDb)
                    put("mode", "RLC (BT)")
                    put("mute", !b.enabled)
                    put("q", b.q)
                    put("slope", "x1")
                    put("solo", false)
                    put("type", easyEffectsType(b.type))
                    put("width", 4.0)
                }
            }
        }
        val eqBlock = buildJsonObject {
            put("balance", 0.0)
            put("bypass", false)
            put("input-gain", roundDb(preampDb))
            put("left", bandMap)
            put("mode", "IIR")
            put("num-bands", bands.size)
            put("output-gain", 0.0)
            put("pitch-left", 0.0)
            put("pitch-right", 0.0)
            put("right", bandMap)
            put("split-channels", false)
        }
        val root = buildJsonObject {
            // EasyEffects reads the input/output pipeline. Keep attribution in a separate
            // top-level field so it travels with the JSON without changing the equalizer.
            if (attribution.isNotEmpty()) {
                put("headphonesshape_peq_attribution", JsonArray(attribution.map(::JsonPrimitive)))
            }
            putJsonObject("output") {
                put("blocklist", JsonArray(emptyList()))
                putJsonObject("equalizer#0") {
                    for ((k, v) in eqBlock) put(k, v)
                }
                put("plugins_order", JsonArray(listOf(JsonPrimitive("equalizer#0"))))
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root) + "\n"
    }

    /** Formats normalized RBJ biquad coefficients (`b0, b1, b2, 1.0, a1, a2`) per enabled band at [fs] Hz. */
    fun biquadSosText(profile: Profile, target: DeviceTarget, fs: Double = 48_000.0): String = buildString {
        val normalized = normalizeForTarget(profile, target)
        val preampDb = target.shownPreamp(normalized)
        val linearGain = 10.0.pow(preampDb / 20.0)
        append("# HeadphonesShape PEQ — Normalized RBJ Biquad Second-Order Sections (SOS)\n")
        append("# Profile: ").append(profile.name.ifBlank { "Untitled" }).append('\n')
        append("# Device: ").append(target.caps.name).append(" (shelfForm=").append(target.shelfForm.name).append(")\n")
        append("# SampleRate: ").append(fs.toInt()).append(" Hz\n")
        append(String.format(Locale.US, "# Preamp: %.2f dB (linear %.8f)\n", preampDb, linearGain))
        append("# Columns: index, state, type, fc_Hz, gain_dB, q, b0, b1, b2, a0(=1.0), a1, a2\n")
        normalized.bands.forEachIndexed { idx, b ->
            val sos = Dsp.biquad(b, target.shelfForm, fs)
            val state = if (b.enabled) "ON" else "OFF"
            val gain = if (b.type.isPass) 0.0 else b.gainDb
            append(
                String.format(
                    Locale.US,
                    "SOS %02d %s %-10s fc=%.2f gain=%.2f q=%.4f : [%.12f, %.12f, %.12f, 1.000000000000, %.12f, %.12f]\n",
                    idx + 1,
                    state,
                    b.type.name,
                    b.freqHz,
                    gain,
                    b.q,
                    sos.b0,
                    sos.b1,
                    sos.b2,
                    sos.a1,
                    sos.a2,
                ),
            )
        }
    }

    private fun normalizeForTarget(profile: Profile, target: DeviceTarget): Profile {
        val step = target.highShelfStepDb
        if (profile.preampDb != null || step == null || profile.bands.none { it.enabled && it.type == FilterType.HIGH_SHELF }) {
            return profile
        }
        val bands = profile.bands.map { b ->
            if (b.enabled && b.type == FilterType.HIGH_SHELF) b.copy(gainDb = Preamp.floorTo(b.gainDb, step)) else b
        }
        return profile.copy(bands = bands)
    }

    private fun easyEffectsType(type: FilterType): String = when (type) {
        FilterType.PEAK -> "Bell"
        FilterType.LOW_SHELF -> "Lo-shelf"
        FilterType.HIGH_SHELF -> "Hi-shelf"
        FilterType.LOW_PASS -> "Lo-pass"
        FilterType.HIGH_PASS -> "Hi-pass"
        FilterType.BAND_PASS -> "Bandpass"
        FilterType.NOTCH, FilterType.BAND_STOP -> "Notch"
        FilterType.ALL_PASS -> "Allpass"
    }

    private fun roundDb(x: Double): Double = Math.round(x * 100.0) / 100.0
}
