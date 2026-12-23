package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import io.github.tom3k5.headphonesshapepeq.ui.HEADER_CAPSULE_H
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedPill
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedState
import io.github.tom3k5.headphonesshapepeq.ui.TabTitleBlock
import io.github.tom3k5.headphonesshapepeq.ui.simplifiedNote
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.ceil
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.BandStripPlan
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.ui.kit.GainFeel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Preamp
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import io.github.tom3k5.headphonesshapepeq.core.isPass
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.Notice
import io.github.tom3k5.headphonesshapepeq.model.Page
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.Fmt
import io.github.tom3k5.headphonesshapepeq.ui.kit.LiftGuard
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SliderFillStart
import io.github.tom3k5.headphonesshapepeq.ui.kit.sliderSign
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.PreampFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.pressStart
import io.github.tom3k5.headphonesshapepeq.ui.kit.detectHorizontalDragWithEnds
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.kit.SegmentTravel
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ChoiceSheet
import io.github.tom3k5.headphonesshapepeq.ui.sink
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.core.native.FiioCodec
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.NativeState

/** What Tune asks of the app shell. */
interface TuneActions {
    fun edit(id: String)
    fun value(param: Param)
    fun band(index: Int)
    fun sendDetails()
    fun quickSave(p: Profile)
    fun revertToSent(p: Profile) {}
    fun service()
}

private val SIDE = Grid.SIDE
private val GAP = Grid.GAP
private val ROW_H = Grid.ROW
private val COMPACT_H = ROW_H - Grid.INSET * 2
private val ROW_SHAPE = RoundedCornerShape(Radii.L)
private val GRAPH_MIN = 134.dp
private val GRAPH_MIN_PEQ = 114.dp
private val BAND_PARAMS = listOf(Param.FREQ, Param.GAIN, Param.Q)
private enum class EqEditMode { MIXER, PEQ }
private const val BAND_HOLD_MS = 450L

/**
 * What the band strip shows of a profile: how many bands it has and which are enabled. It is equal on every step of a FREQ / GAIN / Q drag, so the strip
 * (a cell per band, laid out from the row width) is skipped then instead of being composed again with each new copy of the profile.
 */
@Immutable
private data class BandFlags(val enabled: List<Boolean>) {
    val size: Int get() = enabled.size
}

private fun bandEnabledMask(bands: List<io.github.tom3k5.headphonesshapepeq.core.Band>): Long {
    var mask = 0L
    for (i in 0 until minOf(bands.size, 64)) {
        if (bands[i].enabled) mask = mask or (1L shl i)
    }
    return mask
}

/** Tune: the current profile - scalable graph centered on curves, bottom-anchored thumb stack (pair, strength/preamp, mixer/PEQ), A/B + HOLD TO SEND. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TuneScreen(
    model: AppModel,
    device: DeviceController,
    sender: Sender,
    editor: DacEditor,
    actions: TuneActions,
    top: Dp,
    bottom: Dp,
    connectedHeadphone: AutoEqCatalog.Entry? = null,
    selectedTargetId: String = AutoEqTargets.DEFAULT.id,
    simulatedModel: AutoEqCatalog.Entry? = null,
    morphPct: Int = 100,
    onMorphPctChange: (Int) -> Unit = {},
    onSelectTargetId: (String) -> Unit = {},
    onPickHeadphones: () -> Unit = {},
    onPickTarget: () -> Unit = {},
    onOpenDacTab: () -> Unit = {},
) {
    val context = LocalContext.current
    val p = model.effectiveProfile ?: remember(connectedHeadphone) { model.ensureDraft(connectedHeadphone?.name ?: "") }
    val isDraft = model.isDraft(p)
    val onDac = playsOnDac(device, sender, p) && p.bands.isNotEmpty()
    val slotTitle = if (onDac) device.fosiUserSlotName else editor.openedSlotName
    // EQ simplified: what the DAC plays instead of the profile on screen; holding the name and ON DAC shows it on the graph.
    val simplified = if (onDac) sender.simplifiedOnDac(p) else null
    var holding by remember { mutableStateOf(false) }
    val previewing = simplified != null && holding
    val loadEpoch = model.profileLoadEpoch
    var showTarget by remember(p.id, loadEpoch, connectedHeadphone != null || simulatedModel != null || selectedTargetId != AutoEqTargets.DEFAULT.id) {
        mutableStateOf(connectedHeadphone != null || simulatedModel != null || selectedTargetId != AutoEqTargets.DEFAULT.id)
    }
    var showOriginal by remember(p.id, loadEpoch, connectedHeadphone) { mutableStateOf(connectedHeadphone != null) }
    var targetCurve by remember(connectedHeadphone, selectedTargetId, simulatedModel, showTarget) { mutableStateOf<DoubleArray?>(null) }
    var originalCurve by remember(connectedHeadphone, showOriginal) { mutableStateOf<DoubleArray?>(null) }
    val selectedTargetSpec = remember(selectedTargetId) { AutoEqTargets.findById(selectedTargetId) }

    val simulatingHeadphone = simulatedModel != null
    LaunchedEffect(connectedHeadphone, selectedTargetSpec, simulatedModel, showTarget) {
        if (!showTarget) {
            targetCurve = null
            return@LaunchedEffect
        }
        val appCtx = context.applicationContext
        targetCurve = if (simulatedModel != null) {
            AutoEqRepository.loadOriginalDisplayCurve(appCtx, simulatedModel, centerMidrange = true).getOrNull()
        } else {
            AutoEqRepository.loadTargetDisplayCurve(appCtx, connectedHeadphone, selectedTargetSpec).getOrNull()
        }
    }
    LaunchedEffect(connectedHeadphone, simulatingHeadphone, showOriginal) {
        val hp = connectedHeadphone
        if (hp == null || !showOriginal) {
            originalCurve = null
            return@LaunchedEffect
        }
        originalCurve = AutoEqRepository.loadOriginalDisplayCurve(
            context.applicationContext,
            hp,
            centerMidrange = simulatingHeadphone,
        ).getOrNull()
    }

    var eqMode by remember { mutableStateOf(EqEditMode.MIXER) }
    var peqParam by remember { mutableStateOf(Param.GAIN) }
    var axisLock by remember(p.id, loadEpoch) { mutableStateOf(GraphAxisLock.FREE) }
    var showCramping by remember { mutableStateOf(false) }
    var localBypass by remember(p.id, loadEpoch) { mutableStateOf(false) }
    var showToneTilt by remember(p.id, loadEpoch) { mutableStateOf(false) }
    var bassTiltDb by remember(p.id, loadEpoch) { mutableDoubleStateOf(0.0) }
    var vocalsTiltDb by remember(p.id, loadEpoch) { mutableDoubleStateOf(0.0) }
    var airTiltDb by remember(p.id, loadEpoch) { mutableDoubleStateOf(0.0) }
    var macroBaseBands by remember(p.id, loadEpoch, simulatedModel?.relativeDir, selectedTargetId) { mutableStateOf<List<Band>?>(null) }
    var lastMacroBands by remember(p.id, loadEpoch) { mutableStateOf<List<Band>?>(null) }
    LaunchedEffect(p.bands.isEmpty()) {
        if (p.bands.isEmpty()) localBypass = false
    }
    LaunchedEffect(p.bands) {
        if (lastMacroBands != null && p.bands != lastMacroBands) {
            lastMacroBands = null
            macroBaseBands = null
            bassTiltDb = 0.0
            vocalsTiltDb = 0.0
            airTiltDb = 0.0
            if (morphPct != 100) onMorphPctChange(100)
        }
    }

    val bottomPad = bottom + (Grid.GROUP - GAP)
    val gestures = Modifier
        .fillMaxSize()
        .pointerInput(model) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.changes.any { it.changedToDown() }) model.beginGesture()
                }
            }
        }
        .pointerInput(model) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Final)
                    if (e.changes.none { it.pressed }) model.endGesture()
                }
            }
        }
    DisposableEffect(model) { onDispose { model.endGesture() } }
    val abBypassed = sender.bypassed || localBypass
    val bandsEnabled = !abBypassed && !sender.abBusy
    val targetDisplayName = simulatedModel?.name ?: if (showTarget) selectedTargetSpec.shortLabel else null
    val slots = device.slotPicker && device.link == Link.CONNECTED
    val graphMin = if (eqMode == EqEditMode.PEQ) GRAPH_MIN_PEQ else GRAPH_MIN
    // The block message and the button share one preflight. The controller checks again at send time.
    val issues = if (device.link == Link.CONNECTED && (!slots || device.destinationSlot() != null || device.protocol.eqReadOnly)) {
        remember(p, device.protocol, device.snapshot, device.destinationSlot()) { device.sendIssues(p) }
    } else emptyList()
    val rows = 4 + BAND_PARAMS.size
    Layout(
        contents = listOf(
            {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val viewport = constraints.maxHeight
                    // A caption can still leave too little room after the footer gaps have closed. Divide the
                    // remaining pixels evenly, rounding down so the last card fits even at fractional densities.
                    val spacing = if (!slots) GAP else with(LocalDensity.current) {
                        val room = viewport - top.roundToPx() - graphMin.roundToPx() - rows * ROW_H.roundToPx()
                        (room / rows).toDp().coerceIn(Grid.INSET, GAP)
                    }
                    Layout(
                        contents = listOf(
                            {
                                Header(
                                    model = model,
                                    p = p,
                                    device = device,
                                    sender = sender,
                                    actions = actions,
                                    onDac = onDac,
                                    note = simplifiedNote(simplified),
                                    slotTitle = slotTitle,
                                    connectedHeadphone = connectedHeadphone,
                                    isDraft = isDraft,
                                    fromDac = model.draftFromDac,
                                    onPickHeadphones = onPickHeadphones,
                                    onOpenDacTab = onOpenDacTab,
                                    onHold = { holding = it },
                                )
                            },
                            {
                                val c = pal
                                val graphShape = RoundedCornerShape(Radii.L)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(Modifier.fillMaxSize().lift(graphShape).clip(graphShape).background(c.surface)) {
                                        CurveLegendRow(
                                            targetLabel = targetDisplayName,
                                            headphoneName = connectedHeadphone?.name,
                                            showTarget = showTarget && targetCurve != null && !abBypassed,
                                            showOriginal = (showOriginal && originalCurve != null) || abBypassed,
                                            highlightOriginal = abBypassed,
                                            showCustom = p.bands.isNotEmpty() && !abBypassed,
                                            onTargetClick = {
                                                if (targetCurve == null && connectedHeadphone == null && simulatedModel == null) onPickTarget()
                                                else showTarget = !showTarget
                                            },
                                            onTargetLongClick = onPickTarget,
                                            onOriginalClick = {
                                                if (connectedHeadphone == null) onPickHeadphones()
                                                else showOriginal = !showOriginal
                                            },
                                            onOriginalLongClick = onPickHeadphones,
                                            onCustomClick = {
                                                if (abBypassed) {
                                                    if (sender.bypassed && sender.canAb(p)) sender.toggleAb(p) else localBypass = false
                                                } else if (connectedHeadphone != null) showOriginal = !showOriginal
                                            },
                                        )
                                        Box(Modifier.fillMaxWidth().weight(1f)) {
                                            ResponseGraph(
                                                model = model,
                                                profile = p,
                                                modifier = Modifier.fillMaxSize(),
                                                bypassed = abBypassed,
                                                enabled = bandsEnabled,
                                                dac = if (previewing) simplified.bands else null,
                                                targetCurve = if (showTarget) targetCurve else null,
                                                originalCurve = if (showOriginal || abBypassed) originalCurve else null,
                                                axisLock = axisLock,
                                                showCramping = showCramping,
                                                crampingRateHz = Dsp.REFERENCE_DAC_FS,
                                                surfaceLifted = false,
                                            )
                                            if (p.bands.isNotEmpty()) {
                                                val crampDeltaDb = remember(p.bands, model.protocol.shelfForm) {
                                                    Dsp.maxCrampingDb(p.bands, model.protocol.shelfForm, Dsp.REFERENCE_DAC_FS)
                                                }
                                                Row(
                                                    Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(start = 52.dp, bottom = 29.dp)
                                                        .testTag("graph_tools_row"),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    AxisLockChip(
                                                        lock = axisLock,
                                                        enabled = bandsEnabled,
                                                        onClick = {
                                                            val next = when (axisLock) {
                                                                GraphAxisLock.FREE -> GraphAxisLock.FREQ_ONLY
                                                                GraphAxisLock.FREQ_ONLY -> GraphAxisLock.GAIN_ONLY
                                                                GraphAxisLock.GAIN_ONLY -> GraphAxisLock.FREE
                                                            }
                                                            axisLock = next
                                                            model.showOnGraph(
                                                                when (next) {
                                                                    GraphAxisLock.FREQ_ONLY -> UiText.res(R.string.tune_axis_lock_notice_freq)
                                                                    GraphAxisLock.GAIN_ONLY -> UiText.res(R.string.tune_axis_lock_notice_gain)
                                                                    GraphAxisLock.FREE -> UiText.res(R.string.tune_axis_lock_notice_free)
                                                                },
                                                            )
                                                        },
                                                    )
                                                    NyquistChip(
                                                        rateKhz = 48,
                                                        deltaDb = crampDeltaDb,
                                                        active = showCramping,
                                                        enabled = !abBypassed,
                                                        onClick = {
                                                            val next = !showCramping
                                                            showCramping = next
                                                            if (next) {
                                                                model.showOnGraph(
                                                                    if (crampDeltaDb >= 0.15) UiText.res(R.string.tune_nyquist_notice_diff, crampDeltaDb)
                                                                    else UiText.res(R.string.tune_nyquist_notice_flat),
                                                                )
                                                            } else {
                                                                model.graphNotice = null
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            if (previewing) SimplifiedPill(simplified, Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 44.dp, end = 14.dp))
                                            else GraphNotice(model, Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 44.dp, end = 14.dp))
                                        }
                                    }
                                }
                            },
                            {
                                TuneControls(
                                    model = model,
                                    p = p,
                                    device = device,
                                    sender = sender,
                                    actions = actions,
                                    bandsEnabled = bandsEnabled,
                                    issues = issues,
                                    connectedHeadphone = connectedHeadphone,
                                    targetDisplayName = simulatedModel?.name ?: selectedTargetSpec.shortLabel,
                                    morphPct = morphPct,
                                    showToneTilt = showToneTilt,
                                    bassTiltDb = bassTiltDb,
                                    vocalsTiltDb = vocalsTiltDb,
                                    airTiltDb = airTiltDb,
                                    onToggleToneTilt = { showToneTilt = !showToneTilt },
                                    onMacroChange = { pct, bDb, vDb, aDb ->
                                        localBypass = false
                                        if (sender.bypassed || sender.abBusy) return@TuneControls
                                        val base = macroBaseBands?.takeIf { it.size == p.bands.size } ?: p.bands.also { macroBaseBands = it }
                                        val scaled = AutoEqTargets.scaleBands(base, pct / 100.0, model.protocol.caps)
                                        val tilted = ToneTilt.applyToBands(scaled, bDb, vDb, aDb, model.protocol.caps)
                                        bassTiltDb = bDb
                                        vocalsTiltDb = vDb
                                        airTiltDb = aDb
                                        lastMacroBands = tilted
                                        onMorphPctChange(pct)
                                        sender.leaveAb { model.update(p.id) { cur -> cur.copy(bands = tilted) } }
                                    },
                                    onManualBandEdit = {
                                        localBypass = false
                                        lastMacroBands = null
                                        macroBaseBands = null
                                        bassTiltDb = 0.0
                                        vocalsTiltDb = 0.0
                                        airTiltDb = 0.0
                                        if (morphPct != 100) onMorphPctChange(100)
                                    },
                                    eqMode = eqMode,
                                    onEqModeChange = { eqMode = it },
                                    peqParam = peqParam,
                                    onPeqParamChange = { peqParam = it },
                                    onPickHeadphones = { localBypass = false; onPickHeadphones() },
                                    onPickTarget = { localBypass = false; onPickTarget() },
                                )
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = top)
                            .padding(horizontal = SIDE),
                    ) { (header, graph, controls), cs ->
                        val gap = spacing.roundToPx()
                        val loose = Constraints(maxWidth = cs.maxWidth)
                        val h = header.first().measure(loose)
                        val r = controls.first().measure(loose)
                        val free = viewport - top.roundToPx() - h.height - r.height - gap * 2
                        val gh = maxOf(graphMin.roundToPx(), free)
                        val g = graph.first().measure(Constraints.fixed(cs.maxWidth, gh))
                        layout(cs.maxWidth, h.height + gap + gh + gap + r.height) {
                            h.place(0, 0)
                            g.place(0, h.height + gap)
                            r.place(0, h.height + gap + gh + gap)
                        }
                    }
                }
            },
            {
                Box(Modifier.padding(horizontal = SIDE).padding(top = GAP, bottom = bottomPad)) {
                    TuneFoot(
                        model = model,
                        p = p,
                        device = device,
                        sender = sender,
                        editor = editor,
                        actions = actions,
                        issues = issues,
                        abBypassed = abBypassed,
                        hasOriginal = originalCurve != null,
                        onToggleAb = {
                            when {
                                sender.canAb(p) -> sender.toggleAb(p)
                                device.link == Link.CONNECTED && (device.protocol.supportsAb || device.protocol.supportsSlotAb) ->
                                    model.notice = Notice(UiText.res(R.string.tune_ab_send_first))
                                device.link == Link.CONNECTED ->
                                    model.notice = Notice(UiText.res(R.string.tune_ab_hardware_unavailable, device.protocol.caps.name))
                                else -> localBypass = !localBypass
                            }
                        },
                        onBeforeSend = { localBypass = false },
                        onOpenDacTab = onOpenDacTab,
                    )
                }
            },
        ),
        modifier = gestures,
    ) { (scrolling, foot), cs ->
        val f = foot.first().measure(Constraints(maxWidth = cs.maxWidth))
        // The foot already has GAP on each side (bottom includes the page bar gap). Only spend the extra
        // space up to GROUP when the picker leaves enough room for the entire editor at the graph minimum.
        val available = cs.maxHeight - f.height
        val extra = (Grid.GROUP - GAP).roundToPx()
        val margin = if (!slots) extra else {
            val needed = top.roundToPx() + graphMin.roundToPx() + rows * (ROW_H.roundToPx() + GAP.roundToPx())
            ((available - needed) / 2).coerceIn(0, extra)
        }
        val sc = scrolling.first().measure(Constraints.fixed(cs.maxWidth, (available - margin).coerceAtLeast(0)))
        layout(cs.maxWidth, cs.maxHeight) {
            sc.place(0, 0)
            f.place(0, available - margin)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurveLegendRow(
    targetLabel: String?,
    headphoneName: String?,
    showTarget: Boolean,
    showOriginal: Boolean,
    highlightOriginal: Boolean,
    showCustom: Boolean,
    onTargetClick: () -> Unit,
    onTargetLongClick: () -> Unit,
    onOriginalClick: () -> Unit,
    onOriginalLongClick: () -> Unit,
    onCustomClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val dark = c.shadowAlpha > 0.5f
    val origColor = originalCurveColor(dark)
    val targColor = targetCurveColor(dark)
    val targetDesc = stringResource(R.string.graph_target_picker_desc)
    val origDesc = stringResource(R.string.graph_original_toggle_desc)
    val customDesc = stringResource(R.string.graph_custom_mode_desc)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp)
            .testTag("graph_legend"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurveLegendItem(
            label = if (targetLabel != null) "${stringResource(R.string.graph_curve_target)} · $targetLabel" else stringResource(R.string.graph_curve_target),
            lineColor = targColor,
            dashed = true,
            active = showTarget,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(Radii.S))
                .semantics { contentDescription = targetDesc }
                .combinedClickable(
                    role = Role.Button,
                    onClick = { haptics.tap(); onTargetClick() },
                    onLongClick = { haptics.longPress(); onTargetLongClick() },
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("legend_target"),
        )
        CurveLegendItem(
            label = if (headphoneName != null) stringResource(R.string.graph_curve_original_inverted) else "${stringResource(R.string.graph_curve_original)} +",
            lineColor = origColor,
            dashed = !highlightOriginal,
            active = showOriginal,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(Radii.S))
                .semantics { contentDescription = origDesc }
                .combinedClickable(
                    role = Role.Button,
                    onClick = { haptics.tap(); onOriginalClick() },
                    onLongClick = { haptics.longPress(); onOriginalLongClick() },
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("legend_original"),
        )
        CurveLegendItem(
            label = stringResource(R.string.graph_curve_custom),
            lineColor = c.text,
            dashed = false,
            active = showCustom,
            modifier = Modifier
                .wrapContentWidth()
                .clip(RoundedCornerShape(Radii.S))
                .semantics { contentDescription = customDesc }
                .clickable(role = Role.Button) { haptics.tap(); onCustomClick() }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("legend_custom"),
        )
    }
}

@Composable
private fun CurveLegendItem(
    label: String,
    lineColor: Color,
    dashed: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val effectiveAlpha = if (active) 1f else 0.42f
    Row(
        modifier.alpha(effectiveAlpha),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(Modifier.width(16.dp).height(4.dp)) {
            val cy = size.height / 2f
            val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()), 0f) else null
            drawLine(
                color = lineColor,
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = effect,
            )
        }
        Text(
            text = label,
            style = Type.small,
            color = if (active) c.text else c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The profile on screen is what the DAC plays: ON DAC on a DAC without slots, the chosen slot (playing) holding it on one with slots. */
