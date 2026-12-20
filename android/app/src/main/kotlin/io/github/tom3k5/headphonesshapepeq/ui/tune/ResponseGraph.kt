package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceFit
import io.github.tom3k5.headphonesshapepeq.core.DeviceCapabilities
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.isPass
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.kit.GRID_F
import io.github.tom3k5.headphonesshapepeq.ui.kit.GRID_LIMIT_DB
import io.github.tom3k5.headphonesshapepeq.ui.kit.LiftGuard
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.kit.NodeFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.QFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.Scale
import io.github.tom3k5.headphonesshapepeq.ui.kit.gridDb
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln

/**
 * Plot mapping: log frequency 20 Hz - 20 kHz across, [gainLo]..[gainHi] dB down (-12..+12 unless the DAC's own gain range is wider: the K13 R2R takes -24..+12), inside [PAD] on every side
 * (so the nodes at the edges stay whole). tools/ scripts use the same numbers to find nodes (-12..+12 DACs).
 */
class PlotMap(private val w: Float, private val h: Float, private val pad: Float, private val gainLo: Double = -12.0, private val gainHi: Double = 12.0) {
    private val span = ln(1000.0)
    private val gainSpan = gainHi - gainLo
    fun x(f: Double): Float = (pad + (w - 2 * pad) * ln(f.coerceAtLeast(Dsp.FMIN) / Dsp.FMIN) / span).toFloat()
    fun y(g: Double): Float = (pad + (h - 2 * pad) * (gainHi - g.coerceIn(gainLo, gainHi)) / gainSpan).toFloat()
    // Interpolate the same clipped line segment the graph draws on its log-spaced frequency grid.
    fun curveY(band: Band, curve: DoubleArray): Float {
        if (!curve[0].isFinite()) return y(band.gainDb)
        val index = (ln(band.freqHz / Dsp.FMIN) / span).coerceIn(0.0, 1.0) * curve.lastIndex
        val left = index.toInt().coerceAtMost(curve.lastIndex - 1)
        val start = y(curve[left])
        return start + (y(curve[left + 1]) - start) * (index - left).toFloat()
    }

    fun f(x: Float): Double = 20.0 * exp(((x - pad) / (w - 2 * pad)).coerceIn(0f, 1f) * span)
    fun g(y: Float): Double = gainHi - gainSpan * ((y - pad) / (h - 2 * pad)).coerceIn(0f, 1f)

