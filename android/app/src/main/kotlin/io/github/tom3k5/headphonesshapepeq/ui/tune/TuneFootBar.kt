package io.github.tom3k5.headphonesshapepeq.ui.tune

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.DeviceProtocol
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyDevices
import io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.core.native.FiioCodec
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.NativeState
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.ProtoDialog
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SegmentTravel
import io.github.tom3k5.headphonesshapepeq.ui.kit.pressStart
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.rememberShadowSteps
import io.github.tom3k5.headphonesshapepeq.ui.sink
import io.github.tom3k5.headphonesshapepeq.ui.steppedShadow
import io.github.tom3k5.headphonesshapepeq.ui.waitUp
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What HOLD TO SEND is: touch handling and visual style key on [HoldKind], never on localized label text. */
enum class HoldKind { TAP_TO_CONNECT, SAVING, NO_DAC, READ_ONLY, CHOOSE_SLOT, PRESET, TAP_TO_READ, BLOCKED, FAILED, ON_DAC, SEND }

data class HoldView(
    val kind: HoldKind,
    val label: UiText,
    val eqBlocked: Boolean = false,
    val issues: List<String> = emptyList(),
    val onDac: Boolean = false,
)

fun holdView(p: Profile, device: DeviceController, sender: Sender, issues: List<String> = device.sendIssues(p)): HoldView {
    if (device.verifyingSave) return if (device.tapToConnect) HoldView(HoldKind.TAP_TO_CONNECT, UiText.res(R.string.hold_tap_to_connect)) else HoldView(HoldKind.SAVING, UiText.res(R.string.hold_saving))
    if (sender.sendingId == p.id || device.transferring) return HoldView(HoldKind.SAVING, UiText.res(R.string.hold_saving))
    if (device.tapToConnect) return HoldView(HoldKind.TAP_TO_CONNECT, UiText.res(R.string.hold_tap_to_connect))
    if (device.link == Link.NO_DAC) return HoldView(HoldKind.NO_DAC, UiText.res(R.string.hold_no_dac))
    if (device.protocol.eqReadOnly) return HoldView(HoldKind.READ_ONLY, UiText.Core(FamilyDevices.readOnlyLabel(device.protocol)), eqBlocked = true, issues = issues)
    if (p.bands.isEmpty()) return HoldView(HoldKind.BLOCKED, UiText.res(R.string.hold_no_eq), eqBlocked = true)
    if (device.slotPicker && (device.chosenSlot == null || device.destinationSlot() == null)) return HoldView(HoldKind.CHOOSE_SLOT, UiText.res(R.string.hold_choose_slot), eqBlocked = true)
    sender.presetFoot(p)?.let { return HoldView(HoldKind.PRESET, UiText.Plain(it), onDac = sender.isOnDac(p)) }
    if (issues.singleOrNull() == FamilyDevices.READ_FIRST) return HoldView(HoldKind.TAP_TO_READ, UiText.res(R.string.hold_tap_to_read))
    if (issues.isNotEmpty()) {
        val label = if (device.protocol.native) UiText.Core(DeviceTarget.blockLabel(issues)) else UiText.res(R.string.core_label_invalid_eq_edit_band)
        return HoldView(HoldKind.BLOCKED, label, eqBlocked = true, issues = issues)
    }
    return when {
        sender.failedFor(p) -> HoldView(HoldKind.FAILED, UiText.res(R.string.hold_failed))
        !device.busy && !device.scanning && playsOnDac(device, sender, p) -> HoldView(HoldKind.ON_DAC, UiText.res(R.string.hold_on_dac))
        else -> HoldView(HoldKind.SEND, UiText.res(R.string.hold_send))
    }
}

private const val SEND_HOLD_MS = 700
private const val TRANSFER_RAMP_TO = 0.85f
private val SLOT_CELL_PAD = 12.dp