internal fun playsOnDac(device: DeviceController, sender: Sender, p: Profile?): Boolean {
    if (p == null || device.link != Link.CONNECTED) return false
    if (sender.isOnDac(p)) return true
    val slot = device.chosenSlot ?: return false
    return (device.destinationActive || device.busy) && device.holds(slot, p)
}

/** Bottom-anchored thumb stack above TuneFoot: Pair cards, Morph/Preamp assist bar, Mixer/PEQ switch, Equalizer panel. */
@Composable
private fun TuneControls(
    model: AppModel,
    p: Profile,
    device: DeviceController,
    sender: Sender,
    actions: TuneActions,
    bandsEnabled: Boolean,
    issues: List<String>,
    connectedHeadphone: AutoEqCatalog.Entry?,
    targetDisplayName: String,
    morphPct: Int,
    showToneTilt: Boolean,
    bassTiltDb: Double,
    vocalsTiltDb: Double,
    airTiltDb: Double,
    onToggleToneTilt: () -> Unit,
    onMacroChange: (pct: Int, bassDb: Double, vocalsDb: Double, airDb: Double) -> Unit,
    onManualBandEdit: () -> Unit,
    eqMode: EqEditMode,
    onEqModeChange: (EqEditMode) -> Unit,
    peqParam: Param,
    onPeqParamChange: (Param) -> Unit,
    onPickHeadphones: () -> Unit,
    onPickTarget: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PairCardsRow(
            headphoneName = connectedHeadphone?.name ?: stringResource(R.string.tune_pick_headphones_short),
            targetName = targetDisplayName,
            onPickHeadphones = onPickHeadphones,
            onPickTarget = onPickTarget,
        )

        AssistBar(
            model = model,
            p = p,
            sender = sender,
            morphPct = morphPct,
            enabled = bandsEnabled && p.bands.isNotEmpty(),
            showToneTilt = showToneTilt,
            toneActive = abs(bassTiltDb) >= 0.05 || abs(vocalsTiltDb) >= 0.05 || abs(airTiltDb) >= 0.05,
            onToggleToneTilt = onToggleToneTilt,
            onMorphPctChange = { pct -> onMacroChange(pct, bassTiltDb, vocalsTiltDb, airTiltDb) },
        )

        AnimatedVisibility(visible = showToneTilt && p.bands.isNotEmpty()) {
            ToneTiltPanel(
                bassDb = bassTiltDb,
                vocalsDb = vocalsTiltDb,
                airDb = airTiltDb,
                enabled = bandsEnabled,
                onChange = { bDb, vDb, aDb -> onMacroChange(morphPct, bDb, vDb, aDb) },
            )
        }

        if (p.bands.isEmpty()) {
            EmptySessionEqCard(
                onPickTarget = onPickTarget,
                onAddBand = {
                    onManualBandEdit()
                    sender.leaveAb { model.addBand() }
                },
            )
        } else {
            EqModeSwitch(
                bandCount = p.bands.size,
                mode = eqMode,
                onModeChange = { haptics.segTap(); onEqModeChange(it) },
            )

            Column(Modifier.alpha(if (sender.bypassed) 0.4f else 1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (eqMode == EqEditMode.MIXER) {
                    BipolarVerticalMixer(
                        model = model,
                        p = p,
                        sender = sender,
                        actions = actions,
                        enabled = bandsEnabled,
                        onManualEdit = onManualBandEdit,
                    )
                } else {
                    PrecisionPeqPanel(
                        model = model,
                        p = p,
                        sender = sender,
                        actions = actions,
                        enabled = bandsEnabled,
                        activeParam = peqParam,
                        onParamChange = onPeqParamChange,
                        onManualEdit = onManualBandEdit,
                    )
                }
            }
        }

        if (p.preampDb == null) model.protocol.autoRefusal(p.bands)?.let {
            Text(stringResource(R.string.tune_auto_preamp_refusal, UiText.Core(it).asString()), color = c.textDim, style = Type.small)
        }
        p.preampDb?.let { db ->
            if (!model.protocol.preampFits(p.bands, db)) {
                Text(stringResource(R.string.tune_preamp_outside_range, UiText.Core(model.protocol.preampLabel).asString(), Param.PREAMP.number(db, model.protocol.preampStep == 1.0)), color = c.textDim, style = Type.small)
            }
        }
        device.interruptedSend?.let { why ->
            Text(
                stringResource(if (device.interruptedReadAgain) R.string.tune_send_interrupted_read_again else R.string.tune_send_interrupted, why.asString()),
                color = c.text, style = Type.small,
                modifier = Modifier.fillMaxWidth().clickable { device.dismissInterruptedSend() }.padding(vertical = 4.dp).testTag("send_interrupted"),
            )
        }
        if (device.bluetoothRefused) Text(
            stringResource(R.string.bt_refused, device.protocol.caps.name),
            color = c.text, style = Type.small,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("bt_refused"),
        )
        if (device.link == Link.CONNECTED) {
            if (Proven.channel == BuildChannel.PERF && device.protocol.fiio != null && !device.hardwareVerified) Text("Native beta recipe: not hardware tested. Readback verifies registers, not audio/persistence.", color = c.textDim, style = Type.small)
            FamilyNotes(device)
            // CHOOSE A SLOT already covers a factory preset. Show send problems once there is a destination.
            if ((!device.slotPicker || device.destinationSlot() != null) && (!device.protocol.eqReadOnly || device.protocol.usbWritesOff)) {
                issues.firstOrNull()?.let { Text(stringResource(R.string.tune_send_blocked, UiText.Core(it).asString()), color = c.textDim, style = Type.small) }
            }
            if (device.protocol.native) device.error?.let { Text(it.asString(), color = c.textDim, style = Type.small) }
        }
    }
}