    companion object {
        /** The plot's gain range for a DAC: its own bounds, never narrower than -12..+12 (or -18..+18 when FR Target/Original overlays are active). */
        fun range(caps: DeviceCapabilities, frOverlay: Boolean = false): Pair<Double, Double> =
            if (frOverlay) minOf(-18.0, caps.gainMinDb) to maxOf(18.0, caps.gainMaxDb)
            else minOf(-12.0, caps.gainMinDb) to maxOf(12.0, caps.gainMaxDb)

        /**
         * Vertically centers the plot around visible FR curves ([targetCurve], [originalCurve], and [bands]) with an
         * asymmetric dB window when FR overlays are shown, falling back to [range] otherwise.
         */
        fun rangeForCurves(
            caps: DeviceCapabilities,
            bands: List<Band>,
            shelfForm: io.github.tom3k5.headphonesshapepeq.core.ShelfForm,
            targetCurve: DoubleArray?,
            originalCurve: DoubleArray?,
            showCramping: Boolean = false,
            crampingRateHz: Double = Dsp.REFERENCE_DAC_FS,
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
                        if (v < lo) lo = kotlin.math.floor(v / 6.0) * 6.0
                        if (v > hi) hi = kotlin.math.ceil(v / 6.0) * 6.0
                    }
                }
                if (crampIdeal != null) {
                    for (v in crampIdeal) if (v.isFinite()) {
                        if (v < lo) lo = kotlin.math.floor(v / 6.0) * 6.0
                        if (v > hi) hi = kotlin.math.ceil(v / 6.0) * 6.0
                    }
                }
                return lo to hi
            }
            val tmp = DoubleArray(Dsp.DISPLAY_POINTS)
            val ok = runCatching { Dsp.responseDb(bands, shelfForm, Dsp.DISPLAY_GRID, tmp) }.isSuccess
            var minDb = Double.POSITIVE_INFINITY
            var maxDb = Double.NEGATIVE_INFINITY
            if (targetCurve != null && targetCurve.size == Dsp.DISPLAY_POINTS) {
                for (v in targetCurve) if (v.isFinite()) {
                    if (v < minDb) minDb = v
                    if (v > maxDb) maxDb = v
                }
            }
            if (originalCurve != null && originalCurve.size == Dsp.DISPLAY_POINTS) {
                for (i in originalCurve.indices) {
                    val o = originalCurve[i]
                    if (o.isFinite()) {
                        if (o < minDb) minDb = o
                        if (o > maxDb) maxDb = o
                        if (ok && tmp[i].isFinite()) {
                            val c = o + tmp[i]
                            if (c < minDb) minDb = c
                            if (c > maxDb) maxDb = c
                        }
                        if (crampDigital != null && crampDigital[i].isFinite()) {
                            val c = o + crampDigital[i]
                            if (c < minDb) minDb = c
                            if (c > maxDb) maxDb = c
                        }
                        if (crampIdeal != null && crampIdeal[i].isFinite()) {
                            val c = o + crampIdeal[i]
                            if (c < minDb) minDb = c
                            if (c > maxDb) maxDb = c
                        }
                    }
                }
            } else {
                if (ok) {
                    for (v in tmp) if (v.isFinite()) {
                        if (v < minDb) minDb = v
                        if (v > maxDb) maxDb = v
                    }
                }
                if (crampDigital != null) {
                    for (v in crampDigital) if (v.isFinite()) {
                        if (v < minDb) minDb = v
                        if (v > maxDb) maxDb = v
                    }
                }
                if (crampIdeal != null) {
                    for (v in crampIdeal) if (v.isFinite()) {
                        if (v < minDb) minDb = v
                        if (v > maxDb) maxDb = v
                    }
                }
            }
            if (!minDb.isFinite() || !maxDb.isFinite() || maxDb < minDb) return range(caps, true)
            val center = (minDb + maxDb) / 2.0
            val span = maxOf(20.0, (maxDb - minDb) * 1.14)
            return (center - span / 2.0) to (center + span / 2.0)
        }
    }
}

private fun gridDb5(lo: Double, hi: Double): List<Double> =
    generateSequence(kotlin.math.ceil(lo / 5.0) * 5.0) { it + 5.0 }.takeWhile { it <= hi + 1e-9 }.toList()

private fun interpolateDisplayAt(curve: DoubleArray?, freqHz: Double): Double {
    if (curve == null || curve.size != Dsp.DISPLAY_POINTS) return 0.0
    val span = ln(1000.0)
    val index = (ln(freqHz.coerceIn(Dsp.FMIN, Dsp.FMAX) / Dsp.FMIN) / span).coerceIn(0.0, 1.0) * curve.lastIndex
    val left = index.toInt().coerceAtMost(curve.lastIndex - 1)
    val frac = index - left
    return curve[left] + (curve[left + 1] - curve[left]) * frac
}

private val PAD = 18.dp
private val NODE_RADIUS = 12.dp
private const val NUMBERED_BANDS = 10
private val GRAPH_SHAPE = RoundedCornerShape(Radii.L)
/**
 * Frequency labels. 2K and 5K between 1K and 10K (u/dla8 on Reddit, 15.11.2026: "it feels so cramped"; owner's pick 25.11.2026 of three: 1.8.0's 100 / 1K /
 * 10K, + 2K and 5K, + 2K / 4K / 6K): they sit on grid lines that are already there, so the node and slider haptics tick on them.
 */
private val LABEL_F = listOf(100.0 to "100", 1000.0 to "1K", 2000.0 to "2K", 5000.0 to "5K", 10_000.0 to "10K")
/** Texts the graph keeps laid out between frames: the axis labels (3 + one per 6 dB line) and the node numbers of the largest profile, with room to spare. */
private const val TEXT_CACHE = 64
private val NODE_NUMBERS = Array(TEXT_CACHE) { "${it + 1}" }
private fun nodeNumber(i: Int): String = NODE_NUMBERS.getOrNull(i) ?: "${i + 1}"

