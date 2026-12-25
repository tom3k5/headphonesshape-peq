package io.github.tom3k5.headphonesshapepeq.ui.dac

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.content.Context
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.DeviceSpecSummary
import io.github.tom3k5.headphonesshapepeq.core.DeviceSpecs
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.core.native.DacSetting
import io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SheetFrame
import io.github.tom3k5.headphonesshapepeq.core.native.SettingKind
import io.github.tom3k5.headphonesshapepeq.core.native.SettingReading
import io.github.tom3k5.headphonesshapepeq.core.native.SettingWriteOutcome
import io.github.tom3k5.headphonesshapepeq.core.native.VolumeTrim
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySettings
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.DacFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.LiftGuard
import io.github.tom3k5.headphonesshapepeq.ui.kit.placeFill
import io.github.tom3k5.headphonesshapepeq.ui.kit.sliderSign
import io.github.tom3k5.headphonesshapepeq.ui.kit.pressStart
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.detectHorizontalDragWithEnds
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.rememberShadowSteps
import io.github.tom3k5.headphonesshapepeq.ui.steppedShadow
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.TabHeader
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ChoiceSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.OwnRiskNotice
import io.github.tom3k5.headphonesshapepeq.ui.sink
import io.github.tom3k5.headphonesshapepeq.ui.tune.HOLD_MS
import io.github.tom3k5.headphonesshapepeq.ui.tune.ParamStepButton
import io.github.tom3k5.headphonesshapepeq.ui.tune.StackedValue
import io.github.tom3k5.headphonesshapepeq.ui.tune.VALUE_W
import io.github.tom3k5.headphonesshapepeq.ui.tune.waitUp
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What the page can say about one setting. */
private enum class Shown { VALUE, NO_REPLY, PENDING, NONE }

private val CARD = RoundedCornerShape(Radii.L)

/** Height of the footer line's slot above the page bar. */
private val FOOTER_H = 22.dp
/** Visual gap between distinct DAC screen groups (top block, peripheral section, sound/mode section, headphones). */
private val SECTION_EXTRA = Grid.GROUP

/** A queued write can outlive the pager's DAC page. Keep its controls and retries with the connection. */
internal class DacEdits {
    val pending = mutableStateMapOf<String, Int>()
    val sending = HashMap<String, Pair<Int, Int>>()
    var sendCount = 0
    val noReply = HashMap<String, SettingReading>()
    var scaleChange by mutableIntStateOf(0)
    var stepsBeforeWrite: Int? = null
    var volumeHeldThroughPass = -1
}

/**
 * DAC Settings: the settings of the connected DAC, left of EQ. The rows come from the device's own list
 * ([DeviceController.dacSettings]), so the page shows exactly what this DAC can do. Round 1 only READS: a tap or a drag on a real
 * DAC sends nothing, says so ([onNotSent]) and leaves the control on the value read. In the review preview
 * ([DeviceController.dacIsPreview]) the controls move locally and nothing touches USB.
 */