/** Foot: optional DAC slots above side-by-side A/B + HOLD TO SEND in the thumb zone. */
@Composable
private fun TuneFoot(
    model: AppModel,
    p: Profile,
    device: DeviceController,
    sender: Sender,
    editor: DacEditor,
    actions: TuneActions,
    issues: List<String>,
    abBypassed: Boolean,
    hasOriginal: Boolean,
    onToggleAb: () -> Unit,
    onBeforeSend: () -> Unit,
    onOpenDacTab: () -> Unit,
) {
    val slots = device.slotPicker && device.link == Link.CONNECTED
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GAP)) {
        val numbered = !device.slotNames && (device.protocol.fiio?.userSlots?.size ?: 0) > 5
        val remembered = if (slots && numbered) device.chosenSlot?.let { slot -> device.slotName(slot)?.let { slot to it } } else null
        if (slots && device.protocol.fosi?.uac1 == true) {
            Text(stringResource(R.string.ds3_uac1_eq), color = pal.textDim, style = Type.small,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        remembered?.let { (slot, name) ->
            Text(
                stringResource(R.string.tune_slot_remembered, device.protocol.fiio?.slotLabels?.get(slot) ?: stringResource(R.string.tune_slot_fallback_label, slot), name),
                color = pal.text,
                style = Type.small.copy(lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                    androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both)),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (slots) SlotRow(device, p, sender, editor, sender.isOnDac(p),
            modifier = Modifier.padding(top = if (remembered != null) 0.dp else Grid.GROUP - GAP))
        val abLoudnessDeltaDb = remember(p.bands, p.preampDb, model.protocol, device.link, device.protocol, device.settingValues) {
            runCatching {
                val effectivePreamp = model.shownPreamp(p)
                val rawDelta = Dsp.loudnessDeltaDb(p.bands, model.protocol.shelfForm, effectivePreamp)
                if (device.link == Link.CONNECTED && device.protocol.supportsAb) {
                    val matchedBLevel = if (device.protocol.walkplay == io.github.tom3k5.headphonesshapepeq.core.DeviceProtocol.TRN) {
                        rawDelta.coerceIn(device.protocol.preampMin, device.protocol.preampMax)
                    } else {
                        kotlin.math.round(rawDelta).coerceIn(device.protocol.preampMin, device.protocol.preampMax)
                    }
                    rawDelta - matchedBLevel
                } else if (device.link == Link.CONNECTED && device.protocol.supportsSlotAb) {
                    val t = device.protocol
                    val stepDb = when {
                        t.moondrop?.isPosition == true -> Dsp.POSITION_GLOBAL_GAIN_STEP_DB
                        t.fiio?.bypassSlot != null && t.settings.any { it.id == "volume" && it.writeEnabled && !it.reconnectsAfterWrite } && device.settingValues["volume"]?.value != null ->
                            if (device.settingValues["volume-steps"]?.value == 1) 0.5 else 1.0
                        t.fosi != null && t.settings.any { it.id == io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings.VOLUME && it.writeEnabled } -> 1.0
                        else -> null
                    }
                    val loudnessB = when {
                        t.moondrop?.isPosition == true ->
                            Dsp.loudnessDeltaDb(Dsp.POSITION_FACTORY_DEFAULT_BANDS, t.shelfForm, Dsp.POSITION_FACTORY_PRE_GAIN_DB)
                        t.fosi?.uac1 == true -> -Dsp.FOSI_UAC1_USER_SLOT_OFFSET_DB
                        else -> 0.0
                    }
                    if (t.moondrop?.isPosition == true) {
                        Dsp.abResidualDb(0.0, rawDelta, loudnessB, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, t.moondrop!!.globalGainMinDb)
                    } else if (stepDb != null && rawDelta - loudnessB < 0.0) {
                        val matched = kotlin.math.round((rawDelta - loudnessB) / stepDb) * stepDb
                        (rawDelta - loudnessB) - matched
                    } else {
                        rawDelta - loudnessB
                    }
                } else {
                    rawDelta
                }
            }.getOrDefault(0.0)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = if (slots) 0.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AbButton(
                sender = sender,
                p = p,
                bypassed = abBypassed,
                hasOriginal = hasOriginal,
                loudnessDeltaDb = abLoudnessDeltaDb,
                onClick = onToggleAb,
                modifier = Modifier.weight(1f).height(ROW_H),
            )
            Box(Modifier.weight(1.45f).height(ROW_H).pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.changes.any { it.changedToDown() }) onBeforeSend()
                    }
                }
            }) {
                HoldToSend(model, p, device, sender, issues, actions::sendDetails, onPresets = onOpenDacTab,
                    modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/**
 * The notes of the USB HID 0x4B family DACs (Moondrop Dawn Pro 2, Kiwi Ears Allegro Mini, Moondrop Echo-A) under the controls: what a send does to the DAC and - on the Dawn
 * only - the explicit way back to the EQ index it was on. Unverified hardware notices appear in review builds only, never in stable releases.
 */
@Composable
private fun FamilyNotes(device: DeviceController) {
    val target = device.protocol
    if (!target.isFamily) return
    val dim = pal.textDim
    val review = Proven.channel == BuildChannel.PERF
    when {
        // the FreeDSP Mini: said in every build (the user has to know what it writes): with the write switch off it only reads, with it on it writes bands and the pre-gain to Custom EQ (slot 7) only
        target.moondrop?.writesBlocked == true -> Text(target.readOnlyIssue + ". HeadphonesShape PEQ reads the unit and logs what it holds (tag HspUsb); the DAC page shows its EQ slot and pre-gain.", color = dim, style = Type.small)
        target.moondrop?.freedspMini == true -> Text(UiText.Core(MoondropCatalog.FREEDSP_MINI_NOTICE).asString(), color = dim, style = Type.small)
        target.readOnly -> Unit
        target.echo != null -> Unit
        target.moondrop != null -> {
            (device.snapshot?.familyState as? FamilyState.Dawn)?.bankNotice?.let { Text(UiText.Core(it).asString(), color = dim, style = Type.small) }
            device.returnIndex?.let { index ->
                Text(stringResource(R.string.tune_returned_note, target.moondrop?.writableIndex ?: 0, index), color = dim, style = Type.small)
                AppButton(stringResource(R.string.tune_return_to_index, index), { device.returnToPreviousIndex() }, Modifier.fillMaxWidth().testTag("return_index"), enabled = !device.busy)
            }
        }
        // DUSK-SP (Moondrop gen 1): no text here at all (maintainer 11.11.2026): the foot button names the cable's preset ([Sender.presetFoot]) and the presets are buttons on the DAC page.
        target.gen1 != null -> Unit
        // Fosi Audio DS3: no line either (the foot button and the DAC page say what the unit plays; a review build names the gate through the read-only line above while it is read only)
        target.fosi != null -> Unit
        // Allegro Mini: verified on the phone 25.10.2026. The DSP designs its filters for 24 kHz and plays them at the stream rate, so HeadphonesShape PEQ writes for a 48 kHz stream (maintainer decision 25.10.2026).
        // The line follows the model's offered types: the Allegro Mini takes PEAK bands only, the JCally JM12 also low and high shelves.
        else -> Text(if (review) "${target.caps.bands} ${if (target.caps.types == setOf(FilterType.PEAK)) "PEAK bands" else "bands: peak, low shelf and high shelf"}, no preamp. HeadphonesShape PEQ assumes this DAC plays at 48 kHz; at 44.1 kHz every band sounds about 8 % lower. After SAVE the DAC reconnects; the send counts only after HeadphonesShape PEQ has read it back."
            else stringResource(R.string.tune_allegro_note),
            color = dim, style = Type.small)
    }
    if (device.verifyingSave) Text(stringResource(R.string.tune_verifying_save), color = dim, style = Type.small)
}

@Composable
private fun Header(
    model: AppModel,
    p: Profile?,
    device: DeviceController,
    sender: Sender,
    actions: TuneActions,
    onDac: Boolean,
    note: String? = null,
    slotTitle: String? = null,
    connectedHeadphone: AutoEqCatalog.Entry? = null,
    isDraft: Boolean = false,
    fromDac: Boolean = false,
    onPickHeadphones: () -> Unit = {},
    onOpenDacTab: () -> Unit = {},
    onHold: ((Boolean) -> Unit)? = null,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val press = remember { MutableInteractionSource() }
    val hold = rememberUpdatedState(onHold)
    LaunchedEffect(press) {
        press.interactions.collect { if (it is PressInteraction.Release || it is PressInteraction.Cancel) hold.value?.invoke(false) }
    }
    Row(Modifier.fillMaxWidth().height(Grid.ROW), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        if (p != null) {
            val title = slotTitle ?: if (isDraft) {
                p.name.ifBlank { connectedHeadphone?.name ?: device.protocol.caps.name }
            } else p.name
            val subtitle = when {
                onDac -> stringResource(R.string.tune_on_dac_marker)
                isDraft && p.name.isNotBlank() -> stringResource(R.string.tune_session_target_unsaved)
                isDraft && fromDac -> stringResource(R.string.tune_session_dac_custom)
                isDraft -> stringResource(R.string.tune_session_headphone_only)
                else -> stringResource(R.string.tune_on_dac_marker)
            }
            val subVisible = onDac || isDraft
            val subColor = if (onDac) c.accent else if (isDraft && fromDac) targetCurveColor(c.shadowAlpha > 0.5f) else c.textDim
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(Radii.M))
                    .combinedClickable(
                        interactionSource = press,
                        indication = LocalIndication.current,
                        onClick = { if (isDraft) onPickHeadphones() else actions.edit(p.id) },
                        onLongClick = if (onHold == null || note == null) null else ({ haptics.longPress(); onHold(true) }),
                    )
                    .padding(start = 6.dp, end = 4.dp)
                    .testTag("tune_name"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                    TabTitleBlock(
                        title = title,
                        subtitle = AnnotatedString(subtitle),
                        subtitleTag = "on_dac_marker",
                        subtitleColor = subColor,
                        subtitleAlpha = if (subVisible) 1f else 0f,
                        minTitleSp = 15,
                    )
                }
            }
        } else {
            TabTitleBlock(
                title = stringResource(R.string.tune_title),
                subtitle = AnnotatedString(""),
                subtitleAlpha = 0f,
                modifier = Modifier.weight(1f).padding(start = 6.dp),
            )
        }
        if (p != null) {
            HistoryButton(MaterialIcons.AutoMirrored.Rounded.Undo, "undo", stringResource(R.string.tune_undo), model.canUndo(p)) { sender.leaveAb { model.undo() } }
            val dirty = model.canRevertToSent(p) || (isDraft && p.bands.isNotEmpty())
            QuickSaveButton(dirty = dirty, onClick = { actions.quickSave(p) })
        }
        DacStatusPill(device = device, onClick = onOpenDacTab)
    }
}

@Composable
private fun QuickSaveButton(dirty: Boolean, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.S)
    Box(
        Modifier
            .size(48.dp)
            .clickable(
                indication = null,
                interactionSource = null,
                role = Role.Button,
                onClick = { haptics.tap(); onClick() },
            )
            .testTag("tune_quick_save"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(HEADER_CAPSULE_H)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, if (dirty) c.accent.copy(alpha = 0.55f) else c.track, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                MaterialIcons.Outlined.Save,
                contentDescription = stringResource(R.string.tune_quick_save),
                tint = if (dirty) c.accent else c.textDim,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun DacStatusPill(device: DeviceController, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val connected = device.link == Link.CONNECTED
    val label = if (connected) device.protocol.caps.name else stringResource(R.string.tune_dac_offline_pill)
    StatusLedPill(
        label = label,
        led = if (connected) StatusLedState.CONNECTED else StatusLedState.OFFLINE,
        modifier = Modifier.testTag("tune_dac_pill"),
        minWidth = 82.dp,
        maxWidth = 148.dp,
        textStyle = Type.label.copy(letterSpacing = 0.02.em),
        textColor = if (connected) c.text else c.textDim,
        onClick = { haptics.tap(); onClick() },
    )
}

/** UNDO in the header: equal-width capsule matching [QuickSaveButton] and [DacStatusPill] height. */
@Composable
private fun HistoryButton(icon: androidx.compose.ui.graphics.vector.ImageVector, name: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.S)
    Box(
        Modifier
            .size(48.dp)
            .clickable(
                indication = null,
                interactionSource = null,
                role = Role.Button,
                onClick = { if (enabled) { haptics.tap(); onClick() } else haptics.reject() },
            )
            .testTag("history_$name"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(HEADER_CAPSULE_H)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.track, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, description, tint = if (enabled) c.text else c.textMute, modifier = Modifier.size(20.dp))
        }
    }
}

/** USER slots, a well like the filter type row: the chosen slot (the one tapped, else the one playing) sits on the pill - orange
 * when it holds the profile on screen, white when it does not - and HOLD TO SEND writes it. A tap switches the DAC to the slot
 * and puts what it holds on the graph. KA15 shows the names read from the DAC (the slot number is
 * in the rename dialog); more than five unnamed slots (K13 R2R: USER1-10) show numbers in one row, the chosen one with
 * a small USER under its number. Long press = rename the slot (only where the DAC stores names). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlotRow(device: DeviceController, p: Profile, sender: Sender, editor: DacEditor, onDac: Boolean, modifier: Modifier = Modifier) {
    val c = pal
    val haptics = LocalHaptics.current
    val fiio = device.protocol.fiio
    val fosi = device.protocol.fosi
    val slots = device.pickerSlots
    if (slots.isEmpty()) return
    val labels = fiio?.slotLabels ?: fosi?.slotLabels.orEmpty()
    val names = if (fosi == null) (device.snapshot?.nativeState as? NativeState.Fiio)?.names.orEmpty()
        else remember(device.snapshot, slots) { slots.associateWith { device.slotName(it) ?: fosi.slotName(it) } }
    val target = device.chosenSlot
    // The chosen slot is a white pill (like MANUAL) when it does not hold the profile on screen (unsent edits, or another library
    // profile picked), orange when it does (ON DAC, or as last read or sent).
    val chosenHolds = onDac || (target != null && device.holds(target, p))
    val fill by animateColorAsState(if (chosenHolds) c.accent else c.fill, tween(220), label = "slot-fill")
    val ink by animateColorAsState(if (chosenHolds) c.onAccent else c.bg, tween(220), label = "slot-ink")
    // The slot playing now reads bright, the others dimmed (unknown right after a SnowSky plug-in: all bright).
    val playing = device.playingSlot
    var renaming by remember(device.protocol) { mutableStateOf<Int?>(null) }
    if (fiio != null) renaming?.let { slot ->
        RenameSlotDialog(labels[slot] ?: stringResource(R.string.tune_slot_fallback_label, slot), names[slot].orEmpty(),
            fiio.nameLength, { renaming = null }) { device.renameSlot(slot, it) }
    }
    val named = device.slotNames
    val numbers = !named && slots.size > 5
    val well = RoundedCornerShape(Radii.L)
    val pill = RoundedCornerShape(Radii.M)
    val idx = slots.indexOf(target)
    val atState = animateFloatAsState(idx.coerceAtLeast(0).toFloat(), label = "slot")
    SegmentTravel(atState, idx.coerceAtLeast(0))
    val ds3Names = if (fosi == null) null else remember(names, slots) {
        slots.map { names.getValue(it) }
    }
    SlotWell(modifier.fillMaxWidth().height(ROW_H).clip(well).background(c.track).sink(well).padding(Grid.INSET),
        slots.size, ds3Names, idx) { w ->
        if (idx >= 0) Box(
            Modifier
                .offset { IntOffset((w * atState.value).roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .lift(pill, Lift.RAISED)
                .background(fill, pill),
        )
        Row(Modifier.fillMaxSize()) {
            slots.forEachIndexed { i, slot ->
                val sel = slot == target
                val label = labels[slot] ?: stringResource(R.string.tune_slot_fallback_label, slot)
                val text = when {
                    named -> names[slot]?.takeIf { it.isNotBlank() } ?: label
                    numbers -> label.removePrefix("USER")
                    else -> label
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .pressStart(enabled = sender.sendingId == null && !sender.abBusy && !device.connecting && !device.renaming) { if (!sel) haptics.segPress(atState, i) }
                        .combinedClickable(
                            // DAC traffic never refuses a tap: the editor shows the slot at once and the DAC follows. Refused only while a send runs,
                            // during A/B, during the connect read and during a rename.
                            enabled = sender.sendingId == null && !sender.abBusy && !device.connecting && !device.renaming,
                            // A tap puts what the slot holds on the graph (also on the chosen slot: back from another profile).
                            // a new slot: the pair starts at the press ([pressStart]); the chosen one again only reads it back
                            onClick = {
                                if (sel) haptics.tap()
                                sender.leaveAb { restored ->
                                    if (restored) {
                                        if (!sel) haptics.segCommit(atState, i)
                                        editor.tapSlot(slot)
                                    }
                                }
                            },
                            onLongClick = if (device.canRenameSlot(slot) && !device.busy) ({ haptics.longPress(); renaming = slot }) else null,
                        )
                        .testTag("slot_$slot"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text, style = Type.segment, color = if (sel) ink else if (playing != null && slot != playing) c.textDim else c.text, maxLines = 1)
                    if (numbers && sel) Text(stringResource(R.string.tune_slot_user), style = Type.small, color = ink, maxLines = 1)
                    // Another slot holds the profile on screen: a short orange line under its name.
                    if (!sel && device.holds(slot, p)) Box(Modifier.padding(top = 4.dp).width(18.dp).height(3.dp).background(c.accent, RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

/** FiiO keeps its fixed row. Ten DS3 names use the scrolling well from PassTypeRow, with the same pill and touch targets. */
@Composable
private fun SlotWell(modifier: Modifier, count: Int, ds3Names: List<String>?, idx: Int, content: @Composable (Dp) -> Unit) {
    BoxWithConstraints(modifier) {
        val view = maxWidth
        if (ds3Names == null) {
            content(view / count)
            return@BoxWithConstraints
        }
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val widest = remember(ds3Names, measurer, density) {
            val px = ds3Names.maxOf { measurer.measure(it, Type.segment, maxLines = 1, softWrap = false).size.width }
            with(density) { px.toDp() } + TYPE_CELL_PAD * 2
        }
        val w = maxOf(view / count, 48.dp, widest)
        val scroll = rememberScrollState()
        LaunchedEffect(idx, w, view, density) {
            if (idx < 0) return@LaunchedEffect
            val start = with(density) { (w * idx).roundToPx() }
            val end = with(density) { (w * (idx + 1) - view).roundToPx() }
            if (start < scroll.value) scroll.animateScrollTo(start)
            else if (end > scroll.value) scroll.animateScrollTo(end)
        }
        Box(Modifier.horizontalScroll(scroll).width(w * count).fillMaxHeight()) { content(w) }
    }
}

/** FiiO counts A-Z and 0-9 characters. */
@Composable
private fun RenameSlotDialog(label: String, current: String, length: Int, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    val valid = name != current && name.isNotEmpty()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radii.L),
        containerColor = pal.surface2,
        titleContentColor = pal.text,
        textContentColor = pal.textDim,
        title = { Text(stringResource(R.string.tune_rename_title, label), style = Type.rowName) },
        text = {
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = FiioCodec.slotName(it, length) },
                label = { Text(stringResource(R.string.tune_rename_field_label, length)) },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                ),
                shape = RoundedCornerShape(Radii.M),
                modifier = Modifier.fillMaxWidth().testTag("slot_name"),
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = valid,
                onClick = { onDismiss(); onRename(name) },
                modifier = Modifier.testTag("slot_rename_confirm"),
            ) { Text(stringResource(R.string.action_rename), style = Type.segment, color = if (valid) pal.accent else pal.textMute) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), style = Type.segment, color = pal.textDim) }
        },
    )
}

