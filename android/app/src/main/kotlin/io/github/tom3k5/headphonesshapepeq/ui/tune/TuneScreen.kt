package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.Notice
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HEADER_CAPSULE_H
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSegmentedControl
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSlider
import io.github.tom3k5.headphonesshapepeq.ui.ProtoStepButton
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedPill
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedState
import io.github.tom3k5.headphonesshapepeq.ui.TabTitleBlock
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.simplifiedNote
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Actions requested by the EQ screen from the app shell. */
interface TuneActions {
    fun edit(id: String)
    fun value(param: Param)
    fun band(index: Int)
    fun sendDetails()
    fun quickSave(p: Profile)
    fun revertToSent(p: Profile) {}
    fun service()
}

private val GRAPH_MIN_SIMPLE = 156.dp
private val GRAPH_MIN_EXPERT = 168.dp

/** True when [p] matches what the connected DAC is currently playing from flash (never while volatile RAM preview overrides it). */
internal fun playsOnDac(device: DeviceController, sender: Sender, p: Profile?): Boolean {
    if (p == null || device.link != Link.CONNECTED || device.hasActiveRamAudition) return false
    if (sender.isOnDac(p)) return true
    val slot = device.chosenSlot ?: return false
    return (device.destinationActive || device.busy) && device.holds(slot, p)
}