/** Bottom EQ footer: optional multi-slot selector (`SlotRow`) + side-by-side `A/B` & `HOLD TO SEND / ON DAC`. */
@Composable
internal fun TuneFootBar(
    model: AppModel,
    profile: Profile,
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
    modifier: Modifier = Modifier,
) {
    val slots = device.slotPicker && device.link == Link.CONNECTED
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val numbered = !device.slotNames && (device.protocol.fiio?.userSlots?.size ?: 0) > 5
        val remembered = if (slots && numbered) device.chosenSlot?.let { slot -> device.slotName(slot)?.let { slot to it } } else null
        if (slots && device.protocol.fosi?.uac1 == true) {
            Text(
                stringResource(R.string.ds3_uac1_eq),
                color = pal.textDim,
                style = Type.small,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        remembered?.let { (slot, name) ->
            Text(
                stringResource(R.string.tune_slot_remembered, device.protocol.fiio?.slotLabels?.get(slot) ?: stringResource(R.string.tune_slot_fallback_label, slot), name),
                color = pal.text,
                style = Type.small.copy(
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (slots) {
            SlotRow(device, profile, sender, editor, sender.isOnDac(profile))
        }

        val onDacBands = sender.simplifiedOnDac(profile)?.bands
        val abLoudnessDeltaDb = remember(profile.bands, profile.preampDb, onDacBands, model.protocol, device.link, device.protocol, device.snapshot, device.settingValues) {
            computeAbLoudnessDeltaDb(model, profile, device, onDacBands)
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AbActionButton(
                sender = sender,
                profile = profile,
                bypassed = abBypassed,
                hasOriginal = hasOriginal,
                loudnessDeltaDb = abLoudnessDeltaDb,
                onClick = onToggleAb,
                modifier = Modifier.weight(1f).height(Grid.ACTION_H),
            )
            Box(
                Modifier
                    .weight(1.45f)
                    .height(Grid.ACTION_H)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                if (ev.changes.any { it.changedToDown() }) onBeforeSend()
                            }
                        }
                    },
            ) {
                HoldToSendButton(
                    model = model,
                    profile = profile,
                    device = device,
                    sender = sender,
                    issues = issues,
                    onDetails = actions::sendDetails,
                    onOpenDacTab = onOpenDacTab,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun computeAbLoudnessDeltaDb(
    model: AppModel,
    p: Profile,
    device: DeviceController,
    onDacBands: List<Band>? = null,
): Double =
    runCatching {
        val activeBands = onDacBands ?: p.bands
        val effectivePreamp = model.shownPreamp(if (onDacBands != null) p.copy(bands = onDacBands) else p)
        val rawDelta = Dsp.loudnessDeltaDb(activeBands, model.protocol.shelfForm, effectivePreamp)
        if (device.link == Link.CONNECTED && device.protocol.supportsAb) {
            val matchedBLevel = if (device.protocol.walkplay == DeviceProtocol.TRN) {
                (Math.round(rawDelta.coerceIn(device.protocol.preampMin, device.protocol.preampMax) * 100.0) / 100.0)
            } else {
                round(rawDelta).coerceIn(device.protocol.preampMin, device.protocol.preampMax)
            }
            rawDelta - matchedBLevel
        } else if (device.link == Link.CONNECTED && device.protocol.supportsSlotAb) {
            val t = device.protocol
            when {
                t.moondrop?.isPosition == true -> {
                    val globalA = (device.snapshot?.familyState as? FamilyState.Dawn)?.snapshot?.globalGain?.db ?: 0.0
                    val loudnessB = Dsp.loudnessDeltaDb(Dsp.POSITION_FACTORY_DEFAULT_BANDS, t.shelfForm, Dsp.POSITION_FACTORY_PRE_GAIN_DB)
                    Dsp.abResidualDb(globalA, rawDelta, loudnessB, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, t.moondrop!!.globalGainMinDb)
                }
                t.fiio?.bypassSlot != null -> {
                    val volRow = t.settings.firstOrNull { it.id == "volume" && it.writeEnabled && !it.reconnectsAfterWrite }
                    val volA = device.settingValues["volume"]?.value
                    if (volRow != null && volA != null) {
                        val stepDb = if (device.settingValues["volume-steps"]?.value == 1) 0.5 else 1.0
                        Dsp.abResidualDb(volA * stepDb, rawDelta, 0.0, stepDb, volRow.min * stepDb)
                    } else rawDelta
                }
                t.fosi != null -> {
                    val loudnessB = if (t.fosi?.uac1 == true) -Dsp.FOSI_UAC1_USER_SLOT_OFFSET_DB else 0.0
                    val volRow = t.settings.firstOrNull { it.id == FamilySettings.VOLUME && it.writeEnabled }
                    val volA = (device.snapshot?.familyState as? FamilyState.Fosi)?.snapshot?.settings?.volume
                        ?: device.settingValues[FamilySettings.VOLUME]?.value
                    if (volRow != null && volA != null) {
                        Dsp.abResidualDb(volA.toDouble(), rawDelta, loudnessB, 1.0, volRow.min.toDouble())
                    } else rawDelta - loudnessB
                }
                else -> rawDelta
            }
        } else {
            rawDelta
        }
    }.getOrDefault(0.0)

@Composable
private fun AbActionButton(
    sender: Sender,
    profile: Profile,
    bypassed: Boolean,
    hasOriginal: Boolean,
    loudnessDeltaDb: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    val enabled = !sender.abBusy && profile.bands.isNotEmpty()
    val dotColor = if (bypassed) originalCurveColor(c.shadowAlpha > 0.5f) else c.accent
    val title = if (bypassed) {
        stringResource(if (hasOriginal) R.string.tune_ab_original else R.string.tune_ab_bypass)
    } else {
        stringResource(R.string.tune_ab_corrected)
    }
    val showLoudness = abs(loudnessDeltaDb) >= 0.05 && profile.bands.isNotEmpty()
    val loudnessLine = if (showLoudness) stringResource(R.string.tune_ab_level_delta, formatSignedDb(loudnessDeltaDb)) else null

    Column(
        modifier
            .lift(shape, Lift.RAISED)
            .clip(shape)
            .background(if (bypassed) c.surface else c.surface2)
            .border(1.dp, if (bypassed) dotColor.copy(alpha = 0.65f) else c.grid, shape)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.segTap()
                onClick()
            }
            .padding(horizontal = 10.dp)
            .testTag("ab_button"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (enabled) dotColor else c.textMute)
            }
            Text(
                text = title,
                style = Type.segment,
                color = if (enabled) c.text else c.textMute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (loudnessLine != null) {
            Text(
                text = loudnessLine,
                style = Type.small.copy(fontSize = 9.sp, lineHeight = 11.sp),
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HoldToSendButton(
    model: AppModel,
    profile: Profile,
    device: DeviceController,
    sender: Sender,
    issues: List<String>,
    onDetails: () -> Unit,
    onOpenDacTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    val c = pal
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val view = holdView(profile, device, sender, issues)
    val context = LocalContext.current
    val label = when (val ui = view.label) {
        is UiText.Core -> CoreText.translateButtonLabel(context, ui.raw)
        else -> ui.asString()
    }
    val kindNow = rememberUpdatedState(view.kind)
    val eqBlockedNow = rememberUpdatedState(view.eqBlocked)
    val presetNow = rememberUpdatedState(view.kind == HoldKind.PRESET)
    val openDacNow = rememberUpdatedState(onOpenDacTab)
    val profileNow = rememberUpdatedState(profile)
    val detailsNow = rememberUpdatedState(onDetails)

    LaunchedEffect(view.issues) { device.logSendBlock(view.issues) }

    val saving = view.kind == HoldKind.SAVING
    val canSend = view.kind == HoldKind.SEND || saving
    val isOnDac = view.kind == HoldKind.ON_DAC || (view.kind == HoldKind.PRESET && view.onDac)
    val shown = remember { Animatable(0f) }
    val sending = sender.sendingId == profile.id

    LaunchedEffect(saving) { if (!saving) shown.snapTo(0f) }

    var sendAwaited by remember(profile.id) { mutableStateOf(false) }
    LaunchedEffect(profile.id, sending, sendAwaited) {
        if (sendAwaited && !sending) {
            sendAwaited = false
            if (sender.failedId == profile.id) haptics.fail() else haptics.land()
        }
    }
    LaunchedEffect(saving, sending, sender.sendProgress) {
        if (saving && sending && sender.sendProgress > shown.value) shown.animateTo(sender.sendProgress, tween(150))
    }
    LaunchedEffect(saving, sending, device.transferActive, device.transferEndMs) {
        if (!saving || sending) return@LaunchedEffect
        if (!device.transferActive) {
            if (shown.value < 1f) shown.animateTo(1f, tween(150))
        } else if (shown.value < TRANSFER_RAMP_TO) {
            val left = (device.transferEndMs - SystemClock.elapsedRealtime()).coerceAtLeast(120L).toInt()
            shown.animateTo(TRANSFER_RAMP_TO, tween(left, easing = LinearEasing))
        }
    }

    val shape = RoundedCornerShape(Radii.M)
    val holdBg = when {
        isOnDac -> c.ok.copy(alpha = 0.14f)
        canSend -> c.surface2
        else -> c.surface
    }
    val holdBorder = when {
        isOnDac -> c.ok.copy(alpha = 0.55f)
        canSend -> c.accent
        else -> c.grid
    }
    val holdShadow = rememberShadowSteps(shape, c.shadow)

    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (view.kind == HoldKind.NO_DAC || isOnDac) Modifier
                else Modifier.steppedShadow(
                    holdShadow,
                    radiusDp = { 8f * (1f - 0.6f * fill.value) },
                    offsetYDp = { 3f * (1f - 0.7f * fill.value) },
                    alpha = { 0.42f * c.shadowAlpha },
                ),
            )
            .clip(shape)
            .background(holdBg)
            .border(1.2.dp, holdBorder, shape)
            .semantics {
                role = Role.Button
                onClick(label = label) {
                    when (kindNow.value) {
                        HoldKind.NO_DAC -> { if (!device.connect()) openDacNow.value() }
                        HoldKind.TAP_TO_CONNECT, HoldKind.TAP_TO_READ -> device.connect()
                        HoldKind.PRESET -> openDacNow.value()
                        HoldKind.FAILED -> detailsNow.value()
                        HoldKind.SEND, HoldKind.ON_DAC -> if (!eqBlockedNow.value && !device.busy) {
                            sendAwaited = true
                            sender.send(profileNow.value)
                        }
                        else -> Unit
                    }
                    true
                }
            }
            .testTag("hold_to_send")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val held = profileNow.value
                    val heldTouches = model.touches
                    val heldSlot = device.destinationSlot()
                    val heldEpoch = device.connectionEpoch
                    down.consume()
                    if (eqBlockedNow.value) {
                        haptics.reject()
                        return@awaitEachGesture
                    }
                    if (presetNow.value) {
                        if (waitUp(down)) {
                            haptics.tap()
                            openDacNow.value()
                        }
                        return@awaitEachGesture
                    }
                    if (device.busy && kindNow.value != HoldKind.SAVING) {
                        haptics.reject()
                        return@awaitEachGesture
                    }
                    when (kindNow.value) {
                        HoldKind.SAVING -> return@awaitEachGesture
                        HoldKind.NO_DAC -> {
                            if (waitUp(down)) {
                                haptics.tap()
                                if (!device.connect()) openDacNow.value()
                            }
                            return@awaitEachGesture
                        }
                        HoldKind.TAP_TO_CONNECT, HoldKind.TAP_TO_READ -> {
                            if (waitUp(down) && !device.connect()) haptics.reject()
                            return@awaitEachGesture
                        }
                        else -> Unit
                    }
                    val failed = kindNow.value == HoldKind.FAILED
                    haptics.holdStart(SEND_HOLD_MS)
                    val animJob = scope.launch {
                        fill.snapTo(0f)
                        fill.animateTo(1f, tween(SEND_HOLD_MS, easing = LinearEasing))
                    }
                    var finished = false
                    var holdLive = true
                    try {
                        var quick = false
                        val up = withTimeoutOrNull(SEND_HOLD_MS.toLong() + 20L) {
                            waitUp(down) { quick = it < 210L }
                        }
                        if (up == null) {
                            animJob.cancel()
                            holdLive = false
                            haptics.release()
                            scope.launch { fill.animateTo(0f, tween(250)) }
                            val stillSame = model.effectiveProfile?.id == held.id &&
                                model.touches == heldTouches &&
                                device.destinationSlot() == heldSlot &&
                                device.connectionEpoch == heldEpoch
                            if (stillSame) {
                                sendAwaited = true
                                sender.send(held)
                            }
                            waitUp(down)
                        } else {
                            animJob.cancel()
                            holdLive = false
                            haptics.holdCancel(fill.value)
                            scope.launch { fill.animateTo(0f, tween(150)) }
                            if (quick && up && failed) detailsNow.value()
                        }
                        finished = true
                    } finally {
                        animJob.cancel()
                        if (holdLive) haptics.holdCancel(fill.value)
                        if (!finished) scope.launch { fill.snapTo(0f) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val barFrac = if (saving) shown.value else fill.value
        if (barFrac > 0.005f) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(barFrac)
                    .background(c.accent),
            )
        }
        val textColor = when {
            barFrac > 0.35f -> c.onAccent
            isOnDac -> c.ok
            canSend -> c.accent
            view.kind == HoldKind.FAILED -> c.accent
            else -> c.textDim
        }
        BasicText(
            text = label,
            style = Type.button.copy(color = textColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlotRow(
    device: DeviceController,
    profile: Profile,
    sender: Sender,
    editor: DacEditor,
    onDac: Boolean,
    modifier: Modifier = Modifier,
) {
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
    val chosenHolds = onDac || (target != null && device.holds(target, profile))
    val borderTint by animateColorAsState(
        if (chosenHolds) c.accent else c.text.copy(alpha = 0.22f),
        tween(200),
        label = "slot-border",
    )
    val ink by animateColorAsState(
        if (chosenHolds) c.accent else c.text,
        tween(200),
        label = "slot-ink",
    )
    val playing = device.playingSlot
    var renaming by remember(device.protocol) { mutableStateOf<Int?>(null) }
    if (fiio != null) renaming?.let { slot ->
        RenameSlotDialog(
            label = labels[slot] ?: stringResource(R.string.tune_slot_fallback_label, slot),
            current = names[slot].orEmpty(),
            length = fiio.nameLength,
            onDismiss = { renaming = null },
            onRename = { device.renameSlot(slot, it) },
        )
    }
    val named = device.slotNames
    val numbers = !named && slots.size > 5
    val well = RoundedCornerShape(Radii.M)
    val pill = RoundedCornerShape(Radii.S)
    val idx = slots.indexOf(target)
    val atState = animateFloatAsState(idx.coerceAtLeast(0).toFloat(), label = "slot")
    SegmentTravel(atState, idx.coerceAtLeast(0))
    val ds3Names = if (fosi == null) null else remember(names, slots) { slots.map { names.getValue(it) } }

    SlotWell(
        modifier = modifier
            .fillMaxWidth()
            .height(Grid.SEGMENT_H)
            .clip(well)
            .background(c.track)
            .sink(well, strength = 0.6f)
            .padding(Grid.INSET),
        count = slots.size,
        ds3Names = ds3Names,
        idx = idx,
    ) { w ->
        if (idx >= 0) {
            Box(
                Modifier
                    .offset { IntOffset((w * atState.value).roundToPx(), 0) }
                    .width(w)
                    .fillMaxHeight()
                    .lift(pill, Lift.RAISED)
                    .clip(pill)
                    .background(c.surface2)
                    .border(if (chosenHolds) 1.2.dp else 1.dp, borderTint, pill),
            )
        }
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
                        .pressStart(enabled = sender.sendingId == null && !sender.abBusy && !device.connecting && !device.renaming) {
                            if (!sel) haptics.segPress(atState, i)
                        }
                        .combinedClickable(
                            enabled = sender.sendingId == null && !sender.abBusy && !device.connecting && !device.renaming,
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
                    Text(
                        text = text,
                        style = Type.segment,
                        color = if (sel) ink else if (playing != null && slot != playing) c.textDim else c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (numbers && sel) {
                        Text(stringResource(R.string.tune_slot_user), style = Type.small, color = ink, maxLines = 1)
                    }
                    if (!sel && device.holds(slot, profile)) {
                        Box(Modifier.padding(top = 3.dp).width(16.dp).height(2.5.dp).background(c.accent, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotWell(
    modifier: Modifier,
    count: Int,
    ds3Names: List<String>?,
    idx: Int,
    content: @Composable (Dp) -> Unit,
) {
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
            with(density) { px.toDp() } + SLOT_CELL_PAD * 2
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

@Composable
private fun RenameSlotDialog(
    label: String,
    current: String,
    length: Int,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by remember { mutableStateOf(current) }
    val valid = name != current && name.isNotEmpty()
    ProtoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.tune_rename_title, label),
        icon = MaterialIcons.Outlined.Edit,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = FiioCodec.slotName(it, length) },
            label = { Text(stringResource(R.string.tune_rename_field_label, length)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(Radii.M),
            modifier = Modifier.fillMaxWidth().testTag("slot_name"),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            AppButton(
                text = stringResource(R.string.action_rename),
                enabled = valid,
                primary = true,
                onClick = { onDismiss(); onRename(name) },
                modifier = Modifier.weight(1f).testTag("slot_rename_confirm"),
            )
        }
    }
}

@Composable
internal fun FamilyNotes(device: DeviceController) {
    val target = device.protocol
    if (!target.isFamily) return
    val dim = pal.textDim
    val review = Proven.channel == BuildChannel.PERF
    when {
        target.moondrop?.writesBlocked == true -> Text(
            target.readOnlyIssue + ". HeadphonesShape PEQ reads the unit and logs what it holds (tag HspUsb); the DAC page shows its EQ slot and pre-gain.",
            color = dim,
            style = Type.small,
        )
        target.moondrop?.freedspMini == true -> Text(UiText.Core(MoondropCatalog.FREEDSP_MINI_NOTICE).asString(), color = dim, style = Type.small)
        target.readOnly -> Unit
        target.echo != null -> Unit
        target.moondrop != null -> {
            (device.snapshot?.familyState as? FamilyState.Dawn)?.bankNotice?.let { Text(UiText.Core(it).asString(), color = dim, style = Type.small) }
            device.returnIndex?.let { index ->
                Text(stringResource(R.string.tune_returned_note, target.moondrop?.writableIndex ?: 0, index), color = dim, style = Type.small)
                AppButton(
                    stringResource(R.string.tune_return_to_index, index),
                    onClick = { device.returnToPreviousIndex() },
                    modifier = Modifier.fillMaxWidth().testTag("return_index"),
                    enabled = !device.busy,
                )
            }
        }
        target.gen1 != null -> Unit
        target.fosi != null -> Unit
        else -> Text(
            if (review) {
                "${target.caps.bands} ${if (target.caps.types == setOf(FilterType.PEAK)) "PEAK bands" else "bands: peak, low shelf and high shelf"}, no preamp. HeadphonesShape PEQ assumes this DAC plays at 48 kHz; at 44.1 kHz every band sounds about 8 % lower. After SAVE the DAC reconnects; the send counts only after HeadphonesShape PEQ has read it back."
            } else {
                stringResource(R.string.tune_allegro_note)
            },
            color = dim,
            style = Type.small,
        )
    }
    if (device.verifyingSave) Text(stringResource(R.string.tune_verifying_save), color = dim, style = Type.small)
}