/** While the preview of EQ simplified is held: "SIMPLIFIED 10 TO 8 BANDS" over "MAX DIFFERENCE 0.6 dB", in the graph notice's place and look (owner's pick 08.12.2026, "Dwie krzywe"). */
@Composable
private fun SimplifiedPill(s: Sender.OnDacSimplified, modifier: Modifier) {
    val note = simplifiedNote(s) ?: return
    // two lines: the band counts, then the difference (a wrap of its own put "dB" alone on the second line)
    val text = note + "\n" + stringResource(R.string.simplified_preview_max, oneDecimalDb(s.info.maxErrorDb))
    Text(
        text,
        style = Type.label,
        color = pal.text,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(Radii.L))
            .background(pal.surface2.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("simplified_preview"),
    )
}

/** [AppModel.graphNotice] on the graph: 1.5 s fully visible, then a light fade; touches pass through to the graph. */
@Composable
private fun GraphNotice(model: AppModel, modifier: Modifier) {
    val notice = model.graphNotice ?: return
    val alpha = remember(notice) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(notice) {
        kotlinx.coroutines.delay(1500)
        alpha.animateTo(0f, tween(450))
        if (model.graphNotice === notice) model.graphNotice = null
    }
    Text(
        notice.first.asString(),
        style = Type.label,
        color = pal.text,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .alpha(alpha.value)
            .clip(RoundedCornerShape(Radii.L))
            .background(pal.surface2.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("graph_notice"),
    )
}

/** Dual-card source headphone & target/model selector anchored near the thumb zone. */
@Composable
private fun PairCardsRow(
    headphoneName: String,
    targetName: String,
    onPickHeadphones: () -> Unit,
    onPickTarget: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val dark = c.shadowAlpha > 0.5f
    val origTint = originalCurveColor(dark)
    val targTint = targetCurveColor(dark)
    val shape = RoundedCornerShape(Radii.M)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(
            Modifier
                .weight(1f)
                .clip(shape)
                .background(c.surface)
                .clickable { haptics.tap(); onPickHeadphones() }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("pair_headphones"),
        ) {
            Text(stringResource(R.string.tune_your_headphones), style = Type.small, color = c.textDim, maxLines = 1)
            Spacer(Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(origTint))
                Text(headphoneName, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(MaterialIcons.Rounded.ExpandMore, null, tint = c.textDim, modifier = Modifier.size(16.dp))
            }
        }
        Column(
            Modifier
                .weight(1f)
                .clip(shape)
                .background(c.surface)
                .clickable { haptics.tap(); onPickTarget() }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("pair_target"),
        ) {
            Text(stringResource(R.string.tune_simulate_target), style = Type.small, color = c.textDim, maxLines = 1)
            Spacer(Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(targTint))
                Text(targetName, style = Type.segment, color = targTint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(MaterialIcons.Rounded.ExpandMore, null, tint = c.textDim, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Morph / Strength slider (0..100%) + Tone Tilt toggle + live Preamp Auto / Clipping assist chip. */
@Composable
private fun AssistBar(
    model: AppModel,
    p: Profile,
    sender: Sender,
    morphPct: Int,
    enabled: Boolean,
    showToneTilt: Boolean,
    toneActive: Boolean,
    onToggleToneTilt: () -> Unit,
    onMorphPctChange: (Int) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    val auto = p.preampDb == null
    val autoDb = remember(p.bands, model.protocol) { runCatching { model.shownPreamp(p.copy(preampDb = null)) }.getOrNull() }
    val db = if (auto) autoDb else p.preampDb?.let { model.protocol.heldPreamp(it) }
    val peakDb = remember(p.bands, model.protocol.shelfForm) {
        Dsp.responseDb(p.bands, model.protocol.shelfForm, Dsp.DISPLAY_GRID).maxOrNull() ?: 0.0
    }
    val clipDb = if (!auto && db != null) peakDb + db else 0.0
    val isClipping = clipDb > 0.05
    val chipText = when {
        isClipping -> stringResource(R.string.tune_preamp_clip_chip, oneDecimalDb(clipDb))
        auto && db != null -> stringResource(R.string.tune_preamp_auto_chip, Param.PREAMP.number(db, model.protocol.preampStep == 1.0))
        db != null -> stringResource(R.string.tune_preamp_manual_chip, Param.PREAMP.number(db, model.protocol.preampStep == 1.0))
        else -> stringResource(R.string.tune_preamp_auto)
    }
    val strengthLabel = stringResource(R.string.tune_strength_label)
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(c.surface)
            .padding(start = 10.dp, end = 6.dp)
            .testTag("assist_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(strengthLabel, style = Type.small, color = c.textDim, maxLines = 1)
        ParamStepButton(
            icon = MaterialIcons.Rounded.Remove,
            description = stringResource(R.string.tune_step_decrease, strengthLabel),
            enabled = enabled && morphPct > 0,
            tag = "morph_step_minus",
            width = 32.dp,
            verticalPad = 7.dp,
            iconSize = 14.dp,
            onClick = {
                val next = (morphPct - 1).coerceIn(0, 100)
                if (next == morphPct) haptics.reject() else { haptics.tap(); onMorphPctChange(next) }
            },
        )
        val morphSliderState = remember { SliderState(value = morphPct.toFloat(), trackRange = 0f..100f) }
        morphSliderState.value = morphPct.toFloat()
        Slider(
            state = morphSliderState,
            onValueChange = {
                morphSliderState.value = it
                onMorphPctChange(it.roundToInt().coerceIn(0, 100))
            },
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = c.fill,
                activeTrackColor = c.accent,
                inactiveTrackColor = c.track,
            ),
            modifier = Modifier.weight(1f).testTag("morph_slider"),
        )
        ParamStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_step_increase, strengthLabel),
            enabled = enabled && morphPct < 100,
            tag = "morph_step_plus",
            width = 32.dp,
            verticalPad = 7.dp,
            iconSize = 14.dp,
            onClick = {
                val next = (morphPct + 1).coerceIn(0, 100)
                if (next == morphPct) haptics.reject() else { haptics.tap(); onMorphPctChange(next) }
            },
        )
        Text("${morphPct}%", style = Type.small, color = c.text, maxLines = 1, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        Box(
            Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .fillMaxHeight()
                .clickable(enabled = p.bands.isNotEmpty()) {
                    haptics.segTap()
                    onToggleToneTilt()
                }
                .testTag("tone_tilt_toggle"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(Radii.S))
                    .background(if (showToneTilt || toneActive) c.accent.copy(alpha = 0.2f) else c.surface2)
                    .border(1.dp, if (showToneTilt || toneActive) c.accent else c.grid, RoundedCornerShape(Radii.S))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            ) {
                Text(
                    stringResource(R.string.tune_tone_chip),
                    style = Type.small,
                    color = if (showToneTilt || toneActive) c.accent else c.textDim,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Box(
            Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .fillMaxHeight()
                .clickable(enabled = enabled && (autoDb != null || isClipping)) {
                    haptics.segTap()
                    sender.leaveAb {
                        if (isClipping) model.setPreampAuto(true)
                        else model.setPreampAuto(!auto)
                    }
                }
                .testTag("assist_preamp_chip"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(Radii.S))
                    .background(if (isClipping) c.accent.copy(alpha = 0.22f) else c.surface2)
                    .border(1.dp, if (isClipping) c.accent else c.grid, RoundedCornerShape(Radii.S))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            ) {
                Text(
                    chipText,
                    style = Type.small,
                    color = if (isClipping) c.accent else if (auto) c.accent else c.text,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** Expandable 3-band macro Tone Tilt (Bass warmth / Vocals mid / Air treble) layered cleanly over active bands. */
@Composable
private fun ToneTiltPanel(
    bassDb: Double,
    vocalsDb: Double,
    airDb: Double,
    enabled: Boolean,
    onChange: (bassDb: Double, vocalsDb: Double, airDb: Double) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    val dirty = abs(bassDb) >= 0.05 || abs(vocalsDb) >= 0.05 || abs(airDb) >= 0.05

    @Composable
    fun TiltRow(label: String, valueDb: Double, tag: String, onSlide: (Double) -> Unit) {
        val snap: (Float) -> Double = { raw ->
            ((raw / ToneTilt.STEP_DB).roundToInt() * ToneTilt.STEP_DB).coerceIn(ToneTilt.MIN_DB, ToneTilt.MAX_DB)
        }
        val stepTilt: (Int) -> Unit = { dir ->
            val next = (valueDb + dir * ToneTilt.STEP_DB).coerceIn(ToneTilt.MIN_DB, ToneTilt.MAX_DB)
            val quantized = (next / ToneTilt.STEP_DB).roundToInt() * ToneTilt.STEP_DB
            if (quantized == valueDb) haptics.reject() else { haptics.tap(); onSlide(quantized) }
        }
        val formatted = if (abs(valueDb) < 0.05) "0.0"
        else String.format(java.util.Locale.US, "%+.1f", valueDb)
        Row(
            Modifier.fillMaxWidth().height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                label,
                style = Type.small,
                color = c.textDim,
                maxLines = 1,
                modifier = Modifier.width(62.dp),
            )
            ParamStepButton(
                icon = MaterialIcons.Rounded.Remove,
                description = stringResource(R.string.tune_step_decrease, label),
                enabled = enabled && valueDb > ToneTilt.MIN_DB + 1e-6,
                tag = "${tag}_minus",
                width = 28.dp,
                verticalPad = 4.dp,
                iconSize = 14.dp,
                onClick = { stepTilt(-1) },
            )
            val tiltSliderState = remember {
                SliderState(value = valueDb.toFloat(), trackRange = ToneTilt.MIN_DB.toFloat()..ToneTilt.MAX_DB.toFloat())
            }
            tiltSliderState.value = valueDb.toFloat()
            Slider(
                state = tiltSliderState,
                onValueChange = {
                    tiltSliderState.value = it
                    onSlide(snap(it))
                },
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = c.fill,
                    activeTrackColor = c.accent,
                    inactiveTrackColor = c.track,
                ),
                modifier = Modifier.weight(1f).testTag(tag),
            )
            ParamStepButton(
                icon = MaterialIcons.Rounded.Add,
                description = stringResource(R.string.tune_step_increase, label),
                enabled = enabled && valueDb < ToneTilt.MAX_DB - 1e-6,
                tag = "${tag}_plus",
                width = 28.dp,
                verticalPad = 4.dp,
                iconSize = 14.dp,
                onClick = { stepTilt(+1) },
            )
            Text(
                "$formatted dB",
                style = Type.small,
                color = if (abs(valueDb) >= 0.05) c.accent else c.textDim,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.width(50.dp),
            )
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .lift(shape)
            .clip(shape)
            .background(c.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("tone_tilt_panel"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TiltRow(stringResource(R.string.tune_tone_bass), bassDb, "tilt_bass") { onChange(it, vocalsDb, airDb) }
        TiltRow(stringResource(R.string.tune_tone_vocals), vocalsDb, "tilt_vocals") { onChange(bassDb, it, airDb) }
        TiltRow(stringResource(R.string.tune_tone_air), airDb, "tilt_air") { onChange(bassDb, vocalsDb, it) }
        if (dirty) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    stringResource(R.string.tune_tone_reset),
                    style = Type.small,
                    color = c.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radii.S))
                        .clickable(enabled = enabled) {
                            haptics.tap()
                            onChange(0.0, 0.0, 0.0)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("tilt_reset"),
                )
            }
        }
    }
}

/** Segmented toggle between visual Mixer (N bands) and Precision PEQ editor. */
@Composable
private fun EqModeSwitch(bandCount: Int, mode: EqEditMode, onModeChange: (EqEditMode) -> Unit) {
    val c = pal
    val well = RoundedCornerShape(Radii.L)
    val pill = RoundedCornerShape(Radii.M)
    val modes = EqEditMode.entries
    val idx = modes.indexOf(mode).coerceAtLeast(0)
    val atState = animateFloatAsState(idx.toFloat(), label = "eqMode")
    SegmentTravel(atState, idx)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(well)
            .background(c.track)
            .sink(well)
            .padding(Grid.INSET)
            .testTag("eq_mode_switch"),
    ) {
        val w = maxWidth / modes.size
        Box(
            Modifier
                .offset { IntOffset((w * atState.value).roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .lift(pill, Lift.RAISED)
                .background(c.accent, pill),
        )
        Row(Modifier.fillMaxSize()) {
            modes.forEach { m ->
                val sel = m == mode
                val label = if (m == EqEditMode.MIXER) stringResource(R.string.tune_mode_mixer, bandCount) else stringResource(R.string.tune_mode_peq)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .clickable { if (!sel) onModeChange(m) }
                        .testTag("eq_mode_${m.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = Type.segment, color = if (sel) c.onAccent else c.textDim, maxLines = 1)
                }
            }
        }
    }
}

private fun compactFreqLabel(hz: Double): String = when {
    hz >= 1000.0 -> {
        val k = hz / 1000.0
        if (abs(k - k.roundToInt()) < 0.05) "${k.roundToInt()}k" else String.format(java.util.Locale.US, "%.1fk", k)
    }
    else -> "${hz.roundToInt()}"
}

private fun filterShortTag(type: FilterType): String = when (type) {
    FilterType.PEAK -> "PK"
    FilterType.LOW_SHELF -> "LS"
    FilterType.HIGH_SHELF -> "HS"
    FilterType.HIGH_PASS -> "HP"
    FilterType.LOW_PASS -> "LP"
    FilterType.BAND_PASS -> "BP"
    FilterType.ALL_PASS -> "AP"
    FilterType.NOTCH -> "NT"
    FilterType.BAND_STOP -> "BS"
}

/** Shown when the active headphone/DAC session has no EQ bands yet: invites choosing a target/model or adding a band manually. */
@Composable
private fun EmptySessionEqCard(onPickTarget: () -> Unit, onAddBand: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    Column(
        Modifier
            .fillMaxWidth()
            .lift(shape)
            .clip(shape)
            .background(c.surface)
            .padding(14.dp)
            .testTag("empty_session_eq"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.tune_empty_bands_title), style = Type.rowName, color = c.text)
        Text(stringResource(R.string.tune_empty_bands_detail), style = Type.small, color = c.textDim)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                stringResource(R.string.tune_simulate_target),
                onClick = { haptics.tap(); onPickTarget() },
                modifier = Modifier.weight(1f).testTag("empty_pick_target"),
                primary = true,
            )
            AppButton(
                stringResource(R.string.tune_empty_bands_add),
                onClick = { haptics.tap(); onAddBand() },
                modifier = Modifier.weight(1f).testTag("empty_add_band"),
            )
        }
    }
}

/**
 * Bipolar vertical graphic mixer sorted from lowest to highest frequency:
 * dashed 0 dB centerline, orange fill above 0 dB, cool blue fill below 0 dB,
 * vertical drag with GainFeel haptics and double-tap to reset to 0 dB.
 */
@Composable
private fun BipolarVerticalMixer(
    model: AppModel,
    p: Profile,
    sender: Sender,
    actions: TuneActions,
    enabled: Boolean,
    onManualEdit: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val dark = c.shadowAlpha > 0.5f
    val negColor = originalCurveColor(dark)
    val sorted = remember(p.bands) { p.bands.mapIndexed { idx, band -> idx to band }.sortedBy { it.second.freqHz } }
    val selOrig = model.selectedBand.coerceIn(0, (p.bands.size - 1).coerceAtLeast(0))
    val selBand = p.bands.getOrNull(selOrig)
    val scroll = rememberScrollState()
    val shape = RoundedCornerShape(Radii.L)
    val profState = rememberUpdatedState(p)
    val manualState = rememberUpdatedState(onManualEdit)

    Column(
        Modifier
            .fillMaxWidth()
            .lift(shape)
            .clip(shape)
            .background(c.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("bipolar_mixer"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selBand != null) {
                val summary = if (!selBand.enabled) {
                    stringResource(R.string.tune_band_muted)
                } else {
                    "${Fmt.freq(selBand.freqHz)} Hz · ${Fmt.gain(selBand.gainDb)} dB · ${filterShortTag(selBand.type)}"
                }
                Text(summary, style = Type.small, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
            }
            val canRestoreProfile = !model.isDraft(p) && model.canRevertToSent(p)
            val canZeroBands = model.hasNonFlatEq(p)
            if (canRestoreProfile) {
                val chipShape = RoundedCornerShape(Radii.S)
                Text(
                    text = stringResource(R.string.tune_mixer_restore),
                    style = Type.small,
                    color = c.accent,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(chipShape)
                        .background(c.accent.copy(alpha = 0.14f))
                        .clickable(enabled = enabled, role = Role.Button) {
                            haptics.tap()
                            manualState.value()
                            sender.leaveAb { actions.revertToSent(profState.value) }
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("mixer_restore_profile"),
                )
            }
            if (canZeroBands) {
                val chipShape = RoundedCornerShape(Radii.S)
                Text(
                    text = stringResource(R.string.tune_mixer_zero),
                    style = Type.small,
                    color = c.textDim,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(chipShape)
                        .background(c.surface2)
                        .clickable(enabled = enabled, role = Role.Button) {
                            haptics.centre()
                            manualState.value()
                            sender.leaveAb { model.zeroAllBands(profState.value.id) }
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("mixer_zero_all"),
                )
            } else if (!canRestoreProfile) {
                Text(stringResource(R.string.tune_mixer_double_tap), style = Type.small, color = c.textDim, maxLines = 1)
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(128.dp)) {
                val fitsAll = sorted.size <= 10
                val colW = if (fitsAll) maxWidth / sorted.size.coerceAtLeast(1) else 34.dp
                Row(
                    Modifier
                        .then(if (fitsAll) Modifier.fillMaxWidth() else Modifier.horizontalScroll(scroll))
                        .fillMaxHeight(),
                ) {
                    sorted.forEach { (origIdx, band) ->
                        val isSel = origIdx == selOrig
                        val gainLocked = !enabled || band.type.isPass || !band.enabled
                        val gainScale = remember(band.type, model.protocol.caps) { Param.GAIN.scaleFor(model.protocol.caps, band.type)!! }
                        val lo = gainScale.min
                        val hi = gainScale.max
                        val rangeSpan = (hi - lo).coerceAtLeast(1.0)
                        val zeroFrac = ((0.0 - lo) / rangeSpan).toFloat().coerceIn(0f, 1f)
                        val valFrac = ((band.gainDb - lo) / rangeSpan).toFloat().coerceIn(0f, 1f)
                        val gainValState = rememberUpdatedState(band.gainDb)
                        Column(
                            Modifier
                                .width(colW)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(Radii.S))
                                .then(if (isSel) Modifier.background(c.surface2.copy(alpha = 0.72f)) else Modifier)
                                .padding(vertical = 3.dp, horizontal = 1.dp)
                                .testTag("mixer_band_$origIdx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (!band.enabled) "--" else if (abs(band.gainDb) < 0.05) "0" else String.format(java.util.Locale.US, "%+.1f", band.gainDb),
                                style = Type.small.copy(fontSize = 9.sp, lineHeight = 12.sp),
                                color = if (!band.enabled) c.textMute else if (isSel) c.accent else if (band.gainDb > 0.05) c.accent.copy(alpha = 0.9f) else if (band.gainDb < -0.05) negColor else c.textDim,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .pointerInput(origIdx, band.id, enabled) {
                                        detectTapGestures(
                                            onTap = {
                                                haptics.tap()
                                                model.selectBand(origIdx)
                                            },
                                            onDoubleTap = {
                                                if (!gainLocked) {
                                                    haptics.centre()
                                                    manualState.value()
                                                    sender.leaveAb {
                                                        model.selectBand(origIdx)
                                                        model.transformBandIfCurrent(profState.value.id, origIdx, band.id) { it.copy(gainDb = 0.0) }
                                                    }
                                                } else {
                                                    haptics.reject()
                                                }
                                            },
                                        )
                                    }
                                    .then(
                                        if (gainLocked) Modifier
                                        else Modifier
                                            .holdsPager(pagerLock)
                                            .pointerInput(profState.value.id, origIdx, band.id, lo, hi) {
                                                val feel = GainFeel(haptics, gainScale)
                                                var acc = gainValState.value
                                                var speed = 0f
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        haptics.grab()
                                                        model.selectBand(origIdx)
                                                        manualState.value()
                                                        acc = gainValState.value
                                                        speed = 0f
                                                        feel.start(acc)
                                                    },
                                                    onVerticalDrag = { ch, dy ->
                                                        ch.consume()
                                                        val hPx = size.height.toFloat().coerceAtLeast(40f)
                                                        val deltaDb = (-dy / hPx) * rangeSpan
                                                        val dt = (ch.uptimeMillis - ch.previousUptimeMillis).coerceAtLeast(1L).toFloat()
                                                        speed = 0.6f * speed + 0.4f * (abs(dy) / density / dt)
                                                        val raw = acc + deltaDb
                                                        acc = raw.coerceIn(lo, hi)
                                                        val quantized = gainScale.quantize(acc)
                                                        if (quantized != gainValState.value) {
                                                            sender.leaveAb {
                                                                model.transformBandIfCurrent(profState.value.id, origIdx, band.id) { it.copy(gainDb = quantized) }
                                                            }
                                                        }
                                                        feel.move(quantized, raw < lo || raw > hi, speed)
                                                    },
                                                )
                                            },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val padV = 5.dp.toPx()
                                    val trackTop = padV
                                    val trackBot = (h - padV).coerceAtLeast(trackTop + 8f)
                                    val trackH = trackBot - trackTop
                                    val cx = w / 2f
                                    val trackW = 5.dp.toPx()

                                    // Background vertical rail
                                    drawRoundRect(
                                        color = c.track,
                                        topLeft = Offset(cx - trackW / 2f, trackTop),
                                        size = androidx.compose.ui.geometry.Size(trackW, trackH),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackW / 2f),
                                    )
                                    // Dashed 0 dB center baseline
                                    val zeroY = trackBot - zeroFrac * trackH
                                    drawLine(
                                        color = c.grid.copy(alpha = 0.85f),
                                        start = Offset(4.dp.toPx(), zeroY),
                                        end = Offset(w - 4.dp.toPx(), zeroY),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()), 0f),
                                    )
                                    val valY = trackBot - valFrac * trackH
                                    if (band.enabled && abs(valY - zeroY) > 1.5f) {
                                        val barTop = minOf(valY, zeroY)
                                        val barH = abs(valY - zeroY)
                                        val fillColor = if (band.gainDb >= 0.0) c.accent else negColor
                                        drawRoundRect(
                                            color = fillColor,
                                            topLeft = Offset(cx - trackW / 2f, barTop),
                                            size = androidx.compose.ui.geometry.Size(trackW, barH),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackW / 2f),
                                        )
                                    }
                                    // Thumb handle
                                    val thumbW = if (isSel) 15.dp.toPx() else 12.dp.toPx()
                                    val thumbH = if (isSel) 9.dp.toPx() else 7.dp.toPx()
                                    drawRoundRect(
                                        color = if (!band.enabled) c.textMute else if (isSel) c.fill else c.text.copy(alpha = 0.9f),
                                        topLeft = Offset(cx - thumbW / 2f, valY - thumbH / 2f),
                                        size = androidx.compose.ui.geometry.Size(thumbW, thumbH),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                                    )
                                }
                            }
                            Text(
                                text = compactFreqLabel(band.freqHz),
                                style = Type.small.copy(fontSize = 9.sp, lineHeight = 12.sp),
                                color = if (isSel) c.text else c.textDim,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = filterShortTag(band.type),
                                style = Type.small.copy(fontSize = 8.5.sp, lineHeight = 12.sp),
                                color = if (isSel) c.accent else c.textMute,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Precision PEQ editor:
 * 1) Hold − (450 ms) | 1..N band pills (2x5 layout when > 8 bands, double-tap to mute) | Hold + (450 ms)
 * 2) Active band summary + Mute button + Filter type bar
 * 3) Compact FREQ | GAIN | Q | PREAMP parameter tab bar + active RelSlider / PreampBar
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PrecisionPeqPanel(
    model: AppModel,
    p: Profile,
    sender: Sender,
    actions: TuneActions,
    enabled: Boolean,
    activeParam: Param,
    onParamChange: (Param) -> Unit,
    onManualEdit: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val bands = p.bands
    val selIdx = model.selectedBand.coerceIn(0, (bands.size - 1).coerceAtLeast(0))
    val band = bands.getOrNull(selIdx) ?: return
    val shape = RoundedCornerShape(Radii.L)
    val pill = RoundedCornerShape(Radii.M)
    val canDelete = enabled && (bands.size > 1 || model.isDraft(p))
    val canAdd = enabled && bands.size < model.maxBands
    var holdHint by remember { mutableStateOf<String?>(null) }
    val minusHint = stringResource(R.string.tune_hold_minus_hint)
    val plusHint = stringResource(R.string.tune_hold_plus_hint)
    LaunchedEffect(holdHint) {
        if (holdHint != null) {
            kotlinx.coroutines.delay(1700)
            holdHint = null
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .lift(shape)
            .clip(shape)
            .background(c.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("precision_peq_panel"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 1. Flanked band selector: Hold − on left, 48x48 dp band pills (scrolls when >4) in middle, Hold + on right
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val stripScroll = rememberScrollState()
            val density = LocalDensity.current
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HoldBandActionButton(
                    icon = MaterialIcons.Rounded.Remove,
                    contentDescription = stringResource(R.string.tune_delete_band),
                    enabled = canDelete,
                    tag = "peq_hold_delete",
                    onQuickTap = { holdHint = minusHint },
                    onHoldComplete = {
                        onManualEdit()
                        sender.leaveAb { model.deleteBand(selIdx) }
                    },
                )
                BoxWithConstraints(Modifier.weight(1f).height(48.dp)) {
                    val count = bands.size.coerceAtLeast(1)
                    val spacing = 4.dp
                    val view = maxWidth
                    val cellW = maxOf((view - spacing * (count - 1)) / count, 48.dp)
                    val needScroll = cellW * count + spacing * (count - 1) > view + 0.5.dp
                    LaunchedEffect(selIdx, cellW, view, density) {
                        if (!needScroll) return@LaunchedEffect
                        val step = cellW + spacing
                        val start = with(density) { (step * selIdx).roundToPx() }
                        val end = with(density) { (step * (selIdx + 1) - spacing - view).roundToPx() }
                        if (start < stripScroll.value) stripScroll.animateScrollTo(start)
                        else if (end > stripScroll.value) stripScroll.animateScrollTo(end)
                    }
                    Row(
                        Modifier
                            .then(if (needScroll) Modifier.horizontalScroll(stripScroll) else Modifier.fillMaxWidth())
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        bands.forEachIndexed { idx, b ->
                            val sel = idx == selIdx
                            Box(
                                Modifier
                                    .then(if (needScroll) Modifier.width(cellW) else Modifier.weight(1f).widthIn(min = 48.dp))
                                    .fillMaxHeight()
                                    .combinedClickable(
                                        enabled = enabled,
                                        onClick = {
                                            haptics.tap()
                                            model.selectBand(idx)
                                        },
                                        onDoubleClick = {
                                            haptics.segTap()
                                            onManualEdit()
                                            sender.leaveAb { model.toggleBypass(idx) }
                                        },
                                        onLongClick = {
                                            haptics.longPress()
                                            model.selectBand(idx)
                                            actions.band(idx)
                                        },
                                    )
                                    .testTag("chip_${idx + 1}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 4.dp)
                                        .clip(pill)
                                        .then(
                                            when {
                                                sel && b.enabled -> Modifier.background(c.accent, pill)
                                                !b.enabled -> Modifier.background(c.track, pill).border(1.5.dp, if (sel) c.accent else c.textMute, pill)
                                                else -> Modifier.background(c.track, pill)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        style = Type.segment,
                                        color = when {
                                            sel && b.enabled -> c.onAccent
                                            !b.enabled && sel -> c.accent
                                            !b.enabled -> c.textMute
                                            else -> c.text
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                HoldBandActionButton(
                    icon = MaterialIcons.Rounded.Add,
                    contentDescription = stringResource(R.string.tune_add_band),
                    enabled = canAdd,
                    tag = "peq_hold_add",
                    onQuickTap = { holdHint = plusHint },
                    onHoldComplete = {
                        onManualEdit()
                        sender.leaveAb { model.addBand() }
                    },
                )
            }
        }

        // 2. Band info (or temporary Hold −/+ feedback) + Mute toggle + Filter type strip
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = holdHint ?: "#${selIdx + 1} · ${filterShortTag(band.type)} · ${Fmt.freq(band.freqHz)} Hz · ${Fmt.gain(band.gainDb)} dB · Q ${Fmt.q(band.q)}",
                style = Type.small,
                color = when {
                    holdHint != null -> c.accent
                    band.enabled -> c.text
                    else -> c.textMute
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(Radii.S))
                    .background(if (band.enabled) c.surface2 else c.accent.copy(alpha = 0.22f))
                    .border(1.dp, if (band.enabled) c.grid else c.accent, RoundedCornerShape(Radii.S))
                    .clickable(enabled = enabled) {
                        haptics.segTap()
                        onManualEdit()
                        sender.leaveAb { model.toggleBypass(selIdx) }
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("peq_mute_band"),
            ) {
                Text(
                    if (band.enabled) stringResource(R.string.tune_band_active) else stringResource(R.string.tune_band_muted),
                    style = Type.small,
                    color = if (band.enabled) c.textDim else c.accent,
                    maxLines = 1,
                )
            }
        }

        CompactFilterRow(model = model, type = band.type, enabled = enabled && band.enabled, onManualEdit = onManualEdit)

        // 3. Single parameter tab strip (FREQ | GAIN | Q | PREAMP)
        val params = listOf(Param.FREQ, Param.GAIN, Param.Q, Param.PREAMP)
        Row(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(pill)
                .background(c.track)
                .padding(1.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            params.forEach { param ->
                val sel = param == activeParam
                val locked = param == Param.GAIN && band.type.isPass
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(Radii.S))
                        .background(if (sel) c.surface2 else Color.Transparent)
                        .clickable {
                            haptics.segTap()
                            onParamChange(param)
                        }
                        .testTag("peq_param_${param.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        param.label.asString(),
                        style = Type.small,
                        color = when {
                            locked -> c.textMute
                            sel -> c.accent
                            else -> c.textDim
                        },
                        maxLines = 1,
                    )
                }
            }
        }

        // 4. Active value readout + RelSlider / PreampBar
        if (activeParam == Param.PREAMP) {
            val auto = p.preampDb == null
            val autoDb = runCatching { model.shownPreamp(p.copy(preampDb = null)) }.getOrNull()
            val db = if (auto) autoDb else p.preampDb?.let { stored ->
                when {
                    !model.protocol.preampFits(p.bands, stored) -> stored
                    model.protocol.usesWalkPlayRules -> model.shownPreamp(p)
                    else -> model.protocol.heldPreamp(stored)
                }
            }
            val preampLive = !auto && db != null && !sender.bypassed && !sender.abBusy
            val hs = model.protocol.shelfOffset(p.bands)
            val preampLo = model.protocol.preampMin - hs
            val preampHi = model.protocol.preampMax - hs
            val stepPreamp: (Int) -> Unit = { dir ->
                if (preampLive) {
                    val step = model.protocol.preampStep
                    val rawNext = (db + dir * step).coerceIn(preampLo, preampHi)
                    val next = io.github.tom3k5.headphonesshapepeq.core.Preamp.floorTo(rawNext, step).coerceIn(preampLo, preampHi)
                    if (next == db) haptics.reject()
                    else {
                        haptics.tap()
                        sender.leaveAb { model.setPreamp(next) }
                    }
                } else {
                    haptics.reject()
                }
            }
            Row(
                Modifier.fillMaxWidth().height(ROW_H),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .width(VALUE_W - Grid.TEXT)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(Radii.S))
                        .clickable(enabled = !auto && db != null) { actions.value(Param.PREAMP) }
                        .testTag("value_preamp"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    StackedValue(
                        UiText.Core(model.protocol.preampLabel).asString(),
                        db?.let { Param.PREAMP.number(it, model.protocol.preampStep == 1.0) } ?: "--",
                        if (db != null) Param.PREAMP.unit else "",
                        if (auto) c.textDim else c.text,
                    )
                }
                ParamStepButton(
                    icon = MaterialIcons.Rounded.Remove,
                    description = stringResource(R.string.tune_step_decrease, Param.PREAMP.label.asString()),
                    enabled = preampLive && db > preampLo + 1e-6,
                    tag = "peq_step_minus",
                    onClick = { stepPreamp(-1) },
                )
                PreampBar(model, p, db, auto, autoDb != null, sender, Modifier.weight(1f).fillMaxHeight())
                ParamStepButton(
                    icon = MaterialIcons.Rounded.Add,
                    description = stringResource(R.string.tune_step_increase, Param.PREAMP.label.asString()),
                    enabled = preampLive && db < preampHi - 1e-6,
                    tag = "peq_step_plus",
                    onClick = { stepPreamp(+1) },
                )
            }
        } else {
            val locked = (activeParam == Param.GAIN && band.type.isPass) || !band.enabled
            val live = enabled && !locked
            val value = activeParam.of(band)
            val gainStep = if (activeParam == Param.GAIN && band.type == FilterType.HIGH_SHELF) model.protocol.highShelfStepDb else null
            val scale = remember(activeParam, band.type, model.protocol.caps) {
                activeParam.scaleFor(model.protocol.caps, band.type)!!
            }
            val stepBand: (Int) -> Unit = { dir ->
                val next = activeParam.stepBy(value, dir, scale, gainStep)
                if (next == value) haptics.reject()
                else {
                    haptics.tap()
                    onManualEdit()
                    sender.leaveAb {
                        model.transformBandIfCurrent(p.id, selIdx, band.id) { activeParam.set(it, next) }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (locked) 0.45f else 1f)
                    .height(ROW_H),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .width(VALUE_W - Grid.TEXT)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(Radii.S))
                        .clickable(enabled = live) { actions.value(activeParam) }
                        .testTag("value_${activeParam.name.lowercase()}"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    StackedValue(activeParam.label.asString(), activeParam.number(value), activeParam.unit, c.text)
                }
                ParamStepButton(
                    icon = MaterialIcons.Rounded.Remove,
                    description = stringResource(R.string.tune_step_decrease, activeParam.label.asString()),
                    enabled = live && value > scale.min + 1e-6,
                    tag = "peq_step_minus",
                    onClick = { stepBand(-1) },
                )
                RelSlider(
                    param = activeParam,
                    value = value,
                    onChange = { next ->
                        onManualEdit()
                        sender.leaveAb {
                            model.transformBandIfCurrent(p.id, selIdx, band.id) { activeParam.set(it, next) }
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    enabled = live,
                    scale = scale,
                    owner = band.id,
                    gainStep = gainStep,
                )
                ParamStepButton(
                    icon = MaterialIcons.Rounded.Add,
                    description = stringResource(R.string.tune_step_increase, activeParam.label.asString()),
                    enabled = live && value < scale.max - 1e-6,
                    tag = "peq_step_plus",
                    onClick = { stepBand(+1) },
                )
            }
        }
    }
}

@Composable
private fun NyquistChip(
    rateKhz: Int,
    deltaDb: Double,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val crampColor = crampingCurveColor(c.shadowAlpha > 0.5f)
    val label = if (deltaDb >= 0.15) {
        stringResource(R.string.tune_nyquist_chip_diff, rateKhz, deltaDb)
    } else {
        stringResource(R.string.tune_nyquist_chip, rateKhz)
    }
    val desc = stringResource(R.string.tune_nyquist_desc, rateKhz)
    val shape = RoundedCornerShape(50)
    val bg = if (active && enabled) crampColor.copy(alpha = 0.20f).compositeOver(c.surface) else c.surface2.copy(alpha = 0.92f)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.42f)
            .semantics { contentDescription = desc }
            .clip(shape)
            .background(bg)
            .border(1.dp, if (active && enabled) crampColor else c.grid, shape)
            .clickable(enabled = enabled, role = Role.Button) { haptics.segTap(); onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag("graph_nyquist_toggle"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = Type.small,
            color = if (active && enabled) crampColor else if (deltaDb >= 0.5) c.text else c.textDim,
            maxLines = 1,
        )
    }
}

@Composable
private fun AxisLockChip(
    lock: GraphAxisLock,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val active = lock != GraphAxisLock.FREE
    val label = when (lock) {
        GraphAxisLock.FREE -> stringResource(R.string.tune_axis_lock_free)
        GraphAxisLock.FREQ_ONLY -> stringResource(R.string.tune_axis_lock_freq)
        GraphAxisLock.GAIN_ONLY -> stringResource(R.string.tune_axis_lock_gain)
    }
    val desc = stringResource(R.string.tune_axis_lock_desc, label)
    val shape = RoundedCornerShape(50)
    val bg = if (active && enabled) c.accent.copy(alpha = 0.18f).compositeOver(c.surface) else c.surface2.copy(alpha = 0.92f)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.42f)
            .semantics { contentDescription = desc }
            .widthIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (active && enabled) c.accent else c.grid, shape)
            .clickable(enabled = enabled, role = Role.Button) { haptics.segTap(); onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag("graph_axis_lock"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = Type.small,
            color = if (active && enabled) c.accent else c.textDim,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ParamStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    tag: String,
    width: Dp = 34.dp,
    verticalPad: Dp = 4.dp,
    iconSize: Dp = 16.dp,
    onClick: () -> Unit,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.S)
    Box(
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .fillMaxHeight()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .padding(vertical = verticalPad)
                .width(width)
                .fillMaxHeight()
                .clip(shape)
                .background(c.track)
                .border(1.dp, if (enabled) c.grid else c.grid.copy(alpha = 0.35f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, description, tint = if (enabled) c.text else c.textMute, modifier = Modifier.size(iconSize))
        }
    }
}

/** Hold-to-trigger circular/pill action button (− / +) preventing accidental band add/delete. */
@Composable
private fun HoldBandActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tag: String,
    onQuickTap: () -> Unit,
    onHoldComplete: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val enabledState = rememberUpdatedState(enabled)
    val tapState = rememberUpdatedState(onQuickTap)
    val completeState = rememberUpdatedState(onHoldComplete)
    val shape = RoundedCornerShape(Radii.M)

    Box(
        Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    if (!enabledState.value) {
                        haptics.reject()
                        return@awaitEachGesture
                    }
                    haptics.holdStart(BAND_HOLD_MS.toInt())
                    val job: Job = scope.launch {
                        fill.snapTo(0f)
                        fill.animateTo(1f, tween(BAND_HOLD_MS.toInt(), easing = LinearEasing))
                    }
                    var completed = false
                    try {
                        val done = withTimeoutOrNull(BAND_HOLD_MS + 20L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                val inside = ch.position.x in 0f..size.width.toFloat() && ch.position.y in 0f..size.height.toFloat()
                                if (ch.isConsumed || !inside) return@withTimeoutOrNull false
                                val released = ch.changedToUp()
                                ch.consume()
                                if (released) return@withTimeoutOrNull true
                                if (!ch.pressed) return@withTimeoutOrNull false
                            }
                            @Suppress("UNREACHABLE_CODE")
                            false
                        }
                        job.cancel()
                        if (done == null) {
                            completed = true
                            haptics.release()
                            completeState.value()
                            scope.launch { fill.animateTo(0f, tween(200)) }
                            while (true) {
                                val ev = awaitPointerEvent()
                                ev.changes.forEach { it.consume() }
                                if (ev.changes.none { it.pressed }) break
                            }
                        } else {
                            haptics.holdCancel(fill.value)
                            scope.launch { fill.animateTo(0f, tween(120)) }
                            if (done == true && fill.value < 0.5f) {
                                tapState.value()
                            }
                        }
                    } finally {
                        job.cancel()
                        if (!completed) haptics.holdCancel(fill.value)
                        scope.launch { fill.snapTo(0f) }
                    }
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(shape)
                .background(c.track)
                .border(1.dp, if (enabled) c.grid else c.grid.copy(alpha = 0.4f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(fill.value)
                    .background(c.accent.copy(alpha = 0.7f)),
            )
            Icon(icon, contentDescription, tint = if (enabled) c.text else c.textMute, modifier = Modifier.size(20.dp))
        }
    }
}

/** Compact filter type selector supporting both standard 3-type and pass-filter DACs. */
@Composable
private fun CompactFilterRow(model: AppModel, type: FilterType, enabled: Boolean, onManualEdit: () -> Unit) {
    if (model.protocol.caps.types.any { it.isPass }) {
        PassTypeRow(model, type, enabled)
        return
    }
    val c = pal
    val haptics = LocalHaptics.current
    val types = listOf(
        FilterType.PEAK to R.string.filter_peak,
        FilterType.LOW_SHELF to R.string.filter_low_shelf,
        FilterType.HIGH_SHELF to R.string.filter_high_shelf,
    ).filter { it.first in model.protocol.caps.types }
    val well = RoundedCornerShape(Radii.M)
    val pill = RoundedCornerShape(Radii.S)
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(well)
            .background(c.track)
            .padding(1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        types.forEach { (t, labelRes) ->
            val sel = t == type
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(pill)
                    .background(if (sel) c.accent else Color.Transparent)
                    .clickable(enabled = enabled) {
                        if (!sel) {
                            haptics.segTap()
                            onManualEdit()
                            model.setType(t)
                        }
                    }
                    .testTag("type_${t.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(labelRes), style = Type.small, color = if (sel) c.onAccent else c.textDim, maxLines = 1)
            }
        }
    }
}

/** Response curve of each filter type in a 30 x 20 box (SVG path syntax). */
private val TYPE_ICON_PATHS = mapOf(
    FilterType.PEAK to "M2 14 C9 14 10 4 15 4 C20 4 21 14 28 14",
    FilterType.LOW_SHELF to "M2 5 L9 5 C14 5 15 14 20 14 L28 14",
    FilterType.HIGH_SHELF to "M2 14 L10 14 C15 14 16 5 21 5 L28 5",
    FilterType.HIGH_PASS to "M4 18 C8 9 10 6 16 6 L28 6",
    FilterType.LOW_PASS to "M2 6 L14 6 C20 6 22 9 26 18",
    // A hill that falls to the bottom on both sides: narrower and taller than the PEAK bump.
    FilterType.BAND_PASS to "M3 18 C8 18 10 4 15 4 C20 4 22 18 27 18",
    // Flat magnitude (the line) with a loop in the middle for the phase turn; it must not read as a shelf.
    FilterType.ALL_PASS to "M2 10 H10 C10 4.5 20 4.5 20 10 C20 15.5 10 15.5 10 10 M20 10 H28",
    FilterType.NOTCH to "M2 5 H9 C13 5 13 18 15 18 C17 18 17 5 21 5 H28",
    FilterType.BAND_STOP to "M2 5 C8 5 7 17 12 17 H18 C23 17 22 5 28 5",
)

/** The type bar of a DAC that offers pass filters: icons only, the chosen cell widens to show its name. */
private val PASS_TYPES = listOf(
    FilterType.PEAK to R.string.filter_peak, FilterType.LOW_SHELF to R.string.filter_low_shelf, FilterType.HIGH_SHELF to R.string.filter_high_shelf,
    FilterType.HIGH_PASS to R.string.filter_high_pass, FilterType.LOW_PASS to R.string.filter_low_pass,
    FilterType.BAND_PASS to R.string.filter_band_pass, FilterType.ALL_PASS to R.string.filter_all_pass,
    FilterType.NOTCH to R.string.filter_notch, FilterType.BAND_STOP to R.string.filter_band_stop,
)
private val TYPE_ICON_W = 30.dp
private val TYPE_ICON_H = 20.dp
private val TYPE_ICON_GAP = 6.dp
private val TYPE_CELL_PAD = 10.dp
/** Weight of the chosen cell against 1 for the others; raised per name when the name needs more room. */
private const val TYPE_CHOSEN_WEIGHT = 2.3f

@Composable
private fun FilterIcon(type: FilterType, name: String, color: Color) {
    val path = remember(type) { PathParser().parsePathString(TYPE_ICON_PATHS.getValue(type)).toPath() }
    Canvas(Modifier.size(TYPE_ICON_W, TYPE_ICON_H).semantics { contentDescription = name }) {
        scale(size.width / 30f, size.width / 30f, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun PassTypeRow(model: AppModel, type: FilterType, enabled: Boolean) {
    val c = pal
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val cells = remember(model.protocol.caps.types) { PASS_TYPES.filter { it.first in model.protocol.caps.types } }
    val offered = type in model.protocol.caps.types
    val scroll = rememberScrollState()
    val well = RoundedCornerShape(Radii.L)
    val pill = RoundedCornerShape(Radii.M)
    val idx = cells.indexOfFirst { it.first == type }.coerceAtLeast(0)
    val atState = animateFloatAsState(idx.toFloat(), label = "type")
    val at by atState
    SegmentTravel(atState, idx)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(well)
            .background(c.track)
            .sink(well)
            .padding(2.dp),
    ) {
        val view = maxWidth
        val name = if (offered) stringResource(cells[idx].second) else ""
        val need = remember(name, density) {
            val text = with(density) { measurer.measure(name, Type.segment, maxLines = 1, softWrap = false).size.width.toDp() }
            TYPE_ICON_W + TYPE_ICON_GAP + text + TYPE_CELL_PAD * 2
        }
        // Keep 48 dp for each icon even when the record offers nine shapes. The pill scrolls with the cells.
        val others = cells.size - 1
        val minChosen = if (offered) maxOf(need, 48.dp * TYPE_CHOSEN_WEIGHT) else 48.dp
        val total = maxOf(view, minChosen + 48.dp * others)
        val chosen = if (offered) maxOf(TYPE_CHOSEN_WEIGHT, others * need.value / (total - need).coerceAtLeast(1.dp).value) else 1f
        LaunchedEffect(idx, total, view, chosen) {
            if (total <= view || !offered) return@LaunchedEffect
            val unit = total / (others + chosen)
            val start = with(density) { (unit * idx).toPx() }
            val end = with(density) { (unit * (idx + chosen) - view).toPx() }
            if (start < scroll.value) scroll.animateScrollTo(start.toInt())
            else if (end > scroll.value) scroll.animateScrollTo(ceil(end).toInt())
        }
        Box(Modifier.horizontalScroll(scroll).width(total).fillMaxHeight()) {
            val weightStates = cells.indices.map { i -> animateFloatAsState(if (i == idx) chosen else 1f, label = "typeWeight$i") }
            var totalWeight = 0f
            for (s in weightStates) totalWeight += s.value
            val unit = total / totalWeight
            fun left(index: Int): Dp {
                var sum = 0f
                for (k in 0 until index) sum += weightStates[k].value
                return unit * sum
            }
            val lo = at.toInt().coerceIn(0, cells.size - 1)
            val hi = (lo + 1).coerceAtMost(cells.size - 1)
            val f = (at - lo).coerceIn(0f, 1f)
            val leftLo = left(lo)
            val leftHi = if (hi == lo) leftLo else leftLo + unit * weightStates[lo].value
            val wLo = weightStates[lo].value
            val wHi = weightStates[hi].value
            if (offered) Box(
                Modifier
                    .offset(x = leftLo + (leftHi - leftLo) * f)
                    .width(unit * (wLo + (wHi - wLo) * f))
                    .fillMaxHeight()
                    .lift(pill, Lift.RAISED)
                    .background(c.accent, pill),
            )
            Row(Modifier.fillMaxSize()) {
                cells.forEachIndexed { i, (t, label) ->
                    val sel = t == type
                    val labelAlpha by animateFloatAsState(if (sel) 1f else 0f, label = "typeLabel$i")
                    val color = if (sel) c.onAccent else c.text
                    Box(
                        Modifier
                            .weight(weightStates[i].value.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .clip(pill)
                            .pressStart(enabled) { if (!sel) haptics.segPress(atState, i) }
                            .clickable(enabled = enabled) { if (!sel) { haptics.segCommit(atState, i); model.setType(t) } }
                            .testTag("type_${t.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(Modifier.wrapContentWidth(unbounded = true), verticalAlignment = Alignment.CenterVertically) {
                            FilterIcon(t, stringResource(label), color)
                            if (labelAlpha > 0f) {
                                Spacer(Modifier.width(TYPE_ICON_GAP))
                                Text(stringResource(label), style = Type.segment, color = color, maxLines = 1, softWrap = false, modifier = Modifier.alpha(labelAlpha))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A small label over the value: the number big, its unit small and dim beside it. [unit] is empty for Q. */
@Composable
internal fun StackedValue(label: String, number: String, unit: String, numberColor: Color, modifier: Modifier = Modifier, fit: Boolean = false) {
    val c = pal
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(label, style = Type.paramLabel, color = c.textDim, maxLines = 1)
        Spacer(Modifier.height(1.dp))
        val text = buildAnnotatedString {
            withStyle(SpanStyle(color = numberColor)) { append(number) }
            if (unit.isNotEmpty()) withStyle(SpanStyle(color = c.textDim, fontSize = Type.paramLabel.fontSize)) { append(" $unit") }
        }
        // [fit]: a long text (CLASS AB) steps its size down to the column instead of being cut
        if (fit) BasicText(
            text, style = Type.value, maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = Type.value.fontSize, stepSize = 1.sp),
        ) else Text(text, style = Type.value, maxLines = 1, softWrap = false)
    }
}

/** Width of the label-and-value column: FREQ, GAIN, Q and PREAMP line up on it. */
internal val VALUE_W = 108.dp

/** Manual preamp drag: dB per dp of travel for a fast finger (the 30 dB range in about a screen width)... */
private const val PREAMP_DB_PER_DP = 0.08

/** ...and the share of it for a slow finger (0.02 dB a dp: four times finer, like the sliders, owner 26.09). */
private const val PREAMP_SLOW = 0.25f

/** The AUTO chip at the end of the PREAMP row. */
private val PREAMP_CHIP_W = 84.dp

/**
 * The PREAMP slider and the AUTO chip (owner's pick of 11.11.2026, after a user report that the old bar - MANUAL and AUTO
 * inside the slider, AUTO a fixed half bar - looked out of proportion). The track is a slider like FREQ / GAIN / Q in both
 * modes: a fill from the left edge to the value over the device range. MANUAL: bright and dragged sideways (steps on the
 * DAC's grid, a tick at every whole dB, a strong one at 0 dB, a reject tick at the device limits; lifting the finger off a
 * value keeps it, [LiftGuard]). AUTO: the computed value, dimmed, not draggable. The chip is raised orange while AUTO is on
 * and pressed in while it is off; a tap toggles it.
 */
@Composable
private fun PreampBar(model: AppModel, p: Profile, db: Double?, auto: Boolean, valid: Boolean, sender: Sender, modifier: Modifier) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val prof = rememberUpdatedState(p)
    val shape = RoundedCornerShape(Radii.M)
    val adjustable = !auto && db != null && !sender.bypassed && !sender.abBusy
    val hs = model.protocol.shelfOffset(p.bands)
    val lo = model.protocol.preampMin - hs
    val hi = model.protocol.preampMax - hs
    val pos = if (db == null || hi <= lo) 0f else ((db - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
    // AUTO sits at the right of the bar: switching to it moves right, back to MANUAL left (no sliding indicator: the pair is played on the tap)
    val autoPress = remember { Any() }
    val switchTo = { toAuto: Boolean -> sender.leaveAb { model.setPreampAuto(toAuto) } }
    // -1 on a right-to-left phone: the slider is mirrored there, a finger moving left raises the preamp ([io.github.tom3k5.headphonesshapepeq.ui.kit.MIRROR_VALUE_SLIDERS])
    val sign = sliderSign()
    // the drag that moves a MANUAL preamp
    val gesture = if (!adjustable) Modifier else Modifier.holdsPager(pagerLock).pointerInput(p.id, sign) {
                    val guard = LiftGuard<Double>(density, "PREAMP")
                    var acc = 0.0
                    var speed = 0f
                    val feel = PreampFeel(haptics)
                    // A stored value the device would not take (a preserved import, or a HIGH SHELF edit that pushed it out)
                    // is never touched by a drag: the slider would snap it into range and unblock the send.
                    var blocked = false
                    detectHorizontalDragWithEnds(
                        // the grab, unless the stored value is one the drag never touches (see [blocked])
                        onDown = { prof.value.preampDb?.let { if (model.protocol.preampFits(prof.value.bands, it)) haptics.grab() } },
                        onStart = { down ->
                            prof.value.preampDb?.let { start ->
                                blocked = !model.protocol.preampFits(prof.value.bands, start)
                                if (blocked) { haptics.reject(); return@let }
                                acc = start
                                speed = 0f
                                feel.start(start)
                                guard.start(down.uptimeMillis, down.position, acc)
                            }
                        },
                        onEnd = { up -> if (up != null && !blocked) guard.release(up)?.let { model.setPreamp(it) } },
                    ) { ch, dx ->
                        ch.consume()
                        if (blocked || prof.value.preampDb == null) return@detectHorizontalDragWithEnds
                        val hs = model.protocol.shelfOffset(prof.value.bands)
                        val lo = model.protocol.preampMin - hs
                        val hi = model.protocol.preampMax - hs
                        val dt = (ch.uptimeMillis - ch.previousUptimeMillis).coerceAtLeast(1L).toFloat()
                        speed = 0.6f * speed + 0.4f * (kotlin.math.abs(dx) / density / dt)
                        val rate = PREAMP_DB_PER_DP * ratioLerp(PREAMP_SLOW, 1f, speedRamp(speed))
                        val raw = acc + (sign * dx).toDp().value * rate
                        acc = raw.coerceIn(lo, hi)
                        val next = io.github.tom3k5.headphonesshapepeq.core.Preamp.floorTo(acc, model.protocol.preampStep) // down: never louder than the finger
                        if (next != guard.lastValue) model.setPreamp(next)
                        guard.move(ch.uptimeMillis, ch.position, next)
                        if (!guard.settling(ch.uptimeMillis)) feel.move(next, lo, hi, raw < lo || raw > hi, speed)
                    }
                }
    Row(modifier.testTag("preamp_bar"), horizontalArrangement = Arrangement.spacedBy(GAP), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().clip(shape).background(c.track).sink(shape).then(gesture)) {
            if (!valid || db == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.tune_preamp_invalid_eq), style = Type.segment, color = c.textDim, maxLines = 1)
                }
                return@BoxWithConstraints
            }
            // the fill is the track's full height, as the fill of the FREQ / GAIN / Q sliders above
            val fillW = maxHeight + (maxWidth - maxHeight) * pos
            Box(
                Modifier
                    .align(SliderFillStart)
                    .width(fillW)
                    .fillMaxHeight()
                    .then(if (auto) Modifier else Modifier.lift(shape, Lift.RAISED))
                    .background(if (auto) c.fill.copy(alpha = 0.28f) else c.fill, shape),
            )
        }
        // AUTO without a valid EQ has no value to switch to: the chip waits, as the old bar showed no switch then
        Box(
            Modifier
                .width(PREAMP_CHIP_W)
                .fillMaxHeight()
                .then(
                    if (auto) Modifier.lift(shape, Lift.RAISED).background(c.accent, shape).clip(shape)
                    else Modifier.clip(shape).background(c.track).sink(shape),
                )
                .pressStart(valid) { haptics.segPress(autoPress) }
                .clickable(enabled = valid) { haptics.segCommit(autoPress); val _ = switchTo(!auto) }
                .testTag("preamp_auto"),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.tune_preamp_auto), style = Type.segment, color = if (auto) c.onAccent else c.textDim, maxLines = 1) }
    }
}

/** Full-height A/B comparison pill matching HoldToSend: toggles between Custom EQ and Original/Bypass curve, displaying Equal-Loudness level offset. */
@Composable
private fun AbButton(
    sender: Sender,
    p: Profile,
    bypassed: Boolean,
    hasOriginal: Boolean,
    loudnessDeltaDb: Double,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val dark = c.shadowAlpha > 0.5f
    val origColor = originalCurveColor(dark)
    val shape = ROW_SHAPE
    val enabled = !sender.busy && p.bands.isNotEmpty()
    val abPress = remember { Any() }
    val borderColor = when {
        !enabled -> c.grid.copy(alpha = 0.4f)
        bypassed -> origColor
        else -> c.grid
    }
    val shownDelta = if (bypassed) -loudnessDeltaDb else loudnessDeltaDb
    val levelSub = if (enabled && abs(loudnessDeltaDb) >= 0.25) {
        val sign = if (shownDelta > 0.0) "+" else ""
        stringResource(R.string.tune_ab_level_delta, "$sign${oneDecimalDb(shownDelta)}")
    } else null
    Box(
        modifier
            .lift(shape, Lift.RAISED)
            .clip(shape)
            .background(if (bypassed) origColor.copy(alpha = 0.16f) else c.surface2)
            .border(1.2.dp, borderColor, shape)
            .pressStart(enabled) { haptics.segPress(abPress) }
            .clickable(enabled = enabled, role = Role.Button) { haptics.segCommit(abPress); onClick() }
            .padding(horizontal = 10.dp)
            .testTag("ab_toggle"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (!enabled) c.textMute else if (bypassed) origColor else c.accent),
                )
                Text(
                    text = when {
                        bypassed -> stringResource(if (hasOriginal) R.string.tune_ab_original else R.string.tune_ab_bypass)
                        else -> stringResource(R.string.tune_ab_custom)
                    },
                    style = Type.segment,
                    color = when {
                        !enabled -> c.textMute
                        bypassed -> origColor
                        else -> c.text
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (levelSub != null) {
                Text(
                    text = levelSub,
                    style = Type.small,
                    color = if (bypassed) origColor.copy(alpha = 0.85f) else c.textDim,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
