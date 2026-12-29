package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceCapabilities
import io.github.tom3k5.headphonesshapepeq.core.DeviceFit
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import io.github.tom3k5.headphonesshapepeq.core.isPass
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.kit.GRID_F
import io.github.tom3k5.headphonesshapepeq.ui.kit.GRID_LIMIT_DB
import io.github.tom3k5.headphonesshapepeq.ui.kit.LiftGuard
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.NodeFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.QFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.Scale
import io.github.tom3k5.headphonesshapepeq.ui.kit.gridDb
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln

/**
 * Plot mapping: log frequency 20 Hz - 20 kHz across, [gainLo]..[gainHi] dB down.
 * Supports asymmetric insets ([padLeft], [padRight], [padTop], [padBottom]) so Y-axis labels occupy a
 * dedicated left margin without ever overlapping curves, while keeping the symmetric constructor for tests.
 */
class PlotMap(
    private val w: Float,
    private val h: Float,
    private val padLeft: Float,
    private val padRight: Float,
    private val padTop: Float,
    private val padBottom: Float,
    private val gainLo: Double = -12.0,
    private val gainHi: Double = 12.0,
) {
    constructor(
        w: Float,
        h: Float,
        pad: Float,
        gainLo: Double = -12.0,
        gainHi: Double = 12.0,
    ) : this(w, h, pad, pad, pad, pad, gainLo, gainHi)

    private val span = ln(1000.0)
    private val gainSpan = (gainHi - gainLo).coerceAtLeast(1.0)
    private val plotW = (w - padLeft - padRight).coerceAtLeast(1f)
    private val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

    fun x(f: Double): Float = (padLeft + plotW * ln(f.coerceAtLeast(Dsp.FMIN) / Dsp.FMIN) / span).toFloat()
    fun y(g: Double): Float = (padTop + plotH * (gainHi - g.coerceIn(gainLo, gainHi)) / gainSpan).toFloat()

    fun curveY(band: Band, curve: DoubleArray): Float {
        if (!curve[0].isFinite()) return y(band.gainDb)
        val index = (ln(band.freqHz / Dsp.FMIN) / span).coerceIn(0.0, 1.0) * curve.lastIndex
        val left = index.toInt().coerceAtMost(curve.lastIndex - 1)
        val start = y(curve[left])
        return start + (y(curve[left + 1]) - start) * (index - left).toFloat()
    }

    fun f(x: Float): Double = 20.0 * exp(((x - padLeft) / plotW).coerceIn(0f, 1f) * span)
    fun g(y: Float): Double = gainHi - gainSpan * ((y - padTop) / plotH).coerceIn(0f, 1f)

    companion object {
        /** The plot's gain range for a DAC: its own bounds, never narrower than -12..+12 (or -18..+18 when FR overlays are active). */
        fun range(caps: DeviceCapabilities, frOverlay: Boolean = false): Pair<Double, Double> =
            if (frOverlay) minOf(-18.0, caps.gainMinDb) to maxOf(18.0, caps.gainMaxDb)
            else minOf(-12.0, caps.gainMinDb) to maxOf(12.0, caps.gainMaxDb)

        /**
         * Vertically centers the plot around visible curves ([targetCurve], [originalCurve], and [bands]),
         * expanding when Nyquist cramping or curves exceed default bounds.
         */
        fun rangeForCurves(
            caps: DeviceCapabilities,
            bands: List<Band>,
            shelfForm: ShelfForm,
            targetCurve: DoubleArray?,
            originalCurve: DoubleArray?,
            showCramping: Boolean = false,
            crampingRateHz: Double = Dsp.REFERENCE_DAC_FS,
            deltaView: Boolean = false,
        ): Pair<Double, Double> {
            val crampDigital = if (showCramping && bands.isNotEmpty()) {
                DoubleArray(Dsp.DISPLAY_POINTS).takeIf {
                    runCatching { Dsp.responseDbAtRate(bands, shelfForm, crampingRateHz, it) }.isSuccess
                }
            } else null
            val crampIdeal = if (showCramping && bands.isNotEmpty()) {
                DoubleArray(Dsp.DISPLAY_POINTS).takeIf {
                    runCatching { Dsp.responseDbAtRate(bands, shelfForm, Dsp.OVERSAMPLED_FS, it) }.isSuccess
                }
            } else null
            if (targetCurve == null && originalCurve == null) {
                var (lo, hi) = range(caps, false)
                if (crampDigital != null) {
                    for (v in crampDigital) if (v.isFinite()) {
                        if (v < lo) lo = floor(v / 6.0) * 6.0
                        if (v > hi) hi = ceil(v / 6.0) * 6.0
                    }
                }
                if (crampIdeal != null) {
                    for (v in crampIdeal) if (v.isFinite()) {
                        if (v < lo) lo = floor(v / 6.0) * 6.0
                        if (v > hi) hi = ceil(v / 6.0) * 6.0
                    }
                }
                return lo to hi
            }
            val tmp = DoubleArray(Dsp.DISPLAY_POINTS)
            val ok = runCatching { Dsp.responseDb(bands, shelfForm, Dsp.DISPLAY_GRID, tmp) }.isSuccess
            var minDb = Double.POSITIVE_INFINITY
            var maxDb = Double.NEGATIVE_INFINITY
            fun track(v: Double) {
                if (v.isFinite()) {
                    if (v < minDb) minDb = v
                    if (v > maxDb) maxDb = v
                }
            }
            if (targetCurve != null && targetCurve.size == Dsp.DISPLAY_POINTS) {
                if (deltaView) track(0.0) else for (v in targetCurve) track(v)
            }
            if (originalCurve != null && originalCurve.size == Dsp.DISPLAY_POINTS) {
                for (i in originalCurve.indices) {
                    val tOff = if (deltaView && targetCurve != null && targetCurve.size == Dsp.DISPLAY_POINTS) targetCurve[i] else 0.0
                    val o = originalCurve[i] - tOff
                    if (o.isFinite()) {
                        track(o)
                        if (ok && tmp[i].isFinite()) track(o + tmp[i])
                        if (crampDigital != null && crampDigital[i].isFinite()) track(o + crampDigital[i])
                        if (crampIdeal != null && crampIdeal[i].isFinite()) track(o + crampIdeal[i])
                    }
                }
            } else {
                if (ok) for (v in tmp) track(v)
                if (crampDigital != null) for (v in crampDigital) track(v)
                if (crampIdeal != null) for (v in crampIdeal) track(v)
            }
            if (!minDb.isFinite() || !maxDb.isFinite() || maxDb < minDb) return range(caps, true)
            val snapLo = minOf(-10.0, floor((minDb - 1.5) / 5.0) * 5.0)
            val snapHi = maxOf(10.0, ceil((maxDb + 1.5) / 5.0) * 5.0)
            return snapLo to snapHi
        }
    }
}