/**
 * The response graph of the current profile. Every gesture that starts inside it belongs to it (the pager
 * never gets it): drag a node = frequency / gain, tap = select, double-tap = 0 dB, long-press on an empty
 * spot = new PEAK band, pinch = Q of the selected band. Lifting the finger off a node or out of a pinch keeps
 * the value it rested on ([LiftGuard]). Haptics (maintainer 14.11.2026, haptics design): the node drag feels [NodeFeel] (round 2), the pinch [QFeel]
 * (round 4), without a grab click; the double tap to 0 dB is a click, like GAIN's zero.
 */
internal fun targetCurveColor(dark: Boolean): Color =
    if (dark) Color(0xFFE8B86B) else Color(0xFFB86B11)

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

@Composable
fun ResponseGraph(
    model: AppModel,
    profile: Profile,
    modifier: Modifier = Modifier,
    bypassed: Boolean = false,
    enabled: Boolean = true,
    /** While the name with ON DAC is held after a simplified send: the bands the DAC plays instead of [profile] (EQ simplified preview), its curve in the accent over the profile ghosted. */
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
    // Every frame of a drag draws the same texts (the axis labels and a number per node): the cache must hold them all, or each one is laid out again
    // on every frame (the default of 8 entries is fewer than a 2-band profile needs).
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
    val prof = rememberUpdatedState(profile)
    // the DAC's own gain bounds (device record) for the plot, the nodes and a new band
    val protocol = model.protocol
    val caps = protocol.caps
    // the curve is drawn the way the attached DAC builds its shelves (no DAC: the Protocol Micro's, as before)
    val shelfForm = model.protocol.shelfForm
    val capsNow = rememberUpdatedState(caps)
    val targetNow = rememberUpdatedState(targetCurve)
    val origNow = rememberUpdatedState(originalCurve)
    val shelfNow = rememberUpdatedState(shelfForm)
    val axisLockNow = rememberUpdatedState(axisLock)
    val showCrampingNow = rememberUpdatedState(showCramping && !bypassed)
    val crampingRateNow = rememberUpdatedState(crampingRateHz)
    val hasFrOverlay = targetCurve != null || originalCurve != null
    val (gainLo, gainHi) = remember(caps, profile.bands, shelfForm, targetCurve, originalCurve, showCramping && !bypassed, crampingRateHz) {
        PlotMap.rangeForCurves(caps, profile.bands, shelfForm, targetCurve, originalCurve, showCramping && !bypassed, crampingRateHz)
    }
    val gridLines = remember(gainLo, gainHi, hasFrOverlay) {
        if (hasFrOverlay) gridDb5(gainLo, gainHi) else gridDb(gainLo, gainHi)
    }
    val gridLabels = remember(gridLines, hasFrOverlay) {
        gridLines.filter { hasFrOverlay || it != 0.0 }.map { g -> g to (if (g > 0) "+${g.toInt()}" else "${g.toInt()}") }
    }
    val selected = model.selectedBand
    val localDensity = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val labelStyle = remember(c.textMute) { Type.graph.copy(color = c.textMute) }
    val errorStyle = remember(c.text) { Type.graph.copy(color = c.text) }
    val numberStyle = Type.node
    val freqLabelLayouts = remember(measurer, labelStyle, localDensity, layoutDirection) {
        LABEL_F.map { (f, s) -> f to measurer.measure(s, labelStyle) }
    }
    val gridLabelLayouts = remember(measurer, labelStyle, gridLabels, localDensity, layoutDirection) {
        gridLabels.map { (g, s) -> g to measurer.measure(s, labelStyle) }
    }
    val nodeNumberLayouts = remember(measurer, numberStyle, localDensity, layoutDirection) {
        Array(NODE_NUMBERS.size) { i -> measurer.measure(NODE_NUMBERS[i], numberStyle) }
    }

    val cardModifier = if (surfaceLifted) modifier.lift(GRAPH_SHAPE).clip(GRAPH_SHAPE).background(c.surface) else modifier
    Canvas(
        cardModifier
            .testTag("graph")
            // a node drag that starts near a screen edge must not become the system back gesture
            .systemGestureExclusion()
            .then(if (enabled) Modifier.holdsPager(pagerLock) else Modifier)
            .pointerInput(enabled, profile.id, protocol) {
                if (!enabled) return@pointerInput
                val pad = PAD.toPx()
                val hitR = 24.dp.toPx()
                val axisSlop = 1.dp.toPx()
                var lastTapTime = 0L
                var lastTapBand: String? = null
                val nodeGuard = LiftGuard<Pair<Double, Double>>(density, "NODE")
                val pinchGuard = LiftGuard<Double>(density, "PINCH")
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    // The plot as it is when the finger comes down. Taken before the wait, it was the plot of the moment the previous touch ended: after the graph
                    // changed height (the slot row appears with a DAC) or range (another DAC), the first touch then looked for the nodes where they used to be.
                    val (lo, hi) = PlotMap.rangeForCurves(capsNow.value, prof.value.bands, shelfNow.value, targetNow.value, origNow.value, showCrampingNow.value, crampingRateNow.value)
                    val map = PlotMap(size.width.toFloat(), size.height.toFloat(), pad, lo, hi)
                    val origRef = origNow.value
                    // the DAC's own ranges for a dragged node, as on the sliders
                    val freqScale = Param.FREQ.scaleFor(caps)!!
                    val held = prof.value
                    val bands0 = held.bands
                    fun Profile.liveBand(i: Int): Band? {
                        val original = bands0.getOrNull(i) ?: return null
                        return bands.getOrNull(i)?.takeIf { it.id == original.id && it.type == original.type }
                    }
                    val selectedAtDown = model.selectedBand
                    fun distance(i: Int): Float {
                        val band = bands0[i]
                        val y = if (bands0.size > NUMBERED_BANDS && i != selectedAtDown) map.curveY(band, curve) else map.y(interpolateDisplayAt(origRef, band.freqHz) + band.gainDb)
                        return hypot(map.x(band.freqHz) - down.position.x, y - down.position.y)
                    }
                    val hit = bands0.indices.minByOrNull { distance(it) }?.takeIf { distance(it) <= hitR }
                    val slop = viewConfiguration.touchSlop
                    val longMs = viewConfiguration.longPressTimeoutMillis
                    val t0 = down.uptimeMillis
                    var mode = 0 // 0 = undecided, 1 = node drag, 2 = pinch, 3 = moved on empty space / done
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
                    // a node's gain scale: a shelf of a DAC measured narrower has its own range, as on the sliders
                    val hitBand = hit?.let { bands0.getOrNull(it) }
                    val gScale = Param.GAIN.scaleFor(caps, hitBand?.type)!!
                    val gainStep = if (hitBand?.type == FilterType.HIGH_SHELF) protocol.highShelfStepDb else null
                    val nodeFeel = NodeFeel(haptics, freqScale, gScale, lo, hi, size.width.toFloat(), density)
                    if (hitBand != null) nodeGuard.start(t0, down.position, hitBand.freqHz to hitBand.gainDb)
                    fun moveNode(f: Double, g: Double) {
                        val i = hit ?: return
                        // transformBandIfCurrent rounds even an untouched imported shelf gain. Only snap a moved axis.
                        model.update(held.id) { p ->
                            val b = p.liveBand(i)
                            if (model.effectiveProfile?.id != held.id || b == null) p else {
                                val next = b.copy(freqHz = if (movedF) f else b.freqHz, gainDb = if (movedG) g else b.gainDb)
                                p.copy(bands = p.bands.toMutableList().also { it[i] = next })
                            }
                        }
                    }
                    while (true) {
                        val waitLong = mode == 0 && hit == null
                        val ev = if (waitLong) {
                            val left = longMs - (lastUptime - t0)
                            withTimeoutOrNull(left.coerceAtLeast(1)) { awaitPointerEvent() }
                        } else {
                            awaitPointerEvent()
                        }
                        val p = model.current ?: break
                        if (p.id != held.id || model.protocol != protocol) break
                        val node = if (hit == null) null else p.liveBand(hit) ?: break
                        if (ev == null) { // long press on an empty spot
                            mode = 3
                            if (p.bands.size >= model.maxBands) haptics.reject()
                            else {
                                haptics.longPress()
                                val fAdd = map.f(down.position.x)
                                model.addBand(fAdd, (map.g(down.position.y) - interpolateDisplayAt(origRef, fAdd)).coerceIn(capsNow.value.gainMinDb, capsNow.value.gainMaxDb))
                            }
                            continue
                        }
                        ev.changes.forEach { it.consume() } // the graph owns every gesture (moves read with IgnoreConsumed)
                        lastUptime = ev.changes.first().uptimeMillis
                        val pressed = ev.changes.filter { it.pressed }
                        val pinchBand = if (pinching || pressed.size >= 2) {
                            if (model.selectedBand != pinchIndex) break
                            p.liveBand(pinchIndex) ?: break
                        } else null
                        if (pinching && pinchBand != null && pressed.size < 2) { // a pinch ends when a finger lifts
                            pinching = false
                            pinchGuard.release(lastUptime)?.let { q ->
                                model.transformBandIfCurrent(held.id, pinchIndex, pinchBand.id) { it.copy(q = q) }
                            }
                        }
                        if (pressed.isEmpty()) {
                            if (mode == 1) {
                                nodeGuard.release(lastUptime)?.let { (f, g) -> moveNode(f, g) }
                            }
                            if (mode == 0 && hit != null && node != null) {
                                val now = ev.changes.first().uptimeMillis
                                if (lastTapBand == node.id && now - lastTapTime < viewConfiguration.doubleTapTimeoutMillis) {
                                    haptics.centre()
                                    model.transformBandIfCurrent(held.id, hit, node.id) { it.copy(gainDb = 0.0) }
                                    lastTapBand = null
                                } else {
                                    haptics.tap()
                                    model.selectBand(hit)
                                    lastTapTime = now
                                    lastTapBand = node.id
                                }
                            }
                            break
                        }
                        if (pressed.size >= 2 && pinchBand != null) {
                            val d = (pressed[0].position - pressed[1].position).getDistance()
                            if (!pinching) { // a new pinch, also when a second finger comes back
                                mode = 2
                                pinching = true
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
                                if (q != pinchBand.q) model.transformBandIfCurrent(held.id, pinchIndex, pinchBand.id) { it.copy(q = q) }
                                pinchGuard.move(lastUptime, Offset(d, 0f), q)
                                // the rate of change of the distance between the fingers, dp/ms, smoothed like BandDrag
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
                                        grab = Offset(map.x(node.freqHz), map.y(interpolateDisplayAt(origRef, node.freqHz) + node.gainDb)) - dragStart
                                        nodeGuard.move(ch.uptimeMillis, ch.position, node.freqHz to node.gainDb)
                                        nodeFeel.start(node.freqHz, node.gainDb)
                                        haptics.grab()
                                    } else {
                                        mode = 3
                                    }
                                }
                            }
                            1 -> {
                                val b = node ?: break
                                val lock = axisLockNow.value
                                val allowF = lock != GraphAxisLock.GAIN_ONLY
                                val allowG = lock != GraphAxisLock.FREQ_ONLY && !b.type.isPass
                                // Keep each original axis exact until the finger actually moves it (and respect active axis lock).
                                movedF = allowF && (movedF || abs(ch.position.x - dragStart.x) > axisSlop)
                                movedG = allowG && (movedG || abs(ch.position.y - dragStart.y) > axisSlop)
                                val pos = ch.position + grab
                                val rawF = map.f(pos.x)
                                val f = if (movedF) freqScale.quantize(rawF) else b.freqHz
                                val rawG = map.g(pos.y) - interpolateDisplayAt(origRef, f)
                                val g = if (movedG) gScale.quantize(rawG).onGainGrid(gainStep) else b.gainDb
                                if (f != b.freqHz || g != b.gainDb) moveNode(f, g)
                                nodeGuard.move(ch.uptimeMillis, ch.position, f to g)
                                // the plot's or the range's edge pushed past: the edge click plays once even when the node cannot move on
                                val fx = (pos.x - pad) / (size.width - 2 * pad)
                                val gy = (pos.y - pad) / (size.height - 2 * pad)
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
                        }
                    }
                }
            },
    ) {
        val pad = PAD.toPx()
        val px1 = 1.dp.toPx()
        val px15 = 1.5.dp.toPx()
        val px2 = 2.dp.toPx()
        val px25 = 2.5.dp.toPx()
        val px4 = 4.dp.toPx()
        val px6 = 6.dp.toPx()
        val px12 = 12.dp.toPx()
        val px17 = 17.dp.toPx()
        val map = PlotMap(size.width, size.height, pad, gainLo, gainHi)
        for (f in GRID_F) {
            val x = map.x(f)
            drawLine(c.grid, Offset(x, 0f), Offset(x, size.height), px1)
        }
        for (g in gridLines) {
            val y = map.y(g)
            drawLine(if (g == 0.0) c.track else c.grid, Offset(0f, y), Offset(size.width, y), if (g == 0.0) px15 else px1)
        }
        // every label starts just right of its grid line and below the bottom plot bound without touching divider lines
        val freqLabelY = size.height - pad + 1.dp.toPx()
        for ((f, layout) in freqLabelLayouts) {
            drawText(layout, topLeft = Offset(map.x(f) + px4, freqLabelY))
        }
        val gridLabelX = pad + px4
        val gridLabelDy = 2.dp.toPx()
        for ((g, layout) in gridLabelLayouts) {
            drawText(layout, topLeft = Offset(gridLabelX, map.y(g) + gridLabelDy))
        }

        val bands: List<Band> = profile.bands
        val hasEq = bands.isNotEmpty()
        // EQ simplified preview: the profile's curve and nodes ghosted (as under A/B bypass), the DAC's curve over them in the accent
        val preview = dac != null && dac.isNotEmpty() && runCatching { Dsp.responseDb(dac, shelfForm, Dsp.DISPLAY_GRID, dacCurve) }.isSuccess
        val ghostAlpha = if (bypassed || preview) 0.24f else 1f
        val curveStroke = Stroke(px25, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
        val refStroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect)
        val helperStroke = Stroke(1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val freqs = Dsp.DISPLAY_GRID.freqs

        val dark = c.shadowAlpha > 0.5f
        val target = targetCurve?.takeIf { it.size == Dsp.DISPLAY_POINTS }
        val original = originalCurve?.takeIf { it.size == Dsp.DISPLAY_POINTS }
        val originalColor = originalCurveColor(dark)
        val targetColor = targetCurveColor(dark)

        val response = if (hasEq) runCatching { Dsp.responseDb(bands, shelfForm, Dsp.DISPLAY_GRID, curve) } else Result.failure(IllegalStateException())
        if (hasEq && target != null && response.isSuccess && !bypassed && !preview) {
            diffRibbonPath.reset()
            for (i in target.indices) {
                val x = map.x(freqs[i]); val y = map.y(target[i])
                if (i == 0) diffRibbonPath.moveTo(x, y) else diffRibbonPath.lineTo(x, y)
            }
            for (i in target.indices.reversed()) {
                val x = map.x(freqs[i])
                val cy = map.y(if (original != null) original[i] + curve[i] else curve[i])
                diffRibbonPath.lineTo(x, cy)
            }
            diffRibbonPath.close()
            drawPath(diffRibbonPath, c.accent.copy(alpha = if (dark) 0.08f else 0.10f))
        }

        if (target != null) {
            targetPath.reset()
            for (i in target.indices) {
                val x = map.x(freqs[i]); val y = map.y(target[i])
                if (i == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
            }
            drawPath(targetPath, targetColor, style = refStroke)
        }

        if (original != null) {
            originalPath.reset()
            for (i in original.indices) {
                val x = map.x(freqs[i]); val y = map.y(original[i])
                if (i == 0) originalPath.moveTo(x, y) else originalPath.lineTo(x, y)
            }
            if (bypassed) {
                // Highlight active reference curve clearly in A/B Original comparison mode.
                drawPath(originalPath, originalColor, style = curveStroke)
            } else {
                drawPath(originalPath, originalColor, style = refStroke)
            }
        }

        path.reset()
        if (hasEq && response.isSuccess) {
            if (original != null) {
                customPath.reset()
                for (i in curve.indices) {
                    val x = map.x(freqs[i])
                    val eqY = map.y(curve[i])
                    val customY = map.y(original[i] + curve[i])
                    if (i == 0) {
                        path.moveTo(x, eqY)
                        customPath.moveTo(x, customY)
                    } else {
                        path.lineTo(x, eqY)
                        customPath.lineTo(x, customY)
                    }
                }
                drawPath(path, c.text.copy(alpha = 0.22f * ghostAlpha), style = helperStroke)
                drawPath(customPath, c.text.copy(alpha = ghostAlpha), style = curveStroke)
            } else {
                for (i in curve.indices) {
                    val x = map.x(freqs[i])
                    val y = map.y(curve[i])
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, c.text.copy(alpha = ghostAlpha), style = curveStroke)
            }
            if (showCramping && !bypassed) {
                val digitalOk = runCatching { Dsp.responseDbAtRate(bands, shelfForm, crampingRateHz, crampingDigitalCurve) }.isSuccess
                val idealOk = runCatching { Dsp.responseDbAtRate(bands, shelfForm, Dsp.OVERSAMPLED_FS, crampingIdealCurve) }.isSuccess
                if (digitalOk && idealOk) {
                    val crampColor = crampingCurveColor(dark)
                    crampingDigitalPath.reset()
                    crampingIdealPath.reset()
                    crampingRibbonPath.reset()
                    for (i in crampingDigitalCurve.indices) {
                        val x = map.x(freqs[i])
                        val base = if (original != null) original[i] else 0.0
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
                        val x = map.x(freqs[i])
                        val base = if (original != null) original[i] else 0.0
                        crampingRibbonPath.lineTo(x, map.y(base + crampingDigitalCurve[i]))
                    }
                    crampingRibbonPath.close()
                    drawPath(crampingRibbonPath, crampColor.copy(alpha = if (dark) 0.22f else 0.18f))
                    drawPath(crampingIdealPath, crampColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect))
                    drawPath(crampingDigitalPath, c.accent, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        } else if (hasEq) {
            curve[0] = Double.NaN // no curve to place dots on
            val reasons = DeviceFit.blockIssues(model.protocol, profile).ifEmpty { listOfNotNull(response.exceptionOrNull()?.message) }
            drawText(measurer, UiText.Core(model.protocol.invalidEqHeadline(profile, reasons)).resolve(context), Offset(pad, pad), errorStyle)
        } else {
            curve[0] = Double.NaN
        }

        if (preview) {
            dacPath.reset()
            for (i in dacCurve.indices) {
                val x = map.x(freqs[i])
                val y = map.y(if (original != null) original[i] + dacCurve[i] else dacCurve[i])
                if (i == 0) dacPath.moveTo(x, y) else dacPath.lineTo(x, y)
            }
            drawPath(dacPath, c.accent, style = curveStroke)
        }

        val r = NODE_RADIUS.toPx()
        // Draw the dots first so the numbered selection stays on top, at its own draggable gain.
        val dots = bands.size > NUMBERED_BANDS
        if (dots) {
            val dotActive = c.fill.copy(alpha = ghostAlpha)
            val dotInactive = c.textMute.copy(alpha = ghostAlpha)
            val dotR = r / 4f
            for (i in bands.indices) {
                if (i != selected) {
                    val b = bands[i]
                    val dy = if (original != null && curve[0].isFinite()) map.y(interpolateDisplayAt(original, b.freqHz) + interpolateDisplayAt(curve, b.freqHz)) else map.curveY(b, curve)
                    drawCircle(if (b.enabled) dotActive else dotInactive, dotR, Offset(map.x(b.freqHz), dy))
                }
            }
        }
        // nodes stand a little above the plot: a small soft shadow under each enabled node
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
            val oy = map.y(interpolateDisplayAt(original, b.freqHz) + b.gainDb)
            val sel = i == selected
            if (b.enabled) {
                nodePaint.color = if (sel) selectedFillArgb else normalFillArgb
                drawIntoCanvas { it.nativeCanvas.drawCircle(ox, oy, r, nodePaint) }
            } else {
                val center = Offset(ox, oy)
                drawCircle(disabledSurface, r, center)
                drawCircle(if (sel) selectedFill else normalFill, disabledRadius, center, style = disabledStroke)
            }
            // one layout per number, whatever its colour: the colour is given when it is drawn
            val t = nodeNumberLayouts.getOrNull(i) ?: measurer.measure(nodeNumber(i), numberStyle)
            val textColor = when {
                !b.enabled -> if (sel) selectedFill else normalFill
                sel -> selectedText
                else -> normalText
            }
            drawText(t, color = textColor, topLeft = Offset(ox - t.size.width / 2f, oy - t.size.height / 2f))
        }
        if (bypassed && original == null) drawLine(c.accent, Offset(pad, map.y(0.0)), Offset(size.width - pad, map.y(0.0)), px25, cap = StrokeCap.Round)
    }
}

/**
 * The curve a DAC holds, read only (the ADD sheet): the plot of the Tune graph - the same frequency grid and labels, the same gain lines, the same line - with no nodes and no gestures. [bands] are the bands the
 * read found, in the intended domain; the gain range grows past -12..+12 when a band needs it. It draws on whatever it stands on (the sheet's well).
 */
@Composable
fun DacCurve(bands: List<Band>, modifier: Modifier = Modifier) {
    val c = pal
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val curve = remember { DoubleArray(Dsp.DISPLAY_POINTS) }
    val path = remember { Path() }
    fun displayGain(b: Band) = if (abs(b.gainDb) <= GRID_LIMIT_DB) b.gainDb else 0.0
    val lo = minOf(-12.0, (bands.minOfOrNull(::displayGain) ?: 0.0).let { kotlin.math.floor(it / 6) * 6 })
    val hi = maxOf(12.0, (bands.maxOfOrNull(::displayGain) ?: 0.0).let { kotlin.math.ceil(it / 6) * 6 })
    val gridLines = remember(lo, hi) { gridDb(lo, hi) }
    val gridLabels = remember(gridLines) { gridLines.filter { it != 0.0 }.map { g -> g to (if (g > 0) "+${g.toInt()}" else "${g.toInt()}") } }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val labelStyle = remember(c.textMute) { Type.graph.copy(color = c.textMute) }
    val freqLabelLayouts = remember(measurer, labelStyle, density, layoutDirection) {
        LABEL_F.map { (f, s) -> f to measurer.measure(s, labelStyle) }
    }
    val gridLabelLayouts = remember(measurer, labelStyle, gridLabels, density, layoutDirection) {
        gridLabels.map { (g, s) -> g to measurer.measure(s, labelStyle) }
    }
    Canvas(modifier.testTag("add_curve")) {
        val pad = PAD.toPx()
        val px1 = 1.dp.toPx()
        val px15 = 1.5.dp.toPx()
        val px25 = 2.5.dp.toPx()
        val px4 = 4.dp.toPx()
        val px6 = 6.dp.toPx()
        val px12 = 12.dp.toPx()
        val px17 = 17.dp.toPx()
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
        val response = runCatching { Dsp.responseDb(bands, io.github.tom3k5.headphonesshapepeq.core.ShelfForm.SLOPE, Dsp.DISPLAY_GRID, curve) }
        if (response.isSuccess) {
            path.reset()
            val freqs = Dsp.DISPLAY_GRID.freqs
            for (i in curve.indices) {
                val x = map.x(freqs[i]); val y = map.y(curve[i])
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, c.text, style = Stroke(px25, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
