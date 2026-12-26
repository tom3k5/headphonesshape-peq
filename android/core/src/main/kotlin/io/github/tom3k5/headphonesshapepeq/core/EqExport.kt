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
    GRAPHIC_EQ,
    WAVELET_TXT,
}

/**
 * Exports a [Profile] to Equalizer APO `.txt`, Linux PipeWire/EasyEffects `equalizer#0` `.json`,
 * normalized RBJ Second-Order Section (SOS) biquad coefficients (`b0, b1, b2, 1.0, a1, a2`),
 * Equalizer APO / AutoEq 127-band `GraphicEQ`, or strict single-line Wavelet `GraphicEQ.txt`.
 */
object EqExport {
    private val prettyJson = Json { prettyPrint = true }

    /** Canonical 127-band AutoEq / Wavelet GraphicEQ frequencies (20 Hz – 19,871 Hz). */
    val GRAPHIC_EQ_FREQS_HZ: DoubleArray = doubleArrayOf(
        20.0, 21.0, 22.0, 23.0, 24.0, 26.0, 27.0, 29.0, 30.0, 32.0, 34.0, 36.0, 38.0, 40.0, 43.0, 45.0,
        48.0, 50.0, 53.0, 56.0, 59.0, 63.0, 66.0, 70.0, 74.0, 78.0, 83.0, 87.0, 92.0, 97.0, 103.0, 109.0,
        115.0, 121.0, 128.0, 136.0, 143.0, 151.0, 160.0, 169.0, 178.0, 188.0, 199.0, 210.0, 222.0, 235.0,
        248.0, 262.0, 277.0, 292.0, 309.0, 326.0, 345.0, 364.0, 385.0, 406.0, 429.0, 453.0, 479.0, 506.0,
        534.0, 565.0, 596.0, 630.0, 665.0, 703.0, 743.0, 784.0, 829.0, 875.0, 924.0, 977.0, 1032.0, 1090.0,
        1151.0, 1216.0, 1284.0, 1357.0, 1433.0, 1514.0, 1599.0, 1689.0, 1784.0, 1885.0, 1991.0, 2103.0,
        2221.0, 2347.0, 2479.0, 2618.0, 2766.0, 2921.0, 3086.0, 3260.0, 3443.0, 3637.0, 3842.0, 4058.0,
        4287.0, 4528.0, 4783.0, 5052.0, 5337.0, 5637.0, 5955.0, 6290.0, 6644.0, 7018.0, 7414.0, 7831.0,
        8272.0, 8738.0, 9230.0, 9749.0, 10298.0, 10878.0, 11490.0, 12137.0, 12821.0, 13543.0, 14305.0,
        15110.0, 15961.0, 16860.0, 17809.0, 18812.0, 19871.0,
    )

    private val GRAPHIC_EQ_GRID_48K: Dsp.FreqGrid by lazy { Dsp.FreqGrid(GRAPHIC_EQ_FREQS_HZ, 48_000.0) }

    fun mimeType(format: ExportFormat): String = when (format) {
        ExportFormat.EASYEFFECTS_JSON -> "application/json"
        ExportFormat.APO_TXT, ExportFormat.BIQUAD_SOS, ExportFormat.GRAPHIC_EQ, ExportFormat.WAVELET_TXT -> "text/plain"
    }

    fun fileNameFor(profileName: String, format: ExportFormat): String {
        val base = ApoText.fileNameFor(profileName).removeSuffix(" Filters.txt")
        return when (format) {
            ExportFormat.APO_TXT -> "$base Filters.txt"
            ExportFormat.EASYEFFECTS_JSON -> "$base EasyEffects.json"
            ExportFormat.BIQUAD_SOS -> "$base Biquad SOS.txt"
            ExportFormat.GRAPHIC_EQ -> "$base GraphicEQ.txt"
            ExportFormat.WAVELET_TXT -> "$base Wavelet.txt"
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
        ExportFormat.GRAPHIC_EQ -> withAttribution(graphicEqText(profile, target, fs), attribution)
        // Wavelet's AutoEq importer requires the file to start directly with "GraphicEQ:" with no leading comments.
        ExportFormat.WAVELET_TXT -> graphicEqText(profile, target, fs)
    }

    /**
     * Evaluates the profile's combined EQ response (including preamp headroom) on the canonical 127-band
     * AutoEq / Wavelet frequency grid (`20..19871 Hz`) and formats it as a single `GraphicEQ:` line.
     */
    fun graphicEqText(profile: Profile, target: DeviceTarget, fs: Double = 48_000.0): String {
        val normalized = normalizeForTarget(profile, target)
        val preampDb = target.shownPreamp(normalized)
        val grid = if (fs == 48_000.0) GRAPHIC_EQ_GRID_48K else Dsp.FreqGrid(GRAPHIC_EQ_FREQS_HZ, fs)
        val response = Dsp.responseDb(normalized.bands, target.shelfForm, grid)
        return buildString(1_800) {
            append("GraphicEQ: ")
            for (i in GRAPHIC_EQ_FREQS_HZ.indices) {
                if (i > 0) append("; ")
                val rounded = Math.round((response[i] + preampDb) * 10.0) / 10.0
                val clean = if (rounded == 0.0) 0.0 else rounded
                append(GRAPHIC_EQ_FREQS_HZ[i].toInt())
                append(' ')
                append(String.format(Locale.US, "%.1f", clean))
            }
            append('\n')
        }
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