private fun gridDb5(lo: Double, hi: Double): List<Double> =
    generateSequence(ceil(lo / 5.0) * 5.0) { it + 5.0 }.takeWhile { it <= hi + 1e-9 }.toList()

internal fun interpolateDisplayAt(curve: DoubleArray?, freqHz: Double): Double {
    if (curve == null || curve.size != Dsp.DISPLAY_POINTS) return 0.0
    val span = ln(1000.0)
    val index = (ln(freqHz.coerceIn(Dsp.FMIN, Dsp.FMAX) / Dsp.FMIN) / span).coerceIn(0.0, 1.0) * curve.lastIndex
    val left = index.toInt().coerceAtMost(curve.lastIndex - 1)
    val frac = index - left
    return curve[left] + (curve[left + 1] - curve[left]) * frac
}

private val PAD_LEFT = 32.dp
private val PAD_RIGHT = 10.dp
private val PAD_TOP = 18.dp
private val PAD_BOTTOM = 18.dp
private val DAC_CURVE_PAD = 18.dp
private val NODE_RADIUS = 11.dp
private const val NUMBERED_BANDS = 10
private val GRAPH_SHAPE = RoundedCornerShape(Radii.L)
private const val PRECISION_CUTOFF_HZ = 6_000.0

/** Priority-ordered frequency labels; collisions are skipped dynamically so 10K and 20K Hz never touch. */
private val X_CANDIDATES = listOf(
    20.0 to "20",
    50.0 to "50",
    100.0 to "100",
    200.0 to "200",
    500.0 to "500",
    1000.0 to "1K",
    2000.0 to "2K",
    5000.0 to "5K",
    10_000.0 to "10K",
    20_000.0 to "20K Hz",
)
private val X_PRIORITY = intArrayOf(0, 9, 5, 2, 7, 1, 4, 6, 3, 8)
private val LEGACY_LABEL_F = listOf(100.0 to "100", 1000.0 to "1K", 2000.0 to "2K", 5000.0 to "5K", 10_000.0 to "10K")

private const val TEXT_CACHE = 96
private val NODE_NUMBERS = Array(TEXT_CACHE) { "${it + 1}" }
private fun nodeNumber(i: Int): String = NODE_NUMBERS.getOrNull(i) ?: "${i + 1}"

internal fun targetCurveColor(dark: Boolean): Color =
    if (dark) Color(0xFFE8B86B) else Color(0xFFB86B11)

internal fun opraZeroTargetColor(dark: Boolean): Color =
    if (dark) Color(0xFF948A80) else Color(0xFF7C736A)

internal fun originalCurveColor(dark: Boolean): Color =
    if (dark) Color(0xFF5FA8FF) else Color(0xFF1F64B8)

internal fun crampingCurveColor(dark: Boolean): Color =
    if (dark) Color(0xFF4CD9C0) else Color(0xFF0E8A74)

/** Optional axis constraint while dragging a band node on [ResponseGraph]. */
enum class GraphAxisLock {
    FREE,
    FREQ_ONLY,
    GAIN_ONLY,
}

/**
 * Interactive frequency response graph supporting two distinct modes:
 * - Simple (`interactiveNodes = false`): clean curves with no band circles; touching/dragging scrubs a
 *   vertical crosshair inspector reporting frequency, original, and corrected dB values.
 * - Expert (`interactiveNodes = true`): draggable band nodes 1..N (XY/Hz/dB axis lock), pinch-to-Q,
 *   double-tap to 0 dB, long-press to add band, Nyquist 48 kHz overlay, and Delta deviation view.
 */
