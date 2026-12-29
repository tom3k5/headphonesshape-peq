package io.github.tom3k5.headphonesshapepeq.core

import java.util.Locale

/** Compact hardware capability summary derived from [DeviceTarget] for display on the DAC screen. */
data class DeviceSpecSummary(
    val bandCount: Int,
    val filterCodes: String,
    val gainRangeLabel: String,
    val preampRangeLabel: String,
    val preampStepLabel: String,
    val sampleRateHz: Int,
    val slotCount: Int,
    val slotRenameSupported: Boolean,
    val supportsAb: Boolean,
    val readOnly: Boolean,
    val uac1Only: Boolean,
)

object DeviceSpecs {
    private val TYPE_ORDER = listOf(
        FilterType.PEAK to "PK",
        FilterType.LOW_SHELF to "LS",
        FilterType.HIGH_SHELF to "HS",
        FilterType.LOW_PASS to "LP",
        FilterType.HIGH_PASS to "HP",
        FilterType.BAND_PASS to "BP",
        FilterType.BAND_STOP to "BS",
        FilterType.NOTCH to "NT",
        FilterType.ALL_PASS to "AP",
    )

    fun summarize(
        target: DeviceTarget,
        slotCount: Int = 0,
        slotNames: Boolean = false,
        reportedRateHz: Int? = null,
    ): DeviceSpecSummary {
        val caps = target.caps
        val filterCodes = TYPE_ORDER
            .filter { (t, _) -> t in caps.types }
            .joinToString(" · ") { it.second }
        val gainRange = "${fmtDb(caps.gainMinDb)} .. ${fmtSignedDb(caps.gainMaxDb)} dB"
        val preampRange = if (!target.hasPreamp) {
            "—"
        } else {
            "${fmtDb(target.preampMin)} .. ${fmtSignedDb(target.preampMax)} dB"
        }
        val preampStep = when {
            !target.hasPreamp -> "—"
            target.preampStep == 1.0 -> "1 dB"
            target.preampStep == 0.5 -> "0.5 dB"
            else -> "0.1 dB"
        }
        val rateHz: Int = reportedRateHz
            ?: target.ktMicro?.designRateHz?.toInt()
            ?: caps.coefficientRateHz.toInt()
        val effectiveSlots = maxOf(slotCount, target.fiio?.userSlots?.size ?: target.fosi?.userSlots?.size ?: 1)
        val canRename = slotNames && target.fiio != null && !target.readOnly
        return DeviceSpecSummary(
            bandCount = caps.bands,
            filterCodes = filterCodes,
            gainRangeLabel = gainRange,
            preampRangeLabel = preampRange,
            preampStepLabel = preampStep,
            sampleRateHz = rateHz,
            slotCount = effectiveSlots,
            slotRenameSupported = canRename,
            supportsAb = target.supportsRamAb || target.supportsSlotAb,
            readOnly = target.eqReadOnly,
            uac1Only = target.fosi?.uac1 == true || target.usbWritesOff,
        )
    }

    private fun fmtDb(v: Double): String =
        if (v == Math.rint(v)) v.toInt().toString()
        else String.format(Locale.US, "%.1f", v)

    private fun fmtSignedDb(v: Double): String =
        if (v > 0.0) "+${fmtDb(v)}" else fmtDb(v)
}