/**
 * Clean-slate EQ screen (Material 3 Supporting Pane) matching the approved OPRA prototype 1:1:
 * - Compact: Mode switcher -> flexible `TuneGraphCard` -> Pair cards + Strength + Simple/Expert controls -> pinned `TuneFootBar`.
 * - Medium / Expanded: `TuneGraphCard` (primary focus left) + fixed Supporting Pane right (`Simple|Expert`, controls, `TuneFootBar`).
 */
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
    toneTilt: ToneTiltState = ToneTiltState.NEUTRAL,
    onToneTiltChange: (ToneTiltState) -> Unit = {},
    onToneTiltEdited: () -> Unit = {},
    onSelectTargetId: (String) -> Unit = {},
    onPickHeadphones: () -> Unit = {},
    onPickTarget: () -> Unit = {},
    onOpenDacTab: () -> Unit = {},
) {
    val context = LocalContext.current
    val metrics = LocalAdaptiveMetrics.current
    val p = model.effectiveProfile ?: remember(model.profileLoadEpoch) { model.ensureDraft() }
    val isDraft = model.isDraft(p)
    val onDac = playsOnDac(device, sender, p) && p.bands.isNotEmpty()
    val slotTitle = if (onDac) device.fosiUserSlotName else editor.openedSlotName
    val simplified = if (onDac) sender.simplifiedOnDac(p) else null
    var holding by remember { mutableStateOf(false) }
    val previewing = simplified != null && holding
    val loadEpoch = model.profileLoadEpoch
    var experienceMode by remember { mutableStateOf(loadTuneExperienceMode(context)) }
    val hasActiveTarget = simulatedModel != null || (if (isDraft) model.draftFitted && p.targetId != null else p.targetId != null)
    val activeTargetSpec = remember(p.targetId, selectedTargetId, simulatedModel, hasActiveTarget) {
        if (simulatedModel == null && hasActiveTarget) AutoEqTargets.findById(p.targetId ?: selectedTargetId) else null
    }
    var showTarget by remember(p.id, loadEpoch, hasActiveTarget) { mutableStateOf(hasActiveTarget) }
    var showOriginal by remember(p.id, loadEpoch, connectedHeadphone) { mutableStateOf(connectedHeadphone != null) }
    var showCorrected by remember(p.id, loadEpoch) { mutableStateOf(true) }
    var targetCurve by remember(connectedHeadphone, activeTargetSpec, simulatedModel, showTarget) { mutableStateOf<DoubleArray?>(null) }
    var originalCurve by remember(connectedHeadphone, showOriginal) { mutableStateOf<DoubleArray?>(null) }

    val simulatingHeadphone = simulatedModel != null
    LaunchedEffect(connectedHeadphone, activeTargetSpec, simulatedModel, showTarget) {
        if (!showTarget) {
            targetCurve = null
            return@LaunchedEffect
        }
        val appCtx = context.applicationContext
        targetCurve = when {
            simulatedModel != null ->
                AutoEqRepository.loadOriginalDisplayCurve(appCtx, simulatedModel, centerMidrange = true).getOrNull()
            activeTargetSpec != null ->
                AutoEqRepository.loadTargetDisplayCurve(appCtx, connectedHeadphone, activeTargetSpec).getOrNull()
            else -> null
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

    var eqMode by remember { mutableStateOf(loadEqEditMode(context)) }
    var peqParam by remember { mutableStateOf(Param.GAIN) }
    var axisLock by remember(p.id, loadEpoch) { mutableStateOf(GraphAxisLock.FREE) }
    var showCramping by remember { mutableStateOf(false) }
    var deltaView by remember(p.id, loadEpoch) { mutableStateOf(false) }
    var inspectReading by remember(p.id, loadEpoch, experienceMode) { mutableStateOf<GraphInspectReading?>(null) }
    var localBypass by remember(p.id, loadEpoch) { mutableStateOf(false) }
    var hasManualExpertEdits by remember(p.id, loadEpoch, simulatedModel?.relativeDir, selectedTargetId) { mutableStateOf(false) }
    var macroBaseBands by remember(p.id, loadEpoch, simulatedModel?.relativeDir, activeTargetSpec?.id) { mutableStateOf<List<Band>?>(null) }
    var lastMacroBands by remember(p.id, loadEpoch) { mutableStateOf<List<Band>?>(null) }

    LaunchedEffect(p.bands.isEmpty()) { if (p.bands.isEmpty()) localBypass = false }
    LaunchedEffect(p.bands, p.toneTilt) {
        val currentShape = p.bands.map { it.copy(id = "") }
        val macroShape = lastMacroBands?.map { it.copy(id = "") }
        if (lastMacroBands != null && currentShape != macroShape) {
            lastMacroBands = null
            macroBaseBands = null
            if (p.toneTilt == null) {
                onToneTiltChange(ToneTiltState.NEUTRAL)
                if (morphPct != 100) onMorphPctChange(100)
            } else {
                onToneTiltChange(p.toneTilt!!.toToneTiltState())
                if (morphPct != 100) onMorphPctChange(100)
            }
        }
    }

    val onExperienceModeChange: (TuneExperienceMode) -> Unit = { next ->
        experienceMode = next
        saveTuneExperienceMode(context, next)
        inspectReading = null
        if (next == TuneExperienceMode.SIMPLE) {
            deltaView = false
            showCramping = false
        }
    }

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
    val targetDisplayName = simulatedModel?.name ?: if (showTarget) activeTargetSpec?.shortLabel else null
    val activeMoodLabel = (p.toneTilt?.toToneTiltState() ?: ToneTiltState.NEUTRAL).activeMood?.let { stringResource(it.labelRes) }
    val pairTargetDisplayName = formatPairTargetDisplayName(
        baseTargetName = simulatedModel?.name ?: activeTargetSpec?.shortLabel,
        activeMoodLabel = activeMoodLabel,
        noneLabel = stringResource(R.string.tune_target_none),
        hasCustomEq = !model.isEffectivelyFlatEq(p),
        customLabel = stringResource(R.string.tune_target_custom),
    )
    val slots = device.slotPicker && device.link == Link.CONNECTED
    val graphMin = if (experienceMode == TuneExperienceMode.EXPERT) GRAPH_MIN_EXPERT else GRAPH_MIN_SIMPLE
    val issues = if (device.link == Link.CONNECTED && (!slots || device.destinationSlot() != null || device.protocol.eqReadOnly)) {
        remember(p, device.protocol, device.snapshot, device.destinationSlot()) { device.sendIssues(p) }
    } else emptyList()

    val onToggleAb: () -> Unit = {
        when {
            sender.canAb(p) -> sender.toggleAb(p)
            device.link == Link.CONNECTED && (device.protocol.supportsRamAb || device.protocol.supportsSlotAb) ->
                model.notice = Notice(UiText.res(R.string.tune_ab_send_first))
            device.link == Link.CONNECTED ->
                model.notice = Notice(UiText.res(R.string.tune_ab_hardware_unavailable, device.protocol.caps.name))
            else -> localBypass = !localBypass
        }
    }

    val resetMacros: (Boolean) -> Unit = { manual ->
        localBypass = false
        hasManualExpertEdits = manual
        lastMacroBands = null
        macroBaseBands = null
        onToneTiltChange(ToneTiltState.NEUTRAL)
        if (morphPct != 100) onMorphPctChange(100)
    }

    val graphCardContent: @Composable (Modifier) -> Unit = { mod ->
        val crampDeltaDb = remember(p.bands, model.protocol.shelfForm) {
            Dsp.maxCrampingDb(p.bands, model.protocol.shelfForm, Dsp.REFERENCE_DAC_FS)
        }
        TuneGraphCard(
            model = model,
            profile = p,
            experienceMode = experienceMode,
            expertInMixer = eqMode == EqEditMode.MIXER,
            targetLabel = targetDisplayName,
            isSimulation = simulatingHeadphone,
            headphoneName = connectedHeadphone?.name,
            showTarget = showTarget,
            showOriginal = showOriginal,
            showCorrected = showCorrected,
            abBypassed = abBypassed,
            bandsEnabled = bandsEnabled,
            previewing = previewing,
            simplified = simplified,
            targetCurve = targetCurve,
            originalCurve = originalCurve,
            axisLock = axisLock,
            showCramping = showCramping,
            deltaView = deltaView,
            inspectReading = inspectReading,
            onInspect = { inspectReading = it },
            onGraphEqEdited = { immediate ->
                resetMacros(true)
                model.effectiveProfile?.let { sender.auditionInRam(it, delayMs = if (immediate) 20L else 150L) }
            },
            onTargetClick = {
                if (!hasActiveTarget) onPickTarget()
                else showTarget = !showTarget
            },
            onTargetLongClick = onPickTarget,
            onOriginalClick = {
                if (connectedHeadphone == null) onPickHeadphones()
                else showOriginal = !showOriginal
            },
            onOriginalLongClick = onPickHeadphones,
            onCorrectedClick = {
                if (abBypassed) {
                    if (sender.bypassed && sender.canAb(p)) sender.toggleAb(p) else localBypass = false
                } else {
                    showCorrected = !showCorrected
                }
            },
            onAxisLockCycle = {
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
            onToggleCramping = {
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
            onToggleDelta = {
                val next = !deltaView
                deltaView = next
                model.showOnGraph(
                    if (next) UiText.res(R.string.graph_delta_notice_on)
                    else UiText.res(R.string.graph_delta_notice_off),
                )
            },
            onExpertBarAction = {
                if (sender.bypassed || sender.abBusy) return@TuneGraphCard
                localBypass = false
                resetMacros(true)
                if (eqMode == EqEditMode.MIXER) {
                    model.zeroAllBands(p.id)
                } else {
                    val idx = model.selectedBand.coerceIn(0, (p.bands.size - 1).coerceAtLeast(0))
                    model.toggleBypass(idx)
                }
                model.byId(p.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
            },
            canRevertProfile = !isDraft && model.canRevertToSent(p),
            onRevertProfile = {
                resetMacros(false)
                sender.leaveAb { actions.revertToSent(p) }
            },
            modifier = mod,
        )
    }

    val controlsContent: @Composable () -> Unit = {
        TuneControlsStack(
            model = model,
            profile = p,
            device = device,
            sender = sender,
            actions = actions,
            experienceMode = experienceMode,
            bandsEnabled = bandsEnabled,
            issues = issues,
            connectedHeadphone = connectedHeadphone,
            targetDisplayName = pairTargetDisplayName,
            morphPct = morphPct,
            bassTiltDb = toneTilt.bassDb,
            vocalsTiltDb = toneTilt.vocalsDb,
            airTiltDb = toneTilt.airDb,
            hasManualExpertEdits = hasManualExpertEdits,
            canRestoreOpra = !isDraft && model.canRevertToSent(p),
            onRestoreOpra = {
                resetMacros(false)
                sender.leaveAb { actions.revertToSent(p) }
            },
            onMacroChange = { pct, bDb, vDb, aDb ->
                localBypass = false
                if (sender.bypassed || sender.abBusy) return@TuneControlsStack
                val nextTilt = ToneTiltState(bDb, vDb, aDb)
                val flatBaselineMode = !hasActiveTarget && !hasManualExpertEdits &&
                    (macroBaseBands?.all { kotlin.math.abs(it.gainDb) < 1e-6 }
                        ?: (p.toneBaseBands == null && (p.toneTilt != null || model.isEffectivelyFlatEq(p))))
                val storedTilt = if (flatBaselineMode && pct == 0) null else nextTilt.toProfileToneTilt()
                val base = if (flatBaselineMode) {
                    macroBaseBands?.takeIf { it.size == model.protocol.caps.bands && it.all { b -> kotlin.math.abs(b.gainDb) < 1e-6 } }
                        ?: model.flatBandsForDevice(model.protocol.caps).let { flat ->
                            if (p.bands.size == flat.size) flat.mapIndexed { i, b -> b.copy(id = p.bands[i].id) } else flat
                        }.also { macroBaseBands = it }
                } else {
                    macroBaseBands?.takeIf { it.size == p.bands.size }
                        ?: p.toneBaseBands?.takeIf { it.size == p.bands.size }
                        ?: p.bands.also { macroBaseBands = it }
                }
                val tilted = if (flatBaselineMode) {
                    val rawTilted = ToneTilt.applyToBands(base, bDb, vDb, aDb, model.protocol.caps)
                    if (pct == 100) rawTilted else AutoEqTargets.scaleBands(rawTilted, pct / 100.0, model.protocol.caps)
                } else {
                    val scaled = AutoEqTargets.scaleBands(base, pct / 100.0, model.protocol.caps)
                    ToneTilt.applyToBands(scaled, bDb, vDb, aDb, model.protocol.caps)
                }
                val storedBase = if (nextTilt.isNeutral || flatBaselineMode) null else base
                lastMacroBands = tilted
                onToneTiltChange(nextTilt)
                onToneTiltEdited()
                onMorphPctChange(pct)
                val isPreset = ToneMood.entries.any { it.matches(bDb, vDb, aDb) }
                val nextPreamp = if (flatBaselineMode && (isDraft || p.preampDb == null)) null else p.preampDb
                val updated = p.copy(
                    bands = tilted,
                    preampDb = nextPreamp,
                    toneTilt = storedTilt,
                    toneBaseBands = storedBase,
                )
                // Never wrap active mood/slider edits in sender.leaveAb (that sets abBusy = true and drops rapid taps).
                model.update(p.id) { cur ->
                    cur.copy(
                        bands = tilted,
                        preampDb = if (flatBaselineMode && (isDraft || cur.preampDb == null)) null else cur.preampDb,
                        toneTilt = storedTilt,
                        toneBaseBands = storedBase,
                    )
                }
                sender.auditionInRam(updated, delayMs = if (isPreset) 20L else 150L)
            },
            onManualBandEdit = {
                resetMacros(true)
                if (p.toneTilt != null || p.toneBaseBands != null) {
                    model.update(p.id) { cur -> cur.copy(toneTilt = null, toneBaseBands = null) }
                }
            },
            eqMode = eqMode,
            onEqModeChange = { next ->
                eqMode = next
                saveEqEditMode(context, next)
            },
            peqParam = peqParam,
            onPeqParamChange = { peqParam = it },
            onPickHeadphones = { localBypass = false; onPickHeadphones() },
            onPickTarget = { localBypass = false; onPickTarget() },
        )
    }

    val footContent: @Composable () -> Unit = {
        TuneFootBar(
            model = model,
            profile = p,
            device = device,
            sender = sender,
            editor = editor,
            actions = actions,
            issues = issues,
            abBypassed = abBypassed,
            hasOriginal = originalCurve != null,
            onToggleAb = onToggleAb,
            onBeforeSend = { localBypass = false },
            onOpenDacTab = onOpenDacTab,
        )
    }

    if (metrics.isTwoPane) {
        val sidePad = metrics.outerMargin
        val inlineModeSwitch = metrics.isCompactHeight && metrics.maxWidth >= 760.dp
        Column(
            modifier = gestures
                .padding(top = top, bottom = bottom)
                .padding(horizontal = sidePad),
            verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 8.dp else 10.dp),
        ) {
            TuneHeader(
                model = model,
                profile = p,
                device = device,
                sender = sender,
                actions = actions,
                onDac = onDac,
                note = simplifiedNote(simplified),
                slotTitle = slotTitle,
                connectedHeadphone = connectedHeadphone,
                isDraft = isDraft,
                fromDac = model.draftFromDac,
                inlineExperienceMode = if (inlineModeSwitch) experienceMode else null,
                onInlineExperienceModeChange = onExperienceModeChange,
                onPickHeadphones = onPickHeadphones,
                onOpenDacTab = onOpenDacTab,
                onHold = { holding = it },
            )
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(metrics.paneGap),
            ) {
                graphCardContent(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.width(metrics.supportingPaneWidth).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!inlineModeSwitch) {
                        ExperienceModeSwitch(experienceMode, onExperienceModeChange)
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        controlsContent()
                    }
                    footContent()
                }
            }
        }
    } else {
        Layout(
            contents = listOf(
                {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val viewport = constraints.maxHeight
                        val spacing = 4.dp
                        Layout(
                            contents = listOf(
                                {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TuneHeader(
                                            model = model,
                                            profile = p,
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
                                        ExperienceModeSwitch(experienceMode, onExperienceModeChange)
                                    }
                                },
                                { graphCardContent(Modifier.fillMaxSize()) },
                                { controlsContent() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(top = top, bottom = 2.dp)
                                .padding(horizontal = Grid.SIDE),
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
                    Box(Modifier.padding(horizontal = Grid.SIDE).padding(top = 4.dp, bottom = bottom)) {
                        footContent()
                    }
                },
            ),
            modifier = gestures,
        ) { (scrolling, foot), cs ->
            val f = foot.first().measure(Constraints(maxWidth = cs.maxWidth))
            val available = (cs.maxHeight - f.height).coerceAtLeast(0)
            val sc = scrolling.first().measure(Constraints.fixed(cs.maxWidth, available))
            layout(cs.maxWidth, cs.maxHeight) {
                sc.place(0, 0)
                f.place(0, available)
            }
        }
    }
}

@Composable
private fun ExperienceModeSwitch(
    mode: TuneExperienceMode,
    onModeChange: (TuneExperienceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    ProtoSegmentedControl(
        labels = listOf(
            stringResource(R.string.tune_exp_simple),
            stringResource(R.string.tune_exp_expert),
        ),
        selectedIndex = if (mode == TuneExperienceMode.SIMPLE) 0 else 1,
        onSelect = { idx -> onModeChange(if (idx == 0) TuneExperienceMode.SIMPLE else TuneExperienceMode.EXPERT) },
        height = 36.dp,
        accentActive = false,
        tagPrefix = "tune_exp",
        modifier = modifier.testTag("tune_experience_switch"),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TuneHeader(
    model: AppModel,
    profile: Profile,
    device: DeviceController,
    sender: Sender,
    actions: TuneActions,
    onDac: Boolean,
    note: String?,
    slotTitle: String?,
    connectedHeadphone: AutoEqCatalog.Entry?,
    isDraft: Boolean,
    fromDac: Boolean,
    inlineExperienceMode: TuneExperienceMode? = null,
    onInlineExperienceModeChange: (TuneExperienceMode) -> Unit = {},
    onPickHeadphones: () -> Unit,
    onOpenDacTab: () -> Unit,
    onHold: (Boolean) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val press = remember { MutableInteractionSource() }
    val holdNow = rememberUpdatedState(onHold)
    LaunchedEffect(press) {
        press.interactions.collect { if (it is PressInteraction.Release || it is PressInteraction.Cancel) holdNow.value(false) }
    }
    val title = slotTitle ?: if (isDraft) {
        profile.name.ifBlank { connectedHeadphone?.name ?: device.protocol.caps.name }
    } else profile.name
    val ramPreview = !onDac && sender.isRamAuditioning(profile)
    val subtitle = when {
        onDac -> stringResource(R.string.tune_on_dac_marker)
        ramPreview -> stringResource(R.string.tune_session_ram_preview)
        isDraft && profile.name.isNotBlank() -> stringResource(R.string.tune_session_target_unsaved)
        isDraft && fromDac -> stringResource(R.string.tune_session_dac_custom)
        isDraft -> stringResource(R.string.tune_session_headphone_only)
        else -> stringResource(R.string.tune_on_dac_marker)
    }
    val subVisible = onDac || isDraft || ramPreview
    val subColor = if (onDac || ramPreview) c.accent else if (isDraft && fromDac) targetCurveColor(c.shadowAlpha > 0.5f) else c.textDim

    Row(
        Modifier.fillMaxWidth().heightIn(min = Grid.ACTION_H),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = Grid.ACTION_H)
                .clip(RoundedCornerShape(Radii.M))
                .combinedClickable(
                    interactionSource = press,
                    indication = LocalIndication.current,
                    onClick = { if (isDraft) onPickHeadphones() else actions.edit(profile.id) },
                    onLongClick = if (note == null) null else ({ haptics.longPress(); onHold(true) }),
                )
                .padding(horizontal = 4.dp)
                .testTag("tune_name"),
            contentAlignment = Alignment.CenterStart,
        ) {
            TabTitleBlock(
                title = title,
                subtitle = AnnotatedString(subtitle),
                subtitleTag = "on_dac_marker",
                subtitleColor = subColor,
                subtitleAlpha = if (subVisible) 1f else 0f,
                minTitleSp = 15,
            )
        }
        if (inlineExperienceMode != null) {
            ExperienceModeSwitch(
                mode = inlineExperienceMode,
                onModeChange = onInlineExperienceModeChange,
                modifier = Modifier.width(224.dp).padding(end = 4.dp),
            )
        }
        HeaderIconCapsule(
            icon = MaterialIcons.AutoMirrored.Rounded.Undo,
            description = stringResource(R.string.tune_undo),
            enabled = model.canUndo(profile),
            highlighted = false,
            tag = "history_undo",
            onClick = {
                val applyUndo: () -> Unit = {
                    model.undo()
                    model.effectiveProfile?.let { sender.auditionInRam(it, delayMs = 20L) }
                }
                if (sender.bypassed) {
                    sender.leaveAb { restored -> if (restored) applyUndo() }
                } else if (!sender.abBusy) {
                    applyUndo()
                }
            },
        )
        val canQuickSave = model.canSaveOnTune(profile)
        HeaderIconCapsule(
            icon = MaterialIcons.Outlined.Save,
            description = stringResource(R.string.tune_quick_save),
            enabled = canQuickSave,
            highlighted = canQuickSave,
            tag = "tune_quick_save",
            onClick = { actions.quickSave(profile) },
        )
        val connected = device.link == Link.CONNECTED
        StatusLedPill(
            label = if (connected) device.protocol.caps.name else stringResource(R.string.tune_dac_offline_pill),
            led = if (connected) StatusLedState.CONNECTED else StatusLedState.OFFLINE,
            modifier = Modifier.testTag("tune_dac_pill"),
            minWidth = 82.dp,
            maxWidth = 144.dp,
            textStyle = Type.label.copy(letterSpacing = 0.02.em),
            textColor = if (connected) c.text else c.textDim,
            onClick = { haptics.tap(); onOpenDacTab() },
        )
    }
}

@Composable
private fun HeaderIconCapsule(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    highlighted: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.S)
    Box(
        Modifier
            .size(Grid.ACTION_H)
            .clickable(indication = null, interactionSource = null, role = Role.Button) {
                if (enabled) { haptics.tap(); onClick() } else haptics.reject()
            }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(HEADER_CAPSULE_H)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, if (highlighted) c.accent.copy(alpha = 0.6f) else c.grid, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = description,
                tint = when {
                    !enabled -> c.textMute
                    highlighted -> c.accent
                    else -> c.text
                },
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun TuneControlsStack(
    model: AppModel,
    profile: Profile,
    device: DeviceController,
    sender: Sender,
    actions: TuneActions,
    experienceMode: TuneExperienceMode,
    bandsEnabled: Boolean,
    issues: List<String>,
    connectedHeadphone: AutoEqCatalog.Entry?,
    targetDisplayName: String,
    morphPct: Int,
    bassTiltDb: Double,
    vocalsTiltDb: Double,
    airTiltDb: Double,
    hasManualExpertEdits: Boolean,
    canRestoreOpra: Boolean,
    onRestoreOpra: () -> Unit,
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PairCardsRow(
            headphoneName = connectedHeadphone?.name ?: stringResource(R.string.headphones_flat_option_title),
            targetName = targetDisplayName,
            onPickHeadphones = onPickHeadphones,
            onPickTarget = onPickTarget,
        )

        StrengthAssistBar(
            model = model,
            profile = profile,
            sender = sender,
            morphPct = morphPct,
            enabled = bandsEnabled && profile.bands.isNotEmpty(),
            allowManualPreampToggle = experienceMode == TuneExperienceMode.EXPERT,
            onMorphPctChange = { pct -> onMacroChange(pct, bassTiltDb, vocalsTiltDb, airTiltDb) },
        )

        if (experienceMode == TuneExperienceMode.SIMPLE) {
            Box(Modifier.alpha(if (sender.bypassed) 0.42f else 1f)) {
                SimpleTunePanel(
                    bassDb = bassTiltDb,
                    vocalsDb = vocalsTiltDb,
                    airDb = airTiltDb,
                    hasManualExpertEdits = hasManualExpertEdits,
                    canRestoreOpra = canRestoreOpra,
                    enabled = bandsEnabled,
                    onChange = { bDb, vDb, aDb ->
                        val nextPct = if (morphPct == 0) 100 else morphPct
                        onMacroChange(nextPct, bDb, vDb, aDb)
                    },
                    onRestoreOpra = onRestoreOpra,
                )
            }
        } else {
            ExpertTunePanel(
                model = model,
                profile = profile,
                sender = sender,
                actions = actions,
                mode = eqMode,
                onModeChange = onEqModeChange,
                activeParam = peqParam,
                onParamChange = onPeqParamChange,
                enabled = bandsEnabled,
                onManualEdit = onManualBandEdit,
            )
        }

        // Edge-state hardware / preamp diagnostics (shown only when triggered)
        if (profile.preampDb == null) model.protocol.autoRefusal(profile.bands)?.let {
            Text(stringResource(R.string.tune_auto_preamp_refusal, UiText.Core(it).asString()), color = c.textDim, style = Type.small)
        }
        profile.preampDb?.let { db ->
            if (!model.protocol.preampFits(profile.bands, db)) {
                Text(
                    stringResource(
                        R.string.tune_preamp_outside_range,
                        UiText.Core(model.protocol.preampLabel).asString(),
                        Param.PREAMP.number(db, model.protocol.preampStep == 1.0),
                    ),
                    color = c.textDim,
                    style = Type.small,
                )
            }
        }
        device.interruptedSend?.let { why ->
            Text(
                stringResource(if (device.interruptedReadAgain) R.string.tune_send_interrupted_read_again else R.string.tune_send_interrupted, why.asString()),
                color = c.text,
                style = Type.small,
                modifier = Modifier.fillMaxWidth().clickable { device.dismissInterruptedSend() }.padding(vertical = 3.dp).testTag("send_interrupted"),
            )
        }
        if (device.bluetoothRefused) {
            Text(
                stringResource(R.string.bt_refused, device.protocol.caps.name),
                color = c.text,
                style = Type.small,
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).testTag("bt_refused"),
            )
        }
        if (device.link == Link.CONNECTED) {
            if (Proven.channel == BuildChannel.PERF && device.protocol.fiio != null && !device.hardwareVerified) {
                Text("Native beta recipe: not hardware tested. Readback verifies registers, not audio/persistence.", color = c.textDim, style = Type.small)
            }
            FamilyNotes(device)
            if ((!device.slotPicker || device.destinationSlot() != null) && (!device.protocol.eqReadOnly || device.protocol.usbWritesOff)) {
                issues.firstOrNull()?.let { Text(stringResource(R.string.tune_send_blocked, UiText.Core(it).asString()), color = c.textDim, style = Type.small) }
            }
            if (device.protocol.native) device.error?.let { Text(it.asString(), color = c.textDim, style = Type.small) }
        }
    }
}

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
        PairCard(
            overline = stringResource(R.string.tune_your_headphones),
            value = headphoneName,
            dotColor = origTint,
            shape = shape,
            tag = "pair_headphones",
            modifier = Modifier.weight(1f),
            onClick = { haptics.tap(); onPickHeadphones() },
        )
        PairCard(
            overline = stringResource(R.string.tune_simulate_target),
            value = targetName,
            dotColor = targTint,
            shape = shape,
            tag = "pair_target",
            modifier = Modifier.weight(1f),
            onClick = { haptics.tap(); onPickTarget() },
        )
    }
}

@Composable
private fun PairCard(
    overline: String,
    value: String,
    dotColor: androidx.compose.ui.graphics.Color,
    shape: RoundedCornerShape,
    tag: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = pal
    Column(
        modifier
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.grid, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(overline, style = Type.paramLabel, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(MaterialIcons.Rounded.ExpandMore, contentDescription = null, tint = c.textMute, modifier = Modifier.size(14.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Text(value, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StrengthAssistBar(
    model: AppModel,
    profile: Profile,
    sender: Sender,
    morphPct: Int,
    enabled: Boolean,
    allowManualPreampToggle: Boolean,
    onMorphPctChange: (Int) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val wholeDb = model.protocol.preampStep == 1.0
    val shownPreamp = remember(profile.bands, profile.preampDb, model.protocol) {
        runCatching { model.shownPreamp(profile) }.getOrDefault(0.0)
    }
    val peakDb = remember(profile.bands, model.protocol.shelfForm) {
        runCatching { Dsp.responseDb(profile.bands, model.protocol.shelfForm).maxOrNull()?.coerceAtLeast(0.0) ?: 0.0 }.getOrDefault(0.0)
    }
    val clipDb = (peakDb + shownPreamp).coerceAtLeast(0.0)
    val clipping = clipDb >= 0.15
    val autoPreamp = profile.preampDb == null
    val preampLabel = when {
        clipping -> stringResource(R.string.tune_preamp_clip_chip, oneDecimalDb(clipDb))
        autoPreamp -> stringResource(R.string.tune_preamp_auto_chip, Param.PREAMP.number(shownPreamp, wholeDb))
        else -> "${Param.PREAMP.number(shownPreamp, wholeDb)} dB"
    }

    ProtoCard(
        modifier = Modifier.testTag("strength_assist_bar"),
        paddingHorizontal = 10.dp,
        paddingVertical = 0.dp,
        spacing = 0.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(stringResource(R.string.tune_strength_label), style = Type.small, color = c.textDim, maxLines = 1)
            ProtoStepButton(
                icon = MaterialIcons.Rounded.Remove,
                description = stringResource(R.string.tune_step_decrease, stringResource(R.string.tune_strength_label)),
                enabled = enabled && morphPct > 0,
                onClick = { haptics.tap(); onMorphPctChange((morphPct - 5).coerceIn(0, 100)) },
                touchHeight = 40.dp,
                tag = "strength_minus",
            )
            ProtoSlider(
                fraction = (morphPct / 100f).coerceIn(0f, 1f),
                centered = false,
                enabled = enabled,
                onFractionChange = { f ->
                    val next = ((f * 100f / 5f).roundToInt() * 5).coerceIn(0, 100)
                    if (next != morphPct) {
                        if (next == 0 || next == 100) haptics.segTap() else haptics.tap()
                        onMorphPctChange(next)
                    }
                },
                modifier = Modifier.weight(1f),
                tag = "strength_slider",
            )
            ProtoStepButton(
                icon = MaterialIcons.Rounded.Add,
                description = stringResource(R.string.tune_step_increase, stringResource(R.string.tune_strength_label)),
                enabled = enabled && morphPct < 100,
                onClick = { haptics.tap(); onMorphPctChange((morphPct + 5).coerceIn(0, 100)) },
                touchHeight = 40.dp,
                tag = "strength_plus",
            )
            Text(
                text = "$morphPct%",
                style = Type.small,
                color = c.text,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.width(34.dp),
            )
            val pillShape = RoundedCornerShape(Radii.S)
            Box(
                Modifier
                    .height(28.dp)
                    .clip(pillShape)
                    .background(if (clipping) c.accent.copy(alpha = 0.16f) else c.surface2)
                    .border(1.dp, if (clipping) c.accent else c.grid, pillShape)
                    .clickable(enabled = enabled && (clipping || allowManualPreampToggle), role = Role.Button) {
                        if (sender.bypassed || sender.abBusy) return@clickable
                        haptics.segTap()
                        if (clipping) model.setPreampAuto(true)
                        else model.setPreampAuto(!autoPreamp)
                        model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
                    }
                    .padding(horizontal = 8.dp)
                    .testTag("preamp_assist_pill"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = preampLabel,
                    style = Type.small,
                    color = if (clipping || autoPreamp) c.accent else c.textDim,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun SimplifiedPill(s: Sender.OnDacSimplified, modifier: Modifier) {
    val note = simplifiedNote(s) ?: return
    val text = note + "\n" + stringResource(R.string.simplified_preview_max, oneDecimalDb(s.info.maxErrorDb))
    Text(
        text = text,
        style = Type.label,
        color = pal.text,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(Radii.L))
            .background(pal.surface2.copy(alpha = 0.88f))
            .border(1.dp, pal.grid, RoundedCornerShape(Radii.L))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("simplified_preview"),
    )
}

@Composable
internal fun GraphNotice(model: AppModel, modifier: Modifier) {
    val notice = model.graphNotice ?: return
    val alpha = remember(notice) { Animatable(1f) }
    LaunchedEffect(notice) {
        delay(1500)
        alpha.animateTo(0f, tween(450))
        if (model.graphNotice === notice) model.graphNotice = null
    }
    Text(
        text = notice.first.asString(),
        style = Type.label,
        color = pal.text,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .alpha(alpha.value)
            .clip(RoundedCornerShape(Radii.L))
            .background(pal.surface2.copy(alpha = 0.88f))
            .border(1.dp, pal.grid, RoundedCornerShape(Radii.L))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("graph_notice"),
    )
}