@Composable
fun ResponseGraph(
    model: AppModel,
    profile: Profile,
    modifier: Modifier = Modifier,
    bypassed: Boolean = false,
    enabled: Boolean = true,
    interactiveNodes: Boolean = true,
    showTargetLine: Boolean = true,
    showCorrectedCurve: Boolean = true,
    deltaView: Boolean = false,
    inspectFreqHz: Double? = null,
    onInspect: (GraphInspectReading?) -> Unit = {},
    onGraphEqEdited: (immediate: Boolean) -> Unit = {},
    /** While the name with ON DAC is held after a simplified send: bands the DAC plays instead of [profile]. */
    dac: List<Band>? = null,
    targetCurve: DoubleArray? = null,
    originalCurve: DoubleArray? = null,
    axisLock: GraphAxisLock = GraphAxisLock.FREE,
    showCramping: Boolean = false,
    crampingRateHz: Double = Dsp.REFERENCE_DAC_FS,
    surfaceLifted: Boolean = true,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val context = LocalContext.current
    val nodePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val curve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val path = remember { Path() }
    val targetPath = remember { Path() }
    val originalPath = remember { Path() }
    val customPath = remember { Path() }
    val diffRibbonPath = remember { Path() }
    val crampingDigitalCurve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val crampingIdealCurve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val crampingDigitalPath = remember { Path() }
    val crampingIdealPath = remember { Path() }
    val crampingRibbonPath = remember { Path() }
    val dacCurve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val dacPath = remember { Path() }
    val inspectCurve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }

    val prof = rememberUpdatedState(profile)
    val protocol = model.protocol
    val caps = protocol.caps
    val shelfForm = protocol.shelfForm
    val capsNow = rememberUpdatedState(caps)
    val targetNow = rememberUpdatedState(targetCurve)
    val origNow = rememberUpdatedState(originalCurve)
    val shelfNow = rememberUpdatedState(shelfForm)
    val axisLockNow = rememberUpdatedState(axisLock)
    val showCrampingNow = rememberUpdatedState(showCramping && !bypassed && interactiveNodes)
    val crampingRateNow = rememberUpdatedState(crampingRateHz)
    val interactiveNow = rememberUpdatedState(interactiveNodes)
    val deltaNow = rememberUpdatedState(deltaView)
    val onInspectNow = rememberUpdatedState(onInspect)
    val onGraphEqEditedNow = rememberUpdatedState(onGraphEqEdited)

    val hasFrOverlay = targetCurve != null || originalCurve != null
    val (gainLo, gainHi) = remember(
        caps, profile.bands, shelfForm, targetCurve, originalCurve,
        showCramping && !bypassed && interactiveNodes, crampingRateHz, deltaView,
    ) {
        PlotMap.rangeForCurves(
            caps, profile.bands, shelfForm, targetCurve, originalCurve,
            showCramping && !bypassed && interactiveNodes, crampingRateHz, deltaView,
        )
    }
    val gridLines = remember(gainLo, gainHi, hasFrOverlay) {
        if (hasFrOverlay) gridDb5(gainLo, gainHi) else gridDb(gainLo, gainHi)
    }
    val gridLabels = remember(gridLines) {
        gridLines.map { g -> g to (if (g > 0) "+${g.toInt()}" else "${g.toInt()}") }
    }
    val selected = model.selectedBand
    val localDensity = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val dark = c.shadowAlpha > 0.5f

    val axisStyle = remember(c.textMute) { Type.graph.copy(fontSize = 10.sp, color = c.textMute) }
    val axisZeroStyle = remember(c.textDim) { Type.graph.copy(fontSize = 10.sp, color = c.textDim) }
    val zoneStyle = remember(c.textMute) { Type.graph.copy(fontSize = 10.sp, color = c.textMute) }
    val precisionTextColor = if (dark) Color(0xD9E8A86C) else Color(0xD9914E0C)
    val precisionStyle = remember(precisionTextColor) { Type.graph.copy(fontSize = 9.5.sp, color = precisionTextColor) }
    val errorStyle = remember(c.text) { Type.graph.copy(color = c.text) }
    val numberStyle = remember { Type.node.copy(fontSize = 10.5.sp) }

    val zoneSub = stringResource(R.string.graph_zone_subbass)
    val zoneBass = stringResource(R.string.graph_zone_bass)
    val zoneMid = stringResource(R.string.graph_zone_mid)
    val zoneTreble = stringResource(R.string.graph_zone_treble)
    val precisionNote = stringResource(R.string.graph_precision_note)

    val zoneLayouts = remember(measurer, zoneStyle, localDensity, layoutDirection, zoneSub, zoneBass, zoneMid, zoneTreble) {
        listOf(
            35.0 to measurer.measure(zoneSub, zoneStyle),
            125.0 to measurer.measure(zoneBass, zoneStyle),
            700.0 to measurer.measure(zoneMid, zoneStyle),
            6300.0 to measurer.measure(zoneTreble, zoneStyle),
        )
    }
    val dbUnitLayout = remember(measurer, axisStyle, localDensity, layoutDirection) {
        measurer.measure("dB", axisStyle)
    }
    val precisionLayout = remember(measurer, precisionStyle, localDensity, layoutDirection, precisionNote) {
        measurer.measure(precisionNote, precisionStyle)
    }
    val freqCandidateLayouts = remember(measurer, axisStyle, localDensity, layoutDirection) {
        X_CANDIDATES.map { (f, s) -> f to measurer.measure(s, axisStyle) }
    }
    val gridLabelLayouts = remember(measurer, axisStyle, axisZeroStyle, gridLabels, localDensity, layoutDirection) {
        gridLabels.map { (g, s) -> g to measurer.measure(s, if (g == 0.0) axisZeroStyle else axisStyle) }
    }
    val nodeNumberLayouts = remember(measurer, numberStyle, localDensity, layoutDirection) {
        Array(NODE_NUMBERS.size) { i -> measurer.measure(NODE_NUMBERS[i], numberStyle) }
    }

    fun buildInspectReading(freqHz: Double): GraphInspectReading {
        val origRef = origNow.value
        val targRef = targetNow.value
        val hasEq = prof.value.bands.isNotEmpty() && runCatching {
            Dsp.responseDb(prof.value.bands, shelfNow.value, Dsp.DISPLAY_GRID, inspectCurve)
        }.isSuccess
        val eqDb = if (hasEq) interpolateDisplayAt(inspectCurve, freqHz) else 0.0
        val targOff = if (deltaNow.value && targRef != null) interpolateDisplayAt(targRef, freqHz) else 0.0
        val origDb = if (origRef != null) interpolateDisplayAt(origRef, freqHz) - targOff else 0.0
        val corrDb = origDb + eqDb
        return GraphInspectReading(
            freqHz = freqHz,
            origDb = origDb,
            correctedDb = corrDb,
            eqDb = eqDb,
            hasOriginal = origRef != null,
        )
    }

    val cardModifier = if (surfaceLifted) modifier.lift(GRAPH_SHAPE).clip(GRAPH_SHAPE).background(c.surface) else modifier
    Canvas(
        cardModifier
            .testTag("graph")
            .systemGestureExclusion()
            .then(if (enabled || !interactiveNodes) Modifier.holdsPager(pagerLock) else Modifier)
            .pointerInput(enabled, interactiveNodes, profile.id, protocol) {
                val padL = PAD_LEFT.toPx()
                val padR = PAD_RIGHT.toPx()
                val padT = PAD_TOP.toPx()
                val padB = PAD_BOTTOM.toPx()
                val hitR = 24.dp.toPx()
                val axisSlop = 1.dp.toPx()
                var lastTapTime = 0L
                var lastTapBand: String? = null
                val nodeGuard = LiftGuard<Pair<Double, Double>>(density, "NODE")
                val pinchGuard = LiftGuard<Double>(density, "PINCH")

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val (lo, hi) = PlotMap.rangeForCurves(
                        capsNow.value, prof.value.bands, shelfNow.value,
                        targetNow.value, origNow.value, showCrampingNow.value, crampingRateNow.value, deltaNow.value,
                    )
                    val map = PlotMap(size.width.toFloat(), size.height.toFloat(), padL, padR, padT, padB, lo, hi)
                    val origRef = origNow.value
                    val targRef = targetNow.value

                    // Simple mode (or disabled edit): pure crosshair scrubber, never modifies bands!
                    if (!interactiveNow.value || !enabled) {
                        onInspectNow.value(buildInspectReading(map.f(down.position.x)))
                        while (true) {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { it.consume() }
                            val pressed = ev.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            onInspectNow.value(buildInspectReading(map.f(pressed[0].position.x)))
                        }
                        return@awaitEachGesture
                    }

                    // Expert mode: draggable band nodes + pinch Q + empty-space inspector / long-press add band
                    val freqScale = Param.FREQ.scaleFor(caps)!!
                    val held = prof.value
                    val bands0 = held.bands
                    fun Profile.liveBand(i: Int): Band? {
                        val original = bands0.getOrNull(i) ?: return null
                        return bands.getOrNull(i)?.takeIf { it.id == original.id && it.type == original.type }
                    }
                    fun baseAt(fHz: Double): Double {
                        val tOff = if (deltaNow.value && targRef != null) interpolateDisplayAt(targRef, fHz) else 0.0
                        return interpolateDisplayAt(origRef, fHz) - tOff
                    }
                    val selectedAtDown = model.selectedBand
                    fun distance(i: Int): Float {
                        val band = bands0[i]
                        val y = if (bands0.size > NUMBERED_BANDS && i != selectedAtDown) map.curveY(band, curve)
                        else map.y(baseAt(band.freqHz) + band.gainDb)
                        return hypot(map.x(band.freqHz) - down.position.x, y - down.position.y)
                    }
                    val hit = bands0.indices.minByOrNull { distance(it) }?.takeIf { distance(it) <= hitR }
                    val slop = viewConfiguration.touchSlop
                    val longMs = viewConfiguration.longPressTimeoutMillis
                    val t0 = down.uptimeMillis
                    var mode = 0 // 0 = undecided, 1 = node drag, 2 = pinch, 3 = empty-space inspect / long-press done
                    var grab = Offset.Zero
                    var dragStart = Offset.Zero
                    var movedF = false
                    var movedG = false
                    var pinchD0 = 0f
                    var pinchQ0 = 1.0
                    var total = Offset.Zero
                    var lastUptime = t0
                    var pinching = false
                    var pinchIndex = selectedAtDown
                    lateinit var qScale: Scale
                    lateinit var qFeel: QFeel
                    var pinchSpeed = 0f
                    var pinchD = 0f
                    val hitBand = hit?.let { bands0.getOrNull(it) }
                    val gScale = Param.GAIN.scaleFor(caps, hitBand?.type)!!
                    val gainStep = if (hitBand?.type == FilterType.HIGH_SHELF) protocol.highShelfStepDb else null
                    val nodeFeel = NodeFeel(haptics, freqScale, gScale, lo, hi, size.width.toFloat(), density)
                    if (hitBand != null) {
                        onInspectNow.value(null)
                        nodeGuard.start(t0, down.position, hitBand.freqHz to hitBand.gainDb)
                    }
                    fun moveNode(f: Double, g: Double) {
                        val i = hit ?: return
                        model.update(held.id) { p ->
                            val b = p.liveBand(i)
                            if (model.effectiveProfile?.id != held.id || b == null) p else {
                                val next = b.copy(freqHz = if (movedF) f else b.freqHz, gainDb = if (movedG) g else b.gainDb)
                                p.copy(
                                    bands = p.bands.toMutableList().also { it[i] = next },
                                    toneTilt = null,
                                    toneBaseBands = null,
                                )
                            }
                        }
                        onGraphEqEditedNow.value(false)
                    }
                    while (true) {
                        val waitLong = mode == 0 && hit == null
                        val ev = if (waitLong) {
                            val left = longMs - (lastUptime - t0)
                            withTimeoutOrNull(left.coerceAtLeast(1)) { awaitPointerEvent() }
                        } else {
                            awaitPointerEvent()
                        }
                        val p = model.effectiveProfile ?: break
                        if (p.id != held.id || model.protocol != protocol) break
                        val node = if (hit == null) null else p.liveBand(hit) ?: break
                        if (ev == null) {
                            mode = 3
                            onInspectNow.value(null)
                            if (p.bands.size >= model.maxBands) haptics.reject()
                            else {
                                haptics.longPress()
                                val fAdd = map.f(down.position.x)
                                model.addBand(fAdd, (map.g(down.position.y) - baseAt(fAdd)).coerceIn(capsNow.value.gainMinDb, capsNow.value.gainMaxDb))
                                onGraphEqEditedNow.value(true)
                            }
                            continue
                        }
                        ev.changes.forEach { it.consume() }
                        lastUptime = ev.changes.first().uptimeMillis
                        val pressed = ev.changes.filter { it.pressed }
                        val pinchBand = if (pinching || pressed.size >= 2) {
                            if (model.selectedBand != pinchIndex) break
                            p.liveBand(pinchIndex) ?: break
                        } else null
                        if (pinching && pinchBand != null && pressed.size < 2) {
                            pinching = false
                            pinchGuard.release(lastUptime)?.let { q ->
                                model.transformBandIfCurrent(held.id, pinchIndex, pinchBand.id) { it.copy(q = q) }
                                onGraphEqEditedNow.value(false)
                            }
                        }
                        if (pressed.isEmpty()) {
                            if (mode == 1) nodeGuard.release(lastUptime)?.let { (f, g) -> moveNode(f, g) }
                            if (mode == 0 && hit != null && node != null) {
                                val now = ev.changes.first().uptimeMillis
                                if (lastTapBand == node.id && now - lastTapTime < viewConfiguration.doubleTapTimeoutMillis) {
                                    haptics.centre()
                                    model.transformBandIfCurrent(held.id, hit, node.id) { it.copy(gainDb = 0.0) }
                                    onGraphEqEditedNow.value(true)
                                    lastTapBand = null
                                } else {
                                    haptics.tap()
                                    model.selectBand(hit)
                                    lastTapTime = now
                                    lastTapBand = node.id
                                }
                            } else if (mode == 0 && hit == null) {
                                onInspectNow.value(buildInspectReading(map.f(down.position.x)))
                            }
                            break
                        }
                        if (pressed.size >= 2 && pinchBand != null) {
                            val d = (pressed[0].position - pressed[1].position).getDistance()
                            if (!pinching) {
                                mode = 2
                                pinching = true
                                onInspectNow.value(null)
                                pinchD0 = d.coerceAtLeast(1f)
                                qScale = Param.Q.scaleFor(caps, pinchBand.type)!!
                                pinchQ0 = pinchBand.q.coerceIn(qScale.min, qScale.max)
                                qFeel = QFeel(haptics, qScale)
                                qFeel.start(pinchQ0)
                                pinchSpeed = 0f
                                pinchD = d
                                pinchGuard.start(lastUptime, Offset(d, 0f), pinchQ0)
                            } else {
                                val rawQ = pinchQ0 * pinchD0 / d.coerceAtLeast(1f)
                                val q = qScale.quantize(rawQ)
                                if (q != pinchBand.q) {
                                    model.transformBandIfCurrent(held.id, pinchIndex, pinchBand.id) { it.copy(q = q) }
                                    onGraphEqEditedNow.value(false)
                                }
                                pinchGuard.move(lastUptime, Offset(d, 0f), q)
                                pinchSpeed = 0.6f * pinchSpeed + 0.4f * (abs(d - pinchD) / density / (lastUptime - ev.changes.first().previousUptimeMillis).coerceAtLeast(1L))
                                pinchD = d
                                if (qScale.min != qScale.max && !pinchGuard.settling(lastUptime)) qFeel.move(q, rawQ < qScale.min || rawQ > qScale.max, pinchSpeed.coerceAtMost(1f))
                            }
                            continue
                        }
                        val ch = pressed[0]
                        when (mode) {
                            0 -> {
                                total += ch.positionChangeIgnoreConsumed()
                                if (total.getDistance() > slop) {
                                    if (hit != null && node != null) {
                                        mode = 1
                                        model.selectBand(hit)
                                        pinchIndex = hit
                                        dragStart = ch.position
                                        grab = Offset(map.x(node.freqHz), map.y(baseAt(node.freqHz) + node.gainDb)) - dragStart
                                        nodeGuard.move(ch.uptimeMillis, ch.position, node.freqHz to node.gainDb)
                                        nodeFeel.start(node.freqHz, node.gainDb)
                                        haptics.grab()
                                    } else {
                                        mode = 3
                                        onInspectNow.value(buildInspectReading(map.f(ch.position.x)))
                                    }
                                }
                            }
                            1 -> {
                                val b = node ?: break
                                val lock = axisLockNow.value
                                val allowF = lock != GraphAxisLock.GAIN_ONLY
                                val allowG = lock != GraphAxisLock.FREQ_ONLY && !b.type.isPass
                                movedF = allowF && (movedF || abs(ch.position.x - dragStart.x) > axisSlop)
                                movedG = allowG && (movedG || abs(ch.position.y - dragStart.y) > axisSlop)
                                val pos = ch.position + grab
                                val rawF = map.f(pos.x)
                                val f = if (movedF) freqScale.quantize(rawF) else b.freqHz
                                val rawG = map.g(pos.y) - baseAt(f)
                                val g = if (movedG) gScale.quantize(rawG).onGainGrid(gainStep) else b.gainDb
                                if (f != b.freqHz || g != b.gainDb) moveNode(f, g)
                                nodeGuard.move(ch.uptimeMillis, ch.position, f to g)
                                val fx = (pos.x - padL) / (size.width - padL - padR).coerceAtLeast(1f)
                                val gy = (pos.y - padT) / (size.height - padT - padB).coerceAtLeast(1f)
                                val delta = ch.positionChangeIgnoreConsumed()
                                val movePx = when {
                                    !allowG -> abs(delta.x)
                                    !allowF -> abs(delta.y)
                                    else -> delta.getDistance()
                                }
                                nodeFeel.step(
                                    f, g,
                                    pushedF = movedF && (fx < 0f || fx > 1f || rawF < freqScale.min || rawF > freqScale.max),
                                    pushedG = movedG && (gy < 0f || gy > 1f || rawG < gScale.min - 1e-9 || rawG > gScale.max + 1e-9),
                                    movePx = movePx,
                                    dtMs = ch.uptimeMillis - ch.previousUptimeMillis,
                                    silent = nodeGuard.settling(ch.uptimeMillis),
                                )
                            }
                            3 -> {
                                onInspectNow.value(buildInspectReading(map.f(ch.position.x)))
                            }
                        }
                    }
                }
            },
    ) {
        val padL = PAD_LEFT.toPx()
        val padR = PAD_RIGHT.toPx()
        val padT = PAD_TOP.toPx()
        val padB = PAD_BOTTOM.toPx()
        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
        val plotH = (size.height - padT - padB).coerceAtLeast(1f)
        val px1 = 1.dp.toPx()
        val px15 = 1.5.dp.toPx()
        val px2 = 2.dp.toPx()
        val px25 = 2.5.dp.toPx()
        val px4 = 4.dp.toPx()
        val map = PlotMap(size.width, size.height, padL, padR, padT, padB, gainLo, gainHi)

        // 1. Subtle high-frequency uncertainty zone (~6k+ lower precision)
        val x6k = map.x(PRECISION_CUTOFF_HZ)
        val precFill = c.accent.copy(alpha = if (dark) 0.075f else 0.065f)
        drawRect(
            color = precFill,
            topLeft = Offset(x6k, padT),
            size = Size((padL + plotW - x6k).coerceAtLeast(0f), plotH),
        )

        // 2. Grid lines strictly inside the plot box
        for (f in GRID_F) {
            val x = map.x(f)
            drawLine(c.grid, Offset(x, padT), Offset(x, padT + plotH), px1)
        }
        for (g in gridLines) {
            val y = map.y(g)
            drawLine(if (g == 0.0) c.track else c.grid, Offset(padL, y), Offset(padL + plotW, y), if (g == 0.0) px15 else px1)
        }

        // 6 kHz vertical dotted marker + caption inside bottom-right of plot
        drawLine(
            color = c.accent.copy(alpha = if (dark) 0.42f else 0.38f),
            start = Offset(x6k, padT),
            end = Offset(x6k, padT + plotH),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f),
        )
        drawText(
            precisionLayout,
            topLeft = Offset(
                (padL + plotW - precisionLayout.size.width - 5.dp.toPx()).coerceAtLeast(padL + 4f),
                padT + plotH - precisionLayout.size.height - 4.dp.toPx(),
            ),
        )

        // 3. Top frequency zone headers (Sub-bass · Bass · Mids · Treble) with collision guard
        val topHeaderY = (padT - zoneLayouts[0].second.size.height) / 2f
        val zoneGapPx = 6.dp.toPx()
        var lastZoneRight = Float.NEGATIVE_INFINITY
        for ((f, layout) in zoneLayouts) {
            val lx = (map.x(f) - layout.size.width / 2f).coerceIn(padL, padL + plotW - layout.size.width)
            if (lx >= lastZoneRight + zoneGapPx) {
                drawText(layout, topLeft = Offset(lx, topHeaderY))
                lastZoneRight = lx + layout.size.width
            }
        }

        // 4. Dedicated left Y-axis column (dB unit + collision-free labels never overlap curves or each other)
        val yRightEdge = padL - 5.dp.toPx()
        drawText(dbUnitLayout, topLeft = Offset((yRightEdge - dbUnitLayout.size.width).coerceAtLeast(0f), topHeaderY))
        val minYGapPx = 13.dp.toPx()
        val yOrder = gridLabelLayouts.indices.sortedBy { idx ->
            val g = gridLabelLayouts[idx].first
            when {
                g == 0.0 -> 0
                idx == 0 || idx == gridLabelLayouts.lastIndex -> 1
                else -> 2
            }
        }
        val placedY = ArrayList<Pair<Float, Float>>(gridLabelLayouts.size)
        for (idx in yOrder) {
            val (g, layout) = gridLabelLayouts[idx]
            val ly = (map.y(g) - layout.size.height / 2f).coerceIn(padT - 2f, padT + plotH - layout.size.height + 2f)
            val bot = ly + layout.size.height
            val collides = placedY.any { (t, b) -> ly < b + (minYGapPx - layout.size.height).coerceAtLeast(2f) && bot + (minYGapPx - layout.size.height).coerceAtLeast(2f) > t }
            if (!collides) {
                drawText(layout, topLeft = Offset((yRightEdge - layout.size.width).coerceAtLeast(0f), ly))
                placedY.add(ly to bot)
            }
        }

        // 5. Collision-free X-axis labels on a single bottom line (20..20K Hz)
        val xLabelY = padT + plotH + 3.dp.toPx()
        val minGapPx = 7.dp.toPx()
        val placedBoxes = ArrayList<Pair<Float, Float>>(X_CANDIDATES.size)
        for (idx in X_PRIORITY) {
            val (f, layout) = freqCandidateLayouts[idx]
            val cx = map.x(f)
            val tw = layout.size.width.toFloat()
            val left = when {
                f <= Dsp.FMIN -> cx
                f >= Dsp.FMAX -> cx - tw
                else -> cx - tw / 2f
            }
            val right = left + tw
            val collides = placedBoxes.any { (l, r) -> !(right + minGapPx < l || left - minGapPx > r) }
            if (!collides) {
                placedBoxes.add(left to right)
                drawText(layout, topLeft = Offset(left.coerceIn(0f, (size.width - tw).coerceAtLeast(0f)), xLabelY))
            }
        }

        // 6. Clipped curves & nodes inside the plot box
        val bands: List<Band> = profile.bands
        val hasEq = bands.isNotEmpty()
        val preview = dac != null && dac.isNotEmpty() && runCatching { Dsp.responseDb(dac, shelfForm, Dsp.DISPLAY_GRID, dacCurve) }.isSuccess
        val ghostAlpha = if (bypassed || preview) 0.24f else 1f
        val curveStroke = Stroke(px25, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
        val refStroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect)
        val freqs = Dsp.DISPLAY_GRID.freqs

        val target = targetCurve?.takeIf { it.size == Dsp.DISPLAY_POINTS }
        val original = originalCurve?.takeIf { it.size == Dsp.DISPLAY_POINTS }
        val originalColor = originalCurveColor(dark)
        val targetColor = if (target != null) targetCurveColor(dark) else opraZeroTargetColor(dark)
        val response = if (hasEq) runCatching { Dsp.responseDb(bands, shelfForm, Dsp.DISPLAY_GRID, curve) } else Result.failure(IllegalStateException())

        fun targetAt(i: Int): Double = if (deltaView || target == null) 0.0 else target[i]
        fun origAt(i: Int): Double {
            if (original == null) return 0.0
            val off = if (deltaView && target != null) target[i] else 0.0
            return original[i] - off
        }

        clipRect(left = padL, top = padT, right = padL + plotW, bottom = padT + plotH) {
            // Subtle accent diff ribbon between Target and Corrected
            if (hasEq && showTargetLine && showCorrectedCurve && response.isSuccess && !bypassed && !preview) {
                diffRibbonPath.reset()
                for (i in freqs.indices) {
                    val x = map.x(freqs[i])
                    val ty = map.y(targetAt(i))
                    if (i == 0) diffRibbonPath.moveTo(x, ty) else diffRibbonPath.lineTo(x, ty)
                }
                for (i in freqs.indices.reversed()) {
                    val x = map.x(freqs[i])
                    val cy = map.y(origAt(i) + curve[i])
                    diffRibbonPath.lineTo(x, cy)
                }
                diffRibbonPath.close()
                drawPath(diffRibbonPath, c.accent.copy(alpha = if (dark) 0.08f else 0.09f))
            }

            // Target curve (OPRA 0 dB neutral dashed, or A->B simulation amber dashed)
            if (showTargetLine) {
                targetPath.reset()
                for (i in freqs.indices) {
                    val x = map.x(freqs[i])
                    val y = map.y(targetAt(i))
                    if (i == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
                }
                drawPath(targetPath, targetColor, style = refStroke)
            }

            // Original (-EQ) curve (blue dashed; solid on A/B bypass)
            if (original != null) {
                originalPath.reset()
                for (i in freqs.indices) {
                    val x = map.x(freqs[i])
                    val y = map.y(origAt(i))
                    if (i == 0) originalPath.moveTo(x, y) else originalPath.lineTo(x, y)
                }
                drawPath(originalPath, originalColor, style = if (bypassed) curveStroke else refStroke)
            }

            // Corrected curve (Orange accent solid!)
            path.reset()
            if (hasEq && response.isSuccess) {
                if (showCorrectedCurve) {
                    customPath.reset()
                    for (i in freqs.indices) {
                        val x = map.x(freqs[i])
                        val y = map.y(origAt(i) + curve[i])
                        if (i == 0) customPath.moveTo(x, y) else customPath.lineTo(x, y)
                    }
                    drawPath(customPath, c.accent.copy(alpha = ghostAlpha), style = curveStroke)
                }

                // Nyquist 48 kHz vs 384 kHz overlay (Expert only)
                if (showCramping && !bypassed && interactiveNodes) {
                    val digitalOk = runCatching { Dsp.responseDbAtRate(bands, shelfForm, crampingRateHz, crampingDigitalCurve) }.isSuccess
                    val idealOk = runCatching { Dsp.responseDbAtRate(bands, shelfForm, Dsp.OVERSAMPLED_FS, crampingIdealCurve) }.isSuccess
                    if (digitalOk && idealOk) {
                        val crampColor = crampingCurveColor(dark)
                        crampingDigitalPath.reset()
                        crampingIdealPath.reset()
                        crampingRibbonPath.reset()
                        for (i in crampingDigitalCurve.indices) {
                            val x = map.x(freqs[i])
                            val base = origAt(i)
                            val dy = map.y(base + crampingDigitalCurve[i])
                            val iy = map.y(base + crampingIdealCurve[i])
                            if (i == 0) {
                                crampingDigitalPath.moveTo(x, dy)
                                crampingIdealPath.moveTo(x, iy)
                                crampingRibbonPath.moveTo(x, iy)
                            } else {
                                crampingDigitalPath.lineTo(x, dy)
                                crampingIdealPath.lineTo(x, iy)
                                crampingRibbonPath.lineTo(x, iy)
                            }
                        }
                        for (i in crampingDigitalCurve.indices.reversed()) {
                            crampingRibbonPath.lineTo(map.x(freqs[i]), map.y(origAt(i) + crampingDigitalCurve[i]))
                        }
                        crampingRibbonPath.close()
                        drawPath(crampingRibbonPath, crampColor.copy(alpha = if (dark) 0.22f else 0.18f))
                        drawPath(crampingIdealPath, crampColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect))
                        drawPath(crampingDigitalPath, c.accent, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            } else if (hasEq) {
                curve[0] = Double.NaN
                val reasons = DeviceFit.blockIssues(model.protocol, profile).ifEmpty { listOfNotNull(response.exceptionOrNull()?.message) }
                drawText(measurer, UiText.Core(model.protocol.invalidEqHeadline(profile, reasons)).resolve(context), Offset(padL + px4, padT + px4), errorStyle)
            } else {
                curve[0] = Double.NaN
            }

            // Simplified DAC curve preview (while holding ON DAC title)
            if (preview) {
                dacPath.reset()
                for (i in dacCurve.indices) {
                    val x = map.x(freqs[i])
                    val y = map.y(origAt(i) + dacCurve[i])
                    if (i == 0) dacPath.moveTo(x, y) else dacPath.lineTo(x, y)
                }
                drawPath(dacPath, c.text, style = curveStroke)
            }

            // Live crosshair inspector line + highlighted points
            if (inspectFreqHz != null) {
                val cx = map.x(inspectFreqHz)
                drawLine(
                    color = c.textDim,
                    start = Offset(cx, padT),
                    end = Offset(cx, padT + plotH),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f),
                )
                val targOff = if (deltaView && target != null) interpolateDisplayAt(target, inspectFreqHz) else 0.0
                val origAtF = if (original != null) interpolateDisplayAt(original, inspectFreqHz) - targOff else 0.0
                if (original != null) {
                    val yo = map.y(origAtF)
                    drawCircle(c.surface, 6.dp.toPx(), Offset(cx, yo))
                    drawCircle(originalColor, 4.5.dp.toPx(), Offset(cx, yo))
                }
                if (hasEq && response.isSuccess && showCorrectedCurve) {
                    val yc = map.y(origAtF + interpolateDisplayAt(curve, inspectFreqHz))
                    drawCircle(c.surface, 6.8.dp.toPx(), Offset(cx, yc))
                    drawCircle(c.accent, 5.dp.toPx(), Offset(cx, yc))
                }
            }

            // Draggable numbered band nodes (EXPERT MODE ONLY)
            if (interactiveNodes && hasEq) {
                val r = NODE_RADIUS.toPx()
                val dots = bands.size > NUMBERED_BANDS
                if (dots) {
                    val dotActive = c.fill.copy(alpha = ghostAlpha)
                    val dotInactive = c.textMute.copy(alpha = ghostAlpha)
                    val dotR = r / 4f
                    for (i in bands.indices) {
                        if (i != selected) {
                            val b = bands[i]
                            val targOff = if (deltaView && target != null) interpolateDisplayAt(target, b.freqHz) else 0.0
                            val origAtF = if (original != null) interpolateDisplayAt(original, b.freqHz) - targOff else 0.0
                            val dy = if (original != null && curve[0].isFinite()) map.y(origAtF + interpolateDisplayAt(curve, b.freqHz)) else map.curveY(b, curve)
                            drawCircle(if (b.enabled) dotActive else dotInactive, dotR, Offset(map.x(b.freqHz), dy))
                        }
                    }
                }
                val shadowA = 0.5f * c.shadowAlpha * ghostAlpha
                val selectedFill = c.accent.copy(alpha = ghostAlpha)
                val normalFill = c.fill.copy(alpha = ghostAlpha)
                val selectedFillArgb = selectedFill.toArgb()
                val normalFillArgb = normalFill.toArgb()
                val disabledSurface = c.surface.copy(alpha = ghostAlpha)
                val disabledStroke = Stroke(px2)
                val disabledRadius = r - px1
                val selectedText = c.onAccent.copy(alpha = ghostAlpha)
                val normalText = c.bg.copy(alpha = ghostAlpha)
                val shadowArgb = c.shadow.copy(alpha = shadowA).toArgb()
                nodePaint.setShadowLayer(px4, 0f, px15, shadowArgb)
                for (i in bands.indices) {
                    if (dots && i != selected) continue
                    val b = bands[i]
                    val ox = map.x(b.freqHz)
                    val targOff = if (deltaView && target != null) interpolateDisplayAt(target, b.freqHz) else 0.0
                    val origAtF = if (original != null) interpolateDisplayAt(original, b.freqHz) - targOff else 0.0
                    val oy = map.y(origAtF + b.gainDb)
                    val sel = i == selected
                    if (b.enabled) {
                        nodePaint.color = if (sel) selectedFillArgb else normalFillArgb
                        drawIntoCanvas { it.nativeCanvas.drawCircle(ox, oy, r, nodePaint) }
                    } else {
                        val center = Offset(ox, oy)
                        drawCircle(disabledSurface, r, center)
                        drawCircle(if (sel) selectedFill else normalFill, disabledRadius, center, style = disabledStroke)
                    }
                    val t = nodeNumberLayouts.getOrNull(i) ?: measurer.measure(nodeNumber(i), numberStyle)
                    val textColor = when {
                        !b.enabled -> if (sel) selectedFill else normalFill
                        sel -> selectedText
                        else -> normalText
                    }
                    drawText(t, color = textColor, topLeft = Offset(ox - t.size.width / 2f, oy - t.size.height / 2f))
                }
            }
            if (bypassed && original == null) {
                drawLine(c.accent, Offset(padL, map.y(0.0)), Offset(padL + plotW, map.y(0.0)), px25, cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * The curve a DAC holds, read only (the ADD sheet and Profile Detail pane): frequency grid + curve, no gestures.
 */
@Composable
fun DacCurve(bands: List<Band>, modifier: Modifier = Modifier) {
    val c = pal
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val curve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val path = remember { Path() }
    fun displayGain(b: Band) = if (abs(b.gainDb) <= GRID_LIMIT_DB) b.gainDb else 0.0
    val lo = minOf(-12.0, (bands.minOfOrNull(::displayGain) ?: 0.0).let { floor(it / 6) * 6 })
    val hi = maxOf(12.0, (bands.maxOfOrNull(::displayGain) ?: 0.0).let { ceil(it / 6) * 6 })
    val gridLines = remember(lo, hi) { gridDb(lo, hi) }
    val gridLabels = remember(gridLines) { gridLines.filter { it != 0.0 }.map { g -> g to (if (g > 0) "+${g.toInt()}" else "${g.toInt()}") } }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val labelStyle = remember(c.textMute) { Type.graph.copy(color = c.textMute) }
    val freqLabelLayouts = remember(measurer, labelStyle, density, layoutDirection) {
        LEGACY_LABEL_F.map { (f, s) -> f to measurer.measure(s, labelStyle) }
    }
    val gridLabelLayouts = remember(measurer, labelStyle, gridLabels, density, layoutDirection) {
        gridLabels.map { (g, s) -> g to measurer.measure(s, labelStyle) }
    }
    Canvas(modifier.testTag("add_curve")) {
        val pad = DAC_CURVE_PAD.toPx()
        val px1 = 1.dp.toPx()
        val px15 = 1.5.dp.toPx()
        val px25 = 2.5.dp.toPx()
        val px4 = 4.dp.toPx()
        val map = PlotMap(size.width, size.height, pad, lo, hi)
        for (f in GRID_F) {
            val x = map.x(f)
            drawLine(c.grid, Offset(x, 0f), Offset(x, size.height), px1)
        }
        for (g in gridLines) {
            val y = map.y(g)
            drawLine(if (g == 0.0) c.track else c.grid, Offset(0f, y), Offset(size.width, y), if (g == 0.0) px15 else px1)
        }
        val freqLabelY = size.height - pad + 1.dp.toPx()
        for ((f, layout) in freqLabelLayouts) drawText(layout, topLeft = Offset(map.x(f) + px4, freqLabelY))
        val gridLabelX = pad + px4
        val gridLabelDy = 2.dp.toPx()
        for ((g, layout) in gridLabelLayouts) drawText(layout, topLeft = Offset(gridLabelX, map.y(g) + gridLabelDy))
        val response = runCatching { Dsp.responseDb(bands, ShelfForm.SLOPE, Dsp.DISPLAY_GRID, curve) }
        if (response.isSuccess) {
            path.reset()
            val freqs = Dsp.DISPLAY_GRID.freqs
            for (i in curve.indices) {
                val x = map.x(freqs[i]); val y = map.y(curve[i])
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, c.accent, style = Stroke(px25, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