/** [onBack]: a row whose write takes the DAC off the bus (KA15 USB AUDIO, JA11 IN-LINE MIC) removes this page until the DAC is back; called when it is back and read, so the app can return here. */
@Composable
internal fun DacScreen(
    device: DeviceController,
    edits: DacEdits,
    top: Dp,
    bottom: Dp,
    onNotSent: (UiText) -> Unit,
    onBack: () -> Unit = {},
    connectedHeadphone: AutoEqCatalog.Entry? = null,
    onPickHeadphones: () -> Unit = {},
    fallbackDacName: String = device.protocol.caps.name,
    flatSending: Boolean = false,
    onResetEqToFlat: () -> Unit = {},
    onSettingCommitted: (String, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val target = device.dacTarget
    if (target == null) {
        OfflineDacPage(
            device = device,
            dacName = fallbackDacName,
            connectedHeadphone = connectedHeadphone,
            onPickHeadphones = onPickHeadphones,
            top = top,
            bottom = bottom,
        )
        return
    }
    // the target's own settings, and MAX VOLUME first on the Protocol Micro (DeviceController.pageRows)
    val settings = device.dacSettings
    val name = target.caps.name
    val preview = device.dacIsPreview
    val metrics = LocalAdaptiveMetrics.current
    val blocked = { label: String -> UiText.res(R.string.dac_not_sent_read_only, UiText.Core(label)) }
    // While waiting for USB permission (NEEDS_PERMISSION), tapping a control asks to connect instead of claiming the setting is read only.
    val onControlBlocked: (DacSetting) -> Unit = { s -> if (device.tapToConnect) device.connect() else onNotSent(blocked(s.label)) }
    val c = pal
    // Preview only: what the user moved, starting from the values this DAC showed on hardware (plus the header ids "rate" and "fw").
    val local = remember(preview, target) {
        mutableStateMapOf<String, Int>().also { m ->
            if (preview) {
                settings.filter { it.read != null }.forEach { m[it.id] = when (it.kind) {
                    SettingKind.TOGGLE -> 1
                    SettingKind.CHOICE -> 0
                    SettingKind.LEVEL -> it.min + (it.max - it.min) * 2 / 5
                    SettingKind.BALANCE -> 0
                } }
                m.putAll(target.settingsPreview)
            }
        }
    }
    // The list a long choice (FILTER, SCREEN OFF) has open; null = none.
    var choosing by remember(target) { mutableStateOf<String?>(null) }
    // A real DAC and a setting that is writeVerified: the value the user just set stays on the control until its write is answered
    // (the DAC's read-back then replaces it, or the control goes back to the value read). Taps made during a write wait their turn in the
    // controller's queue, the last choice per row wins (maintainer 16.11.2026: they used to be dropped); a drag sends only on release.
    val pending = edits.pending
    fun valueOf(id: String): Int? = if (preview) local[id] else pending[id] ?: device.settingValues[id]?.value
    // The newest write asked for each row that has no answer yet: its number and value. An answer settles the control only when it is the answer of that
    // newest write - an older write of the same value answering first does not (review 18.11.2026: tap 1, tap 2, tap 1 again, the first 1 read back 0).
    val sending = edits.sending
    var confirmMode by remember(target, device.link) { mutableStateOf<Pair<DacSetting, Int>?>(null) }
    fun send(s: DacSetting, v: Int, confirmed: Boolean = false) {
        val other = target.fosi?.switchesOff(s.id, v)
        if (!confirmed && target.fosi != null && (s.reconnectsAfterWrite || (other != null && valueOf(other) == 1))) {
            confirmMode = s to v
            return
        }
        // MAX VOLUME sends the EQ on the DAC again under the new level: a DAC holding an EQ HeadphonesShape PEQ cannot open has none to send, so the slider goes back and says why
        if (s.id == VolumeTrim.ID && device.trimNeedsSend()) {
            pending.remove(s.id)
            sending[s.id]?.let { pending[s.id] = it.second }
            onNotSent(UiText.res(R.string.dac_max_volume_send_first, name))
            return
        }
        val n = ++edits.sendCount
        val changesScale = s.id == "volume-steps"
        if (changesScale) {
            if (s.id !in sending) edits.stepsBeforeWrite = device.settingValues[s.id]?.value
            edits.scaleChange++
        }
        sending[s.id] = n to v
        pending[s.id] = v
        // a newer choice for the row keeps the control; an answer for an older one only reports a problem
        val settle = {
            if (sending[s.id]?.first == n) {
                sending.remove(s.id)
                if (pending[s.id] == v) pending.remove(s.id)
            }
        }
        device.writeSetting(s.id, v, confirmed = confirmed, onDropped = { settle() }) { outcome ->
            if (outcome == SettingWriteOutcome.NoReply) {
                // Remember only the readings still shown. The controller decides whether a retry actually needs a SET.
                device.settingValues[s.id]?.let { edits.noReply[s.id] = it }
                if (other != null) device.settingValues[other]?.let { edits.noReply[other] = it }
            } else if (outcome != null) edits.noReply -= s.id
            // A changed scale needs its coupled reread, even if the volume comes back identical. A queued
            // choice matching the previous answer is also Verified, but the queue skips the write and reread.
            if (changesScale) {
                if (outcome != SettingWriteOutcome.Verified) edits.volumeHeldThroughPass = -1
                else if (edits.stepsBeforeWrite != v) edits.volumeHeldThroughPass = device.settingsPasses
                edits.stepsBeforeWrite = device.settingValues[s.id]?.value
            }
            settle()
            // the DAC left the bus with this write and the page went with it: back to it once the DAC is back and read
            if (s.reconnectsAfterWrite && (outcome == SettingWriteOutcome.Verified || outcome is SettingWriteOutcome.Mismatch)) onBack()
            when (outcome) {
                SettingWriteOutcome.Verified -> onSettingCommitted(s.id, v)
                is SettingWriteOutcome.Mismatch -> {
                    onSettingCommitted(s.id, outcome.read)
                    onNotSent(UiText.res(R.string.dac_not_set_reads, UiText.Core(s.label), format(context, s, outcome.read)))
                }
                SettingWriteOutcome.NoReply -> onNotSent(UiText.res(R.string.dac_not_set_no_reply, name))
                SettingWriteOutcome.NotQuiet -> onNotSent(UiText.res(if (device.alarmVolumeFixed) R.string.dac_not_set_not_quiet_no_alarm else R.string.dac_not_set_not_quiet, UiText.Core(s.label)))
                null -> onNotSent(UiText.res(R.string.dac_not_set_busy, name))
            }
        }
    }
    fun pick(s: DacSetting, v: Int) {
        if (preview) {
            local[s.id] = v
            onSettingCommitted(s.id, v)
        }
        else if (v != valueOf(s.id) || (s.id !in sending && edits.noReply[s.id]?.let { it === device.settingValues[s.id] } == true)) send(s, v)
    }
    // The scroll area starts under the status bar (rows never draw behind the clock) and ends above the footer strip; a new DAC starts at the top.
    val scroll = remember(target) { ScrollState(0) }
    val leftScroll = remember(target) { ScrollState(0) }
    val rightScroll = remember(target) { ScrollState(0) }
    val bottomPad = bottom + FOOTER_H + Grid.GAP

    // DAC SETTINGS - 48 kHz - FW 1.2.0: a part the DAC did not answer is left out
    val infoParts = target.info.mapNotNull { i -> valueOf(i.id)?.let(i.format) }.toMutableList()
    val snapshotFw = if (!preview) device.snapshot?.firmware?.trim()?.takeIf { it.isNotEmpty() && it.first().isDigit() } else null
    if (target.info.none { it.id == "fw" || it.id == "fw2" } && snapshotFw != null) {
        infoParts.add("FW $snapshotFw")
    }
    val firmware = target.info.firstOrNull { it.id == "fw" || it.id == "fw2" }
        ?.let { i -> valueOf(i.id)?.let(i.format) }
        ?.removePrefix("FW ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: snapshotFw
    val header = (listOf(stringResource(R.string.dac_settings_header)) + infoParts.map { CoreText.translate(context, it) }).joinToString(" · ")
    val offersFlatEq = !preview && !target.eqReadOnly && !device.slotPicker &&
        target.settings.none { it.id == FamilySettings.EQ_SWITCH || it.id == FamilySettings.PRESET } &&
        target.moondrop == null
    val offersReset = device.resetOffered && device.resetEnabled
    val orderedSettings = remember(settings) { orderDacSettings(settings) }
    val settingsPass = device.settingsPasses

    val renderConnectAndNotices: @Composable () -> Unit = {
        if (target.moondrop?.freedspMini == true) Text(
            UiText.Core(io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog.FREEDSP_MINI_NOTICE).asString(),
            style = Type.small,
            color = c.textDim,
            modifier = Modifier.padding(start = 6.dp).testTag("dac_read_only_note"),
        )
        if (target.gen1?.testerWrite == true || target.ktMicro?.testerWrite == true || target.fiioTesterWrite) {
            OwnRiskNotice(Modifier.padding(start = 6.dp), align = TextAlign.Start)
        }
        if (!preview && device.tapToConnect) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .lift(CARD)
                    .background(c.surface, CARD)
                    .padding(16.dp)
                    .testTag("dac_connect_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.onboarding_dac_permission), style = Type.small, color = c.textDim)
                AppButton(
                    stringResource(R.string.status_tap_to_connect),
                    { device.connect() },
                    Modifier.fillMaxWidth().testTag("dac_connect_button"),
                    primary = true,
                )
            }
        }
    }

    val renderAudioChain: @Composable () -> Unit = {
        Text(
            stringResource(R.string.dac_chain_title),
            style = Type.paramLabel,
            color = c.textDim,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp),
        )
        AudioChainCard(
            target = target,
            slotCount = device.pickerSlots.size,
            slotNames = device.slotNames,
            firmware = firmware,
            headphone = connectedHeadphone,
            dacName = name,
            onPickHeadphones = onPickHeadphones,
        )
        (device.snapshot?.familyState as? io.github.tom3k5.headphonesshapepeq.core.native.FamilyState.FreeDspMini)?.let { mini ->
            Text(
                mini.pageLines().joinToString("\n") { CoreText.translate(context, it) },
                style = Type.small,
                color = c.textDim,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp).testTag("dac_mini_read"),
            )
        }
    }

    val renderHardwareSettings: @Composable () -> Unit = {
        if (orderedSettings.isNotEmpty()) {
            Text(
                stringResource(R.string.dac_settings_header),
                style = Type.paramLabel,
                color = c.textDim,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
            )
        }
        orderedSettings.forEachIndexed { i, s ->
            val shown: Shown
            val value: Int?
            if (preview) {
                value = local[s.id]
                shown = if (value != null) Shown.VALUE else Shown.NONE
            } else if (s.read == null) {
                value = null; shown = Shown.NONE
            } else if (device.link != Link.CONNECTED) {
                value = null; shown = Shown.PENDING
            } else {
                val r = pending[s.id] ?: device.settingValues[s.id]?.value
                value = r
                shown = when {
                    r != null -> Shown.VALUE
                    s.id == FamilySettings.SAMPLE_FORMAT && device.settingValues[s.id]?.note != null -> Shown.NONE
                    device.settingsRead -> Shown.NO_REPLY
                    else -> Shown.PENDING
                }
            }
            val dim = shown == Shown.NONE || (shown == Shown.PENDING && device.link != Link.CONNECTED)
            val levelMax = s.maxFor { id -> valueOf(id) }
            val epoch = device.connectionEpoch
            val scaleChange = edits.scaleChange
            val writable = !preview && s.writeEnabled && s.read != null && device.link == Link.CONNECTED
            val groupGap = if (i > 0 && hasDacSectionBreakBefore(orderedSettings, i)) SECTION_EXTRA else 0.dp
            if (s.kind == SettingKind.CHOICE && s.inlineChoice) InlineChoice(
                s, value, preview || writable, dim,
                onPick = { v -> pick(s, v) },
                onBlocked = { onControlBlocked(s) },
                modifier = Modifier.padding(top = groupGap),
            ) else SettingRow(
                s, value, shown, dim, preview || writable, levelMax,
                detail = when {
                    target.fosi == null -> null
                    s.id == FamilySettings.UPSAMPLING -> stringResource(R.string.ds3_upsampling)
                    s.id == FamilySettings.LED_COLOUR || s.id == FamilySettings.SAMPLE_FORMAT -> device.settingValues[s.id]?.note
                    else -> null
                },
                canDrag = check@{
                    if (device.connectionEpoch != epoch || device.dacIsPreview != preview || device.dacTarget != target) return@check false
                    if (preview) return@check true
                    if (device.link != Link.CONNECTED) return@check false
                    val reading = device.settingValues[s.id] ?: return@check false
                    val read = reading.value ?: return@check false
                    val rule = s.maxRule ?: return@check true
                    val steps = device.settingValues[rule.settingId]?.value ?: return@check false
                    scaleChange == edits.scaleChange && rule.settingId !in pending && !device.settingsReading &&
                        settingsPass > edits.volumeHeldThroughPass && rule.maxima.getOrNull(steps) == levelMax && read in s.min..levelMax
                },
                onMove = { v -> if (preview) local[s.id] = v else pending[s.id] = v },
                onCommit = { v -> if (preview) onSettingCommitted(s.id, v) else send(s, v) },
                onCancel = { if (!preview) { pending.remove(s.id); sending[s.id]?.let { pending[s.id] = it.second } } },
                onPick = { v -> pick(s, v) },
                onBlocked = { onControlBlocked(s) },
                onOpen = { if (!preview && device.tapToConnect) device.connect() else choosing = s.id },
                modifier = Modifier.padding(top = groupGap),
            )
            if (s.id == VolumeTrim.ID) Text(
                stringResource(R.string.dac_max_volume_note), style = Type.small, color = c.textDim,
                modifier = Modifier.padding(start = 6.dp).testTag("dac_note_${s.id}"),
            )
        }
    }

    val renderSafety: @Composable () -> Unit = {
        if (offersFlatEq || offersReset) {
            Text(
                stringResource(R.string.dac_safety_title),
                style = Type.paramLabel,
                color = c.textDim,
                modifier = Modifier.padding(start = 6.dp, top = SECTION_EXTRA),
            )
            if (offersFlatEq) {
                val snap = if (device.link == Link.CONNECTED) device.snapshot else null
                val hasCustomCurve = remember(snap) { snap?.hasActiveEqCurve() }
                FlatEqRow(
                    connected = device.link == Link.CONNECTED,
                    tapToConnect = device.tapToConnect,
                    hasCustom = hasCustomCurve,
                    sending = flatSending || device.transferring,
                    onConnect = { device.connect() },
                    onHoldComplete = onResetEqToFlat,
                    onQuickTap = { onNotSent(UiText.res(R.string.dac_flat_eq_hold_hint)) },
                )
            }
            if (offersReset) {
                val resetRunning = device.resetUi is ResetUi.Running || device.resetUi == ResetUi.Restoring
                ResetRow(
                    connected = device.link == Link.CONNECTED && !device.busy && !device.transferring,
                    tapToConnect = device.tapToConnect,
                    sending = resetRunning,
                    onConnect = { device.connect() },
                    onHoldComplete = { device.askFactoryReset() },
                    onQuickTap = { onNotSent(UiText.res(R.string.dac_factory_reset_hold_hint)) },
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (metrics.isTwoPane) {
            // Material 3 Feed / 2-Column Adaptive Grid: Left = Audio Chain + Safety, Right = Hardware Controls.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = top)
                    .padding(horizontal = metrics.outerMargin),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                TabHeader(
                    title = name.uppercase(),
                    subtitle = header,
                    titleTag = "dac_title",
                    subtitleTag = "dac_header",
                )
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.paneGap),
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(leftScroll)
                            .padding(bottom = bottomPad),
                        verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                    ) {
                        renderConnectAndNotices()
                        renderAudioChain()
                        renderSafety()
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rightScroll)
                            .padding(bottom = bottomPad),
                        verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                    ) {
                        renderHardwareSettings()
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = top)
                    .verticalScroll(scroll)
                    .padding(bottom = bottomPad)
                    .padding(horizontal = metrics.outerMargin),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                TabHeader(
                    title = name.uppercase(),
                    subtitle = header,
                    titleTag = "dac_title",
                    subtitleTag = "dac_header",
                )
                renderConnectAndNotices()
                renderAudioChain()
                renderHardwareSettings()
                renderSafety()
            }
        }
        confirmMode?.let { (row, value) ->
            val choice = CoreText.translate(context, row.options[value])
            SheetFrame(onDismiss = { confirmMode = null }) {
                Text(when (row.id) {
                    FamilySettings.UPSAMPLING -> stringResource(R.string.ds3_enable_upsampling)
                    FamilySettings.EQ_SWITCH -> stringResource(R.string.ds3_enable_eq)
                    FamilySettings.USB_MODE -> stringResource(R.string.ds3_usb_restart, choice)
                    else -> stringResource(R.string.ds3_game_disconnect, choice)
                })
                val action = if (row.reconnectsAfterWrite) stringResource(R.string.ds3_switch, choice) else stringResource(R.string.ds3_turn_on)
                AppButton(action, {
                    confirmMode = null
                    send(row, value, confirmed = true)
                }, Modifier.fillMaxWidth(), primary = true)
                AppButton(stringResource(R.string.action_cancel), { confirmMode = null }, Modifier.fillMaxWidth())
            }
        }
        choosing?.let { id -> settings.firstOrNull { it.id == id } }?.let { s ->
            val current = valueOf(s.id)
            ChoiceSheet(
                CoreText.translate(context, s.label), s.options.map { CoreText.translate(context, it) }, current,
                onPick = { i ->
                    if (preview) {
                        local[s.id] = i
                        onSettingCommitted(s.id, i)
                    }
                    else if (device.tapToConnect) { choosing = null; device.connect() }
                    else if (s.writeEnabled && device.link == Link.CONNECTED) pick(s, i)
                    else if (i != current) onNotSent(blocked(s.label))
                },
                onDone = { choosing = null },
            )
        }
        // The one small line at the bottom of the page.
        val line = when {
            device.writeTestLine != null -> device.writeTestLine
            preview -> "PREVIEW - NOTHING IS SENT" // review hook only
            device.tapToConnect -> stringResource(R.string.dac_footer_tap_to_connect)
            device.link == Link.CONNECTED && device.settingsReading -> stringResource(R.string.dac_footer_reading)
            else -> null
        }
        // A strip in the page colour from the screen bottom up past the line: rows that scroll under it end clean, the line never
        // sits on a row, and nothing shows through the page bar's rounded corners.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom + FOOTER_H).background(c.bg))
        if (line != null) Text(
            line,
            style = Type.small,
            color = c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = bottom + 2.dp)
                .then(if (device.tapToConnect && !preview) Modifier.clickable { device.connect() } else Modifier)
                .testTag("dac_footer"),
        )
    }
}

/** The text of a value: OFF / ON, the option, the raw number, CENTER / L n / R n. */
private fun format(context: Context, s: DacSetting, v: Int): String = when (s.kind) {
    SettingKind.TOGGLE -> CoreText.translate(context, s.options.getOrElse(v) { "--" })
    SettingKind.CHOICE -> CoreText.translate(context, s.shortOption(v))
    SettingKind.LEVEL -> s.valueText?.invoke(v) ?: if (s.scale > 1) "%.1f".format(java.util.Locale.ROOT, v.toDouble() / s.scale) else v.toString() // dB rows hold tenths (scale 10); a row with valueText words its own value
    SettingKind.BALANCE -> if (v == 0) context.getString(R.string.dac_balance_center) else if (v < 0) context.getString(R.string.dac_balance_left, -v) else context.getString(R.string.dac_balance_right, v) // the side the sound moves to, like FiiO Control
}

/**
 * A choice whose options are few and picked all the time (the DUSK-SP presets, [DacSetting.inlineChoice]): every option is a full-width button on the page itself, the current one in the selected style;
 * one tap picks it. No dropdown, no sheet, no row label (the buttons are the row).
 */
@Composable
private fun InlineChoice(s: DacSetting, value: Int?, live: Boolean, dim: Boolean, onPick: (Int) -> Unit, onBlocked: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth().alpha(if (dim) 0.4f else 1f).testTag("dac_inline_${s.id}"), verticalArrangement = Arrangement.spacedBy(Grid.GAP)) {
        s.options.forEachIndexed { i, label ->
            AppButton(
                label,
                { if (live) onPick(i) else if (i != value) onBlocked() },
                Modifier.fillMaxWidth().testTag("dac_inline_${s.id}_$i"),
                primary = i == value,
            )
        }
    }
}

/** A row in the language of TuneScreen's ParamRow: the label over the value on the left, the control in a well on the right. */
@Composable
private fun SettingRow(
    s: DacSetting, value: Int?, shown: Shown, dim: Boolean, live: Boolean, max: Int, detail: String?, canDrag: () -> Boolean,
    onMove: (Int) -> Unit, onCommit: (Int) -> Unit, onCancel: () -> Unit, onPick: (Int) -> Unit, onBlocked: () -> Unit, onOpen: () -> Unit, modifier: Modifier,
) {
    val context = LocalContext.current
    val c = pal
    Row(
        modifier
            .fillMaxWidth()
            .height(Grid.ROW)
            .lift(CARD)
            .background(c.surface, CARD)
            .padding(start = Grid.TEXT)
            .testTag("dac_row_${s.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A writable toggle already shows its state in the well. Keep the warning in the row's label column.
        val warning = detail?.takeIf { s.id == FamilySettings.UPSAMPLING && !s.readOnly && shown == Shown.VALUE }
        val labelWidth = if (warning != null) Modifier.fillMaxWidth(0.45f) else Modifier.width(VALUE_W - Grid.TEXT)
        Box(labelWidth.fillMaxHeight().testTag("dac_value_${s.id}"), contentAlignment = Alignment.CenterStart) {
            if (warning != null) Column {
                Text(CoreText.translate(context, s.label), style = Type.paramLabel, color = c.textDim, maxLines = 1)
                BasicText(warning, style = Type.small.copy(color = c.text), maxLines = 2,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Type.small.fontSize, stepSize = 1.sp))
            } else when (shown) {
                Shown.VALUE -> StackedValue(CoreText.translate(context, s.label), format(context, s, requireNotNull(value)), if (s.kind == SettingKind.LEVEL) s.unit else "", c.text, fit = s.kind == SettingKind.CHOICE || detail != null)
                else -> androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.Center) {
                    Text(CoreText.translate(context, s.label), style = Type.paramLabel, color = c.textDim, maxLines = 1)
                    Text(
                        when (shown) { Shown.NO_REPLY -> stringResource(R.string.dac_no_reply); Shown.PENDING -> "..."; else -> "--" },
                        style = if (shown == Shown.NO_REPLY) Type.segment else Type.value, color = c.textDim, maxLines = 1, softWrap = false,
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(Grid.INSET).alpha(if (dim) 0.4f else 1f)) {
            if (s.readOnly) ReadOnlyWell(s, detail)
            else when (s.kind) {
                SettingKind.TOGGLE, SettingKind.CHOICE ->
                    if (s.longChoice) ChoiceButton(s, value, onOpen) else OptionWell(s, value, live, onPick, onBlocked)
                SettingKind.LEVEL -> DacSliderWithSteps(s, value, s.min, max, false, live, canDrag, onMove, onCommit, onCancel, onBlocked)
                SettingKind.BALANCE -> DacSliderWithSteps(s, value, -s.max, s.max, true, live, canDrag, onMove, onCommit, onCancel, onBlocked)
            }
        }
    }
}

/** Shared DAC action row: stacked status on the left and a hold-to-trigger pill on the right. */
@Composable
private fun HoldActionRow(
    title: String,
    statusText: String?,
    pillLabel: String,
    connected: Boolean,
    tapToConnect: Boolean,
    active: Boolean,
    sending: Boolean,
    rowTag: String,
    holdTag: String,
    onConnect: () -> Unit,
    onHoldComplete: () -> Unit,
    onQuickTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val activeState = rememberUpdatedState(active)
    val connectState = rememberUpdatedState(tapToConnect)
    val onConnectNow = rememberUpdatedState(onConnect)
    val onDoneNow = rememberUpdatedState(onHoldComplete)
    val onQuickTapNow = rememberUpdatedState(onQuickTap)

    val pill = RoundedCornerShape(Radii.M)
    val pillShadow = rememberShadowSteps(pill, c.shadow)

    Row(
        modifier
            .fillMaxWidth()
            .height(Grid.ROW)
            .lift(CARD)
            .background(c.surface, CARD)
            .padding(start = Grid.TEXT)
            .testTag(rowTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(VALUE_W - Grid.TEXT)
                .fillMaxHeight()
                .alpha(if (!connected && !tapToConnect) 0.4f else 1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (statusText == null) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(title, style = Type.paramLabel, color = c.textDim, maxLines = 1)
                    Text("...", style = Type.value, color = c.textDim, maxLines = 1, softWrap = false)
                }
            } else {
                StackedValue(
                    title,
                    statusText,
                    "",
                    if (active || sending) c.text else c.textDim,
                    fit = true,
                )
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(Grid.INSET)
                .then(
                    if (active) Modifier.steppedShadow(
                        pillShadow,
                        radiusDp = { 10f * (1f - 0.6f * fill.value) },
                        offsetYDp = { 4f * (1f - 0.7f * fill.value) },
                        alpha = { 0.45f * c.shadowAlpha },
                    )
                    else Modifier,
                )
                .clip(pill)
                .background(if (sending) c.accent else if (active) c.fill else c.surface2)
                .testTag(holdTag)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        if (!activeState.value) {
                            if (connectState.value && waitUp(down)) {
                                haptics.tap()
                                onConnectNow.value()
                            } else {
                                haptics.reject()
                            }
                            return@awaitEachGesture
                        }
                        haptics.holdStart(HOLD_MS)
                        val job = scope.launch {
                            fill.snapTo(0f)
                            fill.animateTo(1f, tween(HOLD_MS, easing = LinearEasing))
                        }
                        var finished = false
                        var holdLive = true
                        try {
                            var quick = false
                            val done = withTimeoutOrNull(HOLD_MS.toLong() + 20) {
                                waitUp(down) { quick = it < 210L }
                            }
                            if (done == null) {
                                job.cancel()
                                holdLive = false
                                if (activeState.value) {
                                    haptics.release()
                                    onDoneNow.value()
                                } else {
                                    haptics.fail()
                                }
                                scope.launch { fill.animateTo(0f, tween(250)) }
                                waitUp(down)
                            } else {
                                job.cancel()
                                holdLive = false
                                haptics.holdCancel(fill.value)
                                scope.launch { fill.animateTo(0f, tween(150)) }
                                if (quick && done == true) onQuickTapNow.value()
                            }
                            finished = true
                        } finally {
                            job.cancel()
                            if (holdLive) haptics.holdCancel(fill.value)
                            if (!finished) scope.launch { fill.snapTo(0f) }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(fill.value)
                        .background(c.accent),
                )
            }
            val pillColor = when {
                sending -> c.onAccent
                active -> c.bg
                tapToConnect -> c.text
                else -> c.textMute
            }
            BasicText(
                text = pillLabel,
                style = Type.button.copy(color = pillColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }
}

/** Row for single-slot DACs without a hardware Default/Bypass slot: hold-to-bypass pill matching HoldToSend. */
@Composable
private fun FlatEqRow(
    connected: Boolean,
    tapToConnect: Boolean,
    hasCustom: Boolean?,
    sending: Boolean,
    onConnect: () -> Unit,
    onHoldComplete: () -> Unit,
    onQuickTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = connected && hasCustom == true && !sending
    val statusText = when {
        !connected || hasCustom == null -> null
        sending -> stringResource(R.string.dac_flat_eq_clearing)
        hasCustom -> stringResource(R.string.dac_flat_eq_active)
        else -> stringResource(R.string.dac_flat_eq_already)
    }
    val pillLabel = when {
        sending -> stringResource(R.string.dac_flat_eq_clearing)
        active -> stringResource(R.string.dac_flat_eq_off_action)
        tapToConnect -> stringResource(R.string.hold_tap_to_connect)
        !connected || hasCustom == null -> "..."
        else -> stringResource(R.string.dac_flat_eq_off_pill)
    }
    HoldActionRow(
        title = stringResource(R.string.dac_flat_eq_title),
        statusText = statusText,
        pillLabel = pillLabel,
        connected = connected,
        tapToConnect = tapToConnect,
        active = active,
        sending = sending,
        rowTag = "dac_row_flat_eq",
        holdTag = "dac_flat_eq_hold",
        onConnect = onConnect,
        onHoldComplete = onHoldComplete,
        onQuickTap = onQuickTap,
        modifier = modifier,
    )
}

/** FACTORY RESET: hold-to-trigger action row matching FlatEqRow and HoldToSend. */
@Composable
private fun ResetRow(
    connected: Boolean,
    tapToConnect: Boolean,
    sending: Boolean,
    onConnect: () -> Unit,
    onHoldComplete: () -> Unit,
    onQuickTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = connected && !sending
    val statusText = if (!connected) null else stringResource(R.string.dac_factory_reset_status)
    val pillLabel = when {
        active -> stringResource(R.string.dac_factory_reset_action)
        tapToConnect -> stringResource(R.string.hold_tap_to_connect)
        else -> "..."
    }
    HoldActionRow(
        title = stringResource(R.string.dac_factory_reset),
        statusText = statusText,
        pillLabel = pillLabel,
        connected = connected,
        tapToConnect = tapToConnect,
        active = active,
        sending = sending,
        rowTag = "dac_row_factory_reset",
        holdTag = "dac_factory_reset_hold",
        onConnect = onConnect,
        onHoldComplete = onHoldComplete,
        onQuickTap = onQuickTap,
        modifier = modifier,
    )
}

/**
 * Connected headphones selector on the DAC page (paired locally with the DAC for AutoEQ target recommendations).
 */
@Composable
private fun HeadphonesRow(
    headphone: AutoEqCatalog.Entry?,
    dacName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val well = RoundedCornerShape(Radii.M)
    val leftValue = headphone?.formFactor?.uppercase() ?: stringResource(R.string.dac_headphones_default_short)
    val rightText = headphone?.name ?: dacName
    Row(
        modifier
            .fillMaxWidth()
            .height(Grid.ROW)
            .lift(CARD)
            .background(c.surface, CARD)
            .padding(start = Grid.TEXT)
            .testTag("dac_row_headphones"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(VALUE_W - Grid.TEXT).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.Center) {
                BasicText(
                    stringResource(R.string.dac_headphones),
                    style = Type.paramLabel.copy(
                        color = c.textDim,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = Type.paramLabel.fontSize, stepSize = 0.5.sp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(1.dp))
                BasicText(
                    leftValue,
                    style = Type.value.copy(
                        color = c.text,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = Type.value.fontSize, stepSize = 1.sp),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(Grid.INSET)) {
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(well)
                    .background(c.track)
                    .sink(well)
                    .clickable { haptics.tap(); onClick() }
                    .padding(horizontal = Grid.TEXT)
                    .testTag("dac_choice_headphones"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                    BasicText(
                        rightText,
                        style = Type.segment.copy(
                            color = if (headphone != null) c.text else c.textDim,
                            lineHeight = Type.segment.fontSize,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both,
                            ),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = Type.small.fontSize, maxFontSize = Type.segment.fontSize, stepSize = 1.sp),
                    )
                }
                Icon(MaterialIcons.Outlined.ExpandMore, contentDescription = null, tint = c.textDim)
            }
        }
    }
}

/** Unified Audio Chain card: expandable 1-line DAC hardware capabilities + OPRA connected headphone model. */
@Composable
private fun AudioChainCard(
    target: DeviceTarget,
    slotCount: Int,
    slotNames: Boolean,
    firmware: String?,
    headphone: AutoEqCatalog.Entry?,
    dacName: String,
    onPickHeadphones: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val summary = remember(target, slotCount, slotNames) {
        DeviceSpecs.summarize(target, slotCount = slotCount, slotNames = slotNames)
    }
    var expanded by remember(target) { mutableStateOf(false) }
    val rateKhz = (summary.sampleRateHz / 1000).coerceAtLeast(1)
    val well = RoundedCornerShape(Radii.M)
    val leftValue = headphone?.formFactor?.uppercase() ?: stringResource(R.string.dac_headphones_default_short)
    val rightText = headphone?.name ?: dacName

    Column(
        Modifier
            .fillMaxWidth()
            .lift(CARD)
            .clip(CARD)
            .background(c.surface)
            .animateContentSize(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { haptics.tap(); expanded = !expanded }
                .padding(horizontal = Grid.TEXT, vertical = 12.dp)
                .testTag("dac_specs_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.dac_specs_title), style = Type.paramLabel, color = c.textDim, maxLines = 1)
                    Text(
                        pluralStringResource(R.plurals.dac_specs_summary_line, summary.bandCount, summary.bandCount, summary.filterCodes, rateKhz),
                        style = Type.segment,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.uac1Only) {
                    SpecsBadge(stringResource(R.string.dac_specs_uac1_badge))
                } else if (summary.readOnly) {
                    SpecsBadge(stringResource(R.string.dac_specs_read_only_badge))
                }
                Icon(
                    if (expanded) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = c.textDim,
                )
            }
            if (expanded) {
                SpecsDetailGrid(summary, rateKhz, firmware)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.grid))
        Row(
            Modifier
                .fillMaxWidth()
                .height(Grid.ROW)
                .padding(start = Grid.TEXT)
                .testTag("dac_row_headphones"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(VALUE_W - Grid.TEXT).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                Column(verticalArrangement = Arrangement.Center) {
                    BasicText(
                        stringResource(R.string.dac_headphones),
                        style = Type.paramLabel.copy(
                            color = c.textDim,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = Type.paramLabel.fontSize, stepSize = 0.5.sp),
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.height(1.dp))
                    BasicText(
                        leftValue,
                        style = Type.value.copy(
                            color = c.text,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = Type.value.fontSize, stepSize = 1.sp),
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight().padding(Grid.INSET)) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .clip(well)
                        .background(c.track)
                        .sink(well)
                        .clickable { haptics.tap(); onPickHeadphones() }
                        .padding(horizontal = Grid.TEXT)
                        .testTag("dac_choice_headphones"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        BasicText(
                            rightText,
                            style = Type.segment.copy(
                                color = if (headphone != null) c.text else c.textDim,
                                lineHeight = Type.segment.fontSize,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both,
                                ),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = Type.small.fontSize, maxFontSize = Type.segment.fontSize, stepSize = 1.sp),
                        )
                    }
                    Icon(MaterialIcons.Outlined.ExpandMore, contentDescription = null, tint = c.textDim)
                }
            }
        }
    }
}

@Composable
private fun SpecsBadge(label: String) {
    val c = pal
    Box(
        Modifier
            .clip(RoundedCornerShape(Radii.S))
            .background(c.surface2)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(label, style = Type.small, color = c.accent, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SpecsDetailGrid(summary: DeviceSpecSummary, rateKhz: Int, firmware: String?) {
    val renameSuffix = if (summary.slotRenameSupported) stringResource(R.string.dac_specs_rename_yes) else ""
    val slotsText = "${summary.slotCount}$renameSuffix"
    val rows = listOf(
        stringResource(R.string.dac_specs_bands) to "${summary.bandCount}",
        stringResource(R.string.dac_specs_filters) to summary.filterCodes,
        stringResource(R.string.dac_specs_gain) to summary.gainRangeLabel,
        stringResource(R.string.dac_specs_preamp) to "${summary.preampRangeLabel} (${summary.preampStepLabel})",
        stringResource(R.string.dac_specs_rate) to "$rateKhz kHz",
        stringResource(R.string.dac_specs_slots) to slotsText,
        stringResource(R.string.dac_specs_firmware) to (firmware ?: "--"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (k, v) ->
                    Column(Modifier.weight(1f)) {
                        Text(k, style = Type.small, color = pal.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(v, style = Type.label, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A choice with more options than fit side by side: a pressed-in well with the current option in full; a tap opens the list. */
@Composable
private fun ChoiceButton(s: DacSetting, value: Int?, onOpen: () -> Unit) {
    val context = LocalContext.current
    val c = pal
    val haptics = LocalHaptics.current
    val well = RoundedCornerShape(Radii.M)
    Row(
        Modifier
            .fillMaxSize()
            .clip(well)
            .background(c.track)
            .sink(well)
            .clickable { haptics.tap(); onOpen() }
            .padding(horizontal = Grid.TEXT)
            .testTag("dac_choice_${s.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // a long option name (EMBER-01 FILTER: SHORT DELAY SHARP ROLL-OFF) steps down to the app's smaller text sizes before it is cut, like the profile name on Tune
        BasicText(
            value?.let { CoreText.translate(context, s.options.getOrElse(it) { "--" }) } ?: "--",
            style = Type.segment.copy(color = c.text), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            autoSize = TextAutoSize.StepBased(minFontSize = Type.small.fontSize, maxFontSize = Type.segment.fontSize, stepSize = 1.sp),
        )
        Icon(MaterialIcons.Outlined.ExpandMore, contentDescription = null, tint = c.textDim)
    }
}

/** A row no build can write (USB AUDIO: [DacSetting.readOnly]): the value stays on the left; the right side is a still well that says so, with nothing to tap and no list behind it. */
@Composable
private fun ReadOnlyWell(s: DacSetting, detail: String?) {
    val c = pal
    val well = RoundedCornerShape(Radii.M)
    Box(Modifier.fillMaxSize().clip(well).background(c.track).testTag("dac_readonly_${s.id}"), contentAlignment = Alignment.Center) {
        Text(detail ?: stringResource(R.string.dac_read_only), style = Type.small, color = c.textDim, maxLines = 1, softWrap = false)
    }
}

/** OFF | ON, or the 2-3 options: a pressed-in well with a raised orange pill on the chosen one (the filter type row's language). */
@Composable
private fun OptionWell(s: DacSetting, value: Int?, live: Boolean, onPick: (Int) -> Unit, onBlocked: () -> Unit) {
    val context = LocalContext.current
    val c = pal
    val haptics = LocalHaptics.current
    val well = RoundedCornerShape(Radii.M)
    val pill = RoundedCornerShape(Radii.S)
    val atState = animateFloatAsState((value ?: 0).toFloat(), label = "dac-option")
    BoxWithConstraints(
        Modifier.fillMaxSize().clip(well).background(c.track).sink(well).padding(Grid.INSET).testTag("dac_well_${s.id}"),
    ) {
        val w = maxWidth / s.options.size
        if (value != null) Box(
            Modifier.offset { IntOffset((w * atState.value).roundToPx(), 0) }.width(w).fillMaxHeight().lift(pill, Lift.RAISED).background(c.accent, pill),
        )
        Row(Modifier.fillMaxSize()) {
            s.options.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        // the pair: the start at the press, the end 120 ms later (the pick may reach the well late or not at all)
                        .pressStart(live) { if (i != value) haptics.segTap() }
                        .clickable {
                            if (live) onPick(i)
                            else if (i != value) { haptics.reject(); onBlocked() }
                        }
                        .testTag("dac_option_${s.id}_$i"),
                    contentAlignment = Alignment.Center,
                ) {
                    val color = if (i == value) c.onAccent else c.text
                    if (s.id == FamilySettings.GAME || s.id == FamilySettings.UPSAMPLING) {
                        val option = if (s.id == FamilySettings.UPSAMPLING && i == 1) stringResource(R.string.ds3_on_no_eq) else CoreText.translate(context, label)
                        BasicText(option, style = Type.segment.copy(color = color), maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = Type.small.fontSize, maxFontSize = Type.segment.fontSize, stepSize = 1.sp))
                    } else Text(CoreText.translate(context, label), style = Type.segment, color = color, maxLines = 1)
                }
            }
        }
    }
}

/** DAC setting slider flanked by micro-step `-` and `+` buttons matching Precision PEQ controls. */
@Composable
private fun DacSliderWithSteps(
    s: DacSetting,
    value: Int?,
    min: Int,
    max: Int,
    centered: Boolean,
    live: Boolean,
    canDrag: () -> Boolean,
    onMove: (Int) -> Unit,
    onCommit: (Int) -> Unit,
    onCancel: () -> Unit,
    onBlocked: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val labelText = CoreText.translate(context, s.label)
    val canDecrease = value != null && value > min
    val canIncrease = value != null && value < max
    val stepBy: (Int) -> Unit = { dir ->
        if (!live) {
            if (value != null) {
                haptics.reject()
                onBlocked()
            }
        } else if (value == null || !canDrag()) {
            haptics.reject()
        } else {
            val next = (value + dir).coerceIn(min, max)
            if (next == value) {
                haptics.reject()
            } else {
                haptics.tap()
                onMove(next)
                onCommit(next)
            }
        }
    }
    Row(
        Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ParamStepButton(
            icon = MaterialIcons.Rounded.Remove,
            description = stringResource(R.string.tune_step_decrease, labelText),
            enabled = live && canDecrease,
            tag = "dac_step_minus_${s.id}",
            onClick = { stepBy(-1) },
        )
        DacSlider(
            s = s,
            value = value,
            min = min,
            max = max,
            centered = centered,
            live = live,
            canDrag = canDrag,
            onMove = onMove,
            onCommit = onCommit,
            onCancel = onCancel,
            onBlocked = onBlocked,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        ParamStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_step_increase, labelText),
            enabled = live && canIncrease,
            tag = "dac_step_plus_${s.id}",
            onClick = { stepBy(+1) },
        )
    }
}

/**
 * A tall slider in the language of RelSlider: a pressed-in track, the value as the light fill, a relative drag (touch-down never
 * moves it), the finger holds the pager ([holdsPager]) and lifting it keeps the value ([LiftGuard]). [centered]: the fill grows
 * from the middle (balance). On a real DAC ([preview] false) the drag never changes the value: it reports [onBlocked] and the
 * control stays on what was read. One finger travel across the track is the whole range.
 */
@Composable
private fun DacSlider(
    s: DacSetting, value: Int?, min: Int, max: Int, centered: Boolean, live: Boolean, canDrag: () -> Boolean,
    onMove: (Int) -> Unit, onCommit: (Int) -> Unit, onCancel: () -> Unit, onBlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val shape = RoundedCornerShape(Radii.M)
    val v = rememberUpdatedState(value)
    val move = rememberUpdatedState(onMove)
    val commit = rememberUpdatedState(onCommit)
    val cancel = rememberUpdatedState(onCancel)
    val blocked = rememberUpdatedState(onBlocked)
    val applies = rememberUpdatedState(live)
    val eligible = rememberUpdatedState(canDrag)
    val pos = if (value == null) 0f else ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)
    val signed = if (value == null) 0f else (value.toFloat() / max).coerceIn(-1f, 1f)
    val description = stringResource(R.string.slider_description, CoreText.translate(LocalContext.current, s.label))
    // -1 on a right-to-left phone: a level slider is mirrored there, a finger moving left raises it ([io.github.tom3k5.headphonesshapepeq.ui.kit.MIRROR_VALUE_SLIDERS]); BALANCE is physical
    // (the left ear, the right ear) and never mirrors
    val sign = if (centered) 1f else sliderSign()
    Box(
        modifier
            .testTag("dac_slider_${s.id}")
            .semantics { contentDescription = description }
            // a drag that starts at the screen edge (the volume slider reaches it) must not become the system back gesture (hardware 21.10.2026: start at x > 1200 of 1280)
            .systemGestureExclusion()
            .holdsPager(pagerLock)
            .pointerInput(Unit) { detectTapGestures(onTap = { if (!applies.value) blocked.value() }) }
            .pointerInput(s.id, min, max, sign) {
                val guard = LiftGuard<Int>(density, s.label)
                var raw = 0.0
                val feel = DacFeel(haptics, min, max, centered)
                var speed = 0f // dp/ms, smoothed like BandDrag
                // A drag that ends without a lift - cancelled by the system, or this gesture restarted under the finger when a VOLUME STEPS write moved the
                // slider's top - sends nothing, and the value it showed goes back ([onCancel]); before 1.8.1 it stayed on the control (review 18.11.2026).
                var dragging = false
                var start: Int? = null
                var valid = eligible.value
                try {
                detectHorizontalDragWithEnds(
                    onDown = {
                        valid = eligible.value
                        start = v.value?.takeIf { applies.value && valid() && it in min..max }
                        if (start != null) haptics.grab()
                    },
                    onStart = { down ->
                        if (!applies.value) blocked.value()
                        val initial = start
                        if (initial == null || !valid()) return@detectHorizontalDragWithEnds
                        raw = initial.toDouble()
                        speed = 0f
                        dragging = true
                        feel.start(raw.roundToInt())
                        guard.start(down.uptimeMillis, down.position, raw.roundToInt())
                    },
                    // lifting the finger is the one moment a value is sent (a real DAC); the LiftGuard may take the last jitter back first
                    onEnd = { up ->
                        if (!dragging) return@detectHorizontalDragWithEnds
                        dragging = false
                        if (up != null && applies.value && valid()) {
                            val last = guard.lastValue
                            val settled = guard.release(up)?.also { move.value(it) }
                            (settled ?: last)?.let { commit.value(it) }
                        } else cancel.value()
                    },
                ) { ch, dx ->
                    ch.consume()
                    if (!dragging) return@detectHorizontalDragWithEnds
                    if (!applies.value || !valid()) {
                        dragging = false
                        cancel.value()
                        return@detectHorizontalDragWithEnds
                    }
                    raw += sign * dx.toDouble() * (max - min) / size.width.coerceAtLeast(1)
                    val pastEnd = raw < min || raw > max
                    raw = raw.coerceIn(min.toDouble(), max.toDouble())
                    val next = raw.roundToInt()
                    if (next != guard.lastValue) move.value(next)
                    guard.move(ch.uptimeMillis, ch.position, next)
                    speed = 0.6f * speed + 0.4f * (abs(dx) / density / (ch.uptimeMillis - ch.previousUptimeMillis).coerceAtLeast(1L))
                    if (!guard.settling(ch.uptimeMillis)) feel.move(next, pastEnd, speed.coerceAtMost(1f))
                }
                } finally {
                    if (dragging) cancel.value()
                }
            }
            .clip(shape)
            .background(p.track)
            .sink(shape),
    ) {
        if (centered) Box(Modifier.align(Alignment.Center).width(2.dp).fillMaxHeight(0.5f).background(p.textMute))
        if (value != null) Box(
            Modifier
                .layout { m, cs ->
                    val h = cs.maxHeight
                    if (centered) {
                        val half = cs.maxWidth / 2
                        val w = (abs(signed) * half).roundToInt()
                        val pl = m.measure(Constraints.fixed(w, h))
                        layout(cs.maxWidth, h) { if (w > 0) pl.place(if (signed < 0) half - w else half, 0) }
                    } else {
                        val w = (h + (cs.maxWidth - h) * pos).roundToInt().coerceIn(h, cs.maxWidth)
                        val pl = m.measure(Constraints.fixed(w, h))
                        layout(cs.maxWidth, h) { placeFill(pl) } // from the low end whatever the layout direction
                    }
                }
                .lift(shape, Lift.RAISED)
                .background(p.fill, shape),
        )
    }
}

@Composable
private fun OfflineDacPage(
    device: DeviceController,
    dacName: String,
    connectedHeadphone: AutoEqCatalog.Entry?,
    onPickHeadphones: () -> Unit,
    top: Dp,
    bottom: Dp,
) {
    val c = pal
    val metrics = LocalAdaptiveMetrics.current
    val bottomPad = bottom + FOOTER_H + Grid.GAP
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = top)
            .verticalScroll(rememberScrollStateCompat())
            .padding(bottom = bottomPad)
            .padding(horizontal = metrics.outerMargin),
        verticalArrangement = Arrangement.spacedBy(Grid.GAP),
    ) {
        TabHeader(
            title = stringResource(R.string.dac_offline_header),
            subtitle = if (device.tapToConnect) stringResource(R.string.dac_footer_tap_to_connect) else stringResource(R.string.status_no_dac),
            titleTag = "dac_title",
        )

        if (metrics.isTwoPane) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.paneGap)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Grid.GAP)) {
                    Text(stringResource(R.string.dac_chain_title), style = Type.paramLabel, color = c.textDim, modifier = Modifier.padding(start = 6.dp))
                    HeadphonesRow(
                        headphone = connectedHeadphone,
                        dacName = dacName,
                        onClick = onPickHeadphones,
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .lift(CARD)
                        .background(c.surface, CARD)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(stringResource(R.string.dac_offline_title), style = Type.rowName, color = c.text)
                    Text(stringResource(R.string.dac_offline_detail), style = Type.small, color = c.textDim)
                    if (device.tapToConnect) {
                        AppButton(
                            stringResource(R.string.status_tap_to_connect),
                            { device.connect() },
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            primary = true,
                        )
                    }
                }
            }
        } else {
            HeadphonesRow(
                headphone = connectedHeadphone,
                dacName = dacName,
                onClick = onPickHeadphones,
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .lift(CARD)
                    .background(c.surface, CARD)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.dac_offline_title), style = Type.rowName, color = c.text)
                Text(stringResource(R.string.dac_offline_detail), style = Type.small, color = c.textDim)
                if (device.tapToConnect) {
                    AppButton(
                        stringResource(R.string.status_tap_to_connect),
                        { device.connect() },
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        primary = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberScrollStateCompat(): ScrollState = androidx.compose.foundation.rememberScrollState()

private const val THUMB_ZONE_MIN_RANK = 65

private val SETTING_ORDER_RANKS: Map<String, Int> = mapOf(
    WalkPlaySettings.BALANCE to 5,
    FamilySettings.SAMPLE_FORMAT to 10,
    "language" to 12,
    "rotation" to 14,
    "screen-off" to 16,
    "brightness" to 18,
    "uac" to 20,
    FamilySettings.USB_MODE to 20,
    "buttons" to 22,
    "light" to 24,
    FamilySettings.LED_COLOUR to 24,
    FamilySettings.GAME to 26,
    WalkPlaySettings.DRE to 28,
    FamilySettings.UPSAMPLING to 30,
    WalkPlaySettings.MIC to 40,
    FamilySettings.MIC_GAIN to 40,
    FamilySettings.GLOBAL_GAIN to 55,
    FamilySettings.PRE_GAIN to 58,
    VolumeTrim.ID to 59,
    FamilySettings.EQ_INDEX to 65,
    FamilySettings.PRESET to 65,
    FamilySettings.EQ_SWITCH to 65,
    WalkPlaySettings.WORK_MODE to 70,
    "output" to 70,
    WalkPlaySettings.GAIN_MODE to 80,
    FamilySettings.GAIN to 80,
    WalkPlaySettings.DAC_FILTER to 90,
    FamilySettings.FILTER to 90,
    "volume-steps" to 95,
    WalkPlaySettings.VOLUME to 100,
)

private fun settingOrderRank(id: String): Int = SETTING_ORDER_RANKS[id] ?: 45

private fun settingZone(s: DacSetting): Int = if (settingOrderRank(s.id) >= THUMB_ZONE_MIN_RANK) 1 else 0

/** Returns true when a visual section gap should precede [ordered] at [index]. */
internal fun hasDacSectionBreakBefore(ordered: List<DacSetting>, index: Int): Boolean =
    index == 0 || settingZone(ordered[index]) != settingZone(ordered[index - 1])

/**
 * Sorts settings top-to-bottom from peripheral/rarely changed controls to frequent thumb-zone controls near the bottom bar.
 */
internal fun orderDacSettings(settings: List<DacSetting>): List<DacSetting> =
    settings.withIndex()
        .sortedWith(compareBy({ settingOrderRank(it.value.id) }, { it.index }))
        .map { it.value }
