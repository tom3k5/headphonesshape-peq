package io.github.tom3k5.headphonesshapepeq.ui.dac

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.native.DacSetting
import io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.SettingKind
import io.github.tom3k5.headphonesshapepeq.core.native.SettingReading
import io.github.tom3k5.headphonesshapepeq.core.native.SettingWriteOutcome
import io.github.tom3k5.headphonesshapepeq.core.native.VolumeTrim
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySettings
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HoldAppButton
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSegmentedControl
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSlider
import io.github.tom3k5.headphonesshapepeq.ui.ProtoStepButton
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedPill
import io.github.tom3k5.headphonesshapepeq.ui.StatusLedState
import io.github.tom3k5.headphonesshapepeq.ui.TabHeader
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ChoiceSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.OwnRiskNotice
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SheetFrame
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import java.util.Locale
import kotlin.math.roundToInt

private enum class Shown { VALUE, NO_REPLY, PENDING, NONE }

private val FOOTER_H = 20.dp

/** Tracks queued hardware setting writes across pager switches for one USB connection. */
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
 * Clean-slate DAC Settings screen (Material 3 Feed / 2-Column Grid) matching `compact_dac.png` 1:1:
 * - Compact: stacked `ProtoCard` hardware controls + `AudioChainCard` + `SafetyCard`.
 * - Medium / Expanded: 2-column M3 Feed (Audio Chain + Safety left, Hardware Settings right).
 */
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

    val c = pal
    val haptics = LocalHaptics.current
    val metrics = LocalAdaptiveMetrics.current
    val settings = device.dacSettings
    val name = target.caps.name
    val preview = device.dacIsPreview
    val blocked = { label: String -> UiText.res(R.string.dac_not_sent_read_only, UiText.Core(label)) }
    val onControlBlocked: (DacSetting) -> Unit = { s -> if (device.tapToConnect) device.connect() else onNotSent(blocked(s.label)) }

    val local = remember(preview, target) {
        mutableStateMapOf<String, Int>().also { m ->
            if (preview) {
                settings.filter { it.read != null }.forEach {
                    m[it.id] = when (it.kind) {
                        SettingKind.TOGGLE -> 1
                        SettingKind.CHOICE -> 0
                        SettingKind.LEVEL -> it.min + (it.max - it.min) * 2 / 5
                        SettingKind.BALANCE -> 0
                    }
                }
                m.putAll(target.settingsPreview)
            }
        }
    }
    var choosing by remember(target) { mutableStateOf<String?>(null) }
    var confirmMode by remember(target, device.link) { mutableStateOf<Pair<DacSetting, Int>?>(null) }
    val pending = edits.pending
    val sending = edits.sending
    val dragging = remember(target) { mutableStateMapOf<String, Int>() }

    fun valueOf(id: String): Int? = dragging[id] ?: if (preview) local[id] else pending[id] ?: device.settingValues[id]?.value

    fun send(s: DacSetting, v: Int, confirmed: Boolean = false) {
        val other = target.fosi?.switchesOff(s.id, v)
        if (!confirmed && target.fosi != null && (s.reconnectsAfterWrite || (other != null && valueOf(other) == 1))) {
            confirmMode = s to v
            return
        }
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
        val settle = {
            if (sending[s.id]?.first == n) {
                sending.remove(s.id)
                if (pending[s.id] == v) pending.remove(s.id)
            }
        }
        device.writeSetting(s.id, v, confirmed = confirmed, onDropped = { settle() }) { outcome ->
            if (outcome == SettingWriteOutcome.NoReply) {
                device.settingValues[s.id]?.let { edits.noReply[s.id] = it }
                if (other != null) device.settingValues[other]?.let { edits.noReply[other] = it }
            } else if (outcome != null) edits.noReply -= s.id
            if (changesScale) {
                if (outcome != SettingWriteOutcome.Verified) edits.volumeHeldThroughPass = -1
                else if (edits.stepsBeforeWrite != v) edits.volumeHeldThroughPass = device.settingsPasses
                edits.stepsBeforeWrite = device.settingValues[s.id]?.value
            }
            settle()
            if (s.reconnectsAfterWrite && (outcome == SettingWriteOutcome.Verified || outcome is SettingWriteOutcome.Mismatch)) onBack()
            when (outcome) {
                SettingWriteOutcome.Verified -> onSettingCommitted(s.id, v)
                is SettingWriteOutcome.Mismatch -> {
                    onSettingCommitted(s.id, outcome.read)
                    onNotSent(UiText.res(R.string.dac_not_set_reads, UiText.Core(s.label), formatSettingValue(context, s, outcome.read)))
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
        } else if (v != (pending[s.id] ?: device.settingValues[s.id]?.value) ||
            (s.id !in sending && edits.noReply[s.id]?.let { it === device.settingValues[s.id] } == true)
        ) {
            send(s, v)
        }
    }

    val infoParts = target.info.mapNotNull { i -> valueOf(i.id)?.let(i.format) }.toMutableList()
    val snapshotFw = if (!preview) device.snapshot?.firmware?.trim()?.takeIf { it.isNotEmpty() && it.first().isDigit() } else null
    if (target.info.none { it.id == "fw" || it.id == "fw2" } && snapshotFw != null) infoParts.add("FW $snapshotFw")
    val firmware = target.info.firstOrNull { it.id == "fw" || it.id == "fw2" }
        ?.let { i -> valueOf(i.id)?.let(i.format) }
        ?.removePrefix("FW ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: snapshotFw
    val headerSub = (listOf(stringResource(R.string.dac_settings_header)) + infoParts.map { CoreText.translate(context, it) }).joinToString(" · ")
    val offersFlatEq = !preview && !target.eqReadOnly && !device.slotPicker &&
        target.settings.none { it.id == FamilySettings.EQ_SWITCH || it.id == FamilySettings.PRESET } &&
        target.moondrop == null
    val offersReset = device.resetOffered && device.resetEnabled
    val orderedSettings = remember(settings) { orderDacSettings(settings) }
    val scroll = remember(target) { ScrollState(0) }
    val leftScroll = remember(target) { ScrollState(0) }
    val rightScroll = remember(target) { ScrollState(0) }
    val bottomPad = bottom + FOOTER_H + Grid.GAP

    val connectedPill: @Composable () -> Unit = {
        val connected = preview || device.link == Link.CONNECTED
        val label = when {
            device.tapToConnect -> stringResource(R.string.status_tap_to_connect)
            connected -> stringResource(R.string.status_usb_audio)
            else -> stringResource(R.string.status_no_dac)
        }
        StatusLedPill(
            label = label,
            led = if (connected && !device.tapToConnect) StatusLedState.CONNECTED else StatusLedState.OFFLINE,
            onClick = if (device.tapToConnect) ({ haptics.tap(); device.connect() }) else null,
            modifier = Modifier.testTag("dac_status_pill"),
        )
    }

    val renderConnectAndNotices: @Composable () -> Unit = {
        if (target.moondrop?.freedspMini == true) {
            Text(
                UiText.Core(MoondropCatalog.FREEDSP_MINI_NOTICE).asString(),
                style = Type.small,
                color = c.textDim,
                modifier = Modifier.padding(horizontal = 4.dp).testTag("dac_read_only_note"),
            )
        }
        if (target.gen1?.testerWrite == true || target.ktMicro?.testerWrite == true || target.fiioTesterWrite) {
            OwnRiskNotice(Modifier.padding(horizontal = 4.dp), align = TextAlign.Start)
        }
        if (!preview && device.tapToConnect) {
            ProtoCard(modifier = Modifier.testTag("dac_connect_card"), spacing = 8.dp) {
                Text(stringResource(R.string.onboarding_dac_permission), style = Type.small, color = c.textDim)
                AppButton(
                    text = stringResource(R.string.status_tap_to_connect),
                    onClick = { device.connect() },
                    modifier = Modifier.fillMaxWidth().testTag("dac_connect_button"),
                    primary = true,
                )
            }
        }
    }

    val renderHardwareSettings: @Composable () -> Unit = {
        orderedSettings.forEach { s ->
            val rawValue = valueOf(s.id)
            val shown = when {
                rawValue != null -> Shown.VALUE
                s.read == null -> Shown.NONE
                preview -> Shown.NONE
                device.link != Link.CONNECTED -> Shown.PENDING
                s.id == FamilySettings.SAMPLE_FORMAT && device.settingValues[s.id]?.note != null -> Shown.NONE
                device.settingsRead -> Shown.NO_REPLY
                else -> Shown.PENDING
            }
            val live = preview || (s.writeEnabled && device.link == Link.CONNECTED && !device.tapToConnect)
            val dim = !preview && device.link != Link.CONNECTED
            val max = if (s.id == "volume") {
                val stepsMode = valueOf("volume-steps")
                if (stepsMode == 1) 120 else s.max
            } else s.max
            val detail = device.settingValues[s.id]?.note?.let { CoreText.translate(context, it) }

            if (s.inlineChoice) {
                ProtoCard(modifier = Modifier.testTag("dac_inline_${s.id}"), spacing = 6.dp) {
                    Text(CoreText.translate(context, s.label), style = Type.paramLabel, color = c.textDim)
                    s.options.forEachIndexed { idx, opt ->
                        AppButton(
                            text = CoreText.translate(context, opt),
                            onClick = { if (live) pick(s, idx) else if (idx != rawValue) onControlBlocked(s) },
                            modifier = Modifier.fillMaxWidth().testTag("dac_inline_${s.id}_$idx"),
                            primary = idx == rawValue,
                        )
                    }
                }
            } else {
                HardwareSettingCard(
                    s = s,
                    value = rawValue,
                    shown = shown,
                    dim = dim,
                    live = live,
                    max = max,
                    detail = detail,
                    onPick = { idx -> if (live) pick(s, idx) else if (idx != rawValue) onControlBlocked(s) },
                    onSlide = { v ->
                        if (live) dragging[s.id] = v else onControlBlocked(s)
                    },
                    onSlideEnd = {
                        val finalV = dragging.remove(s.id)
                        if (finalV != null && live) pick(s, finalV)
                    },
                    onStep = { next ->
                        if (live) pick(s, next) else onControlBlocked(s)
                    },
                    onOpenChoice = { choosing = s.id },
                )
            }
        }
    }

    val renderAudioChain: @Composable () -> Unit = {
        AudioChainCard(
            device = device,
            target = target,
            slotCount = device.pickerSlots.size,
            slotNames = device.slotNames,
            firmware = firmware,
            headphone = connectedHeadphone,
            dacName = name,
            offersFlatEq = offersFlatEq,
            offersReset = offersReset,
            flatSending = flatSending,
            onResetEqToFlat = onResetEqToFlat,
            onToast = onNotSent,
            onPickHeadphones = onPickHeadphones,
        )
        (device.snapshot?.familyState as? FamilyState.FreeDspMini)?.let { mini ->
            Text(
                mini.pageLines().joinToString("\n") { CoreText.translate(context, it) },
                style = Type.small,
                color = c.textDim,
                modifier = Modifier.padding(horizontal = 4.dp).testTag("dac_mini_read"),
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (metrics.isTwoPane) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = top)
                    .padding(horizontal = metrics.outerMargin),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                TabHeader(
                    title = name.uppercase(),
                    subtitle = headerSub,
                    titleTag = "dac_title",
                    subtitleTag = "dac_header",
                    trailing = connectedPill,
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
                    subtitle = headerSub,
                    titleTag = "dac_title",
                    subtitleTag = "dac_header",
                    trailing = connectedPill,
                )
                renderConnectAndNotices()
                renderHardwareSettings()
                renderAudioChain()
            }
        }

        confirmMode?.let { (row, value) ->
            val choice = CoreText.translate(context, row.options[value])
            SheetFrame(onDismiss = { confirmMode = null }) {
                Text(
                    when (row.id) {
                        FamilySettings.UPSAMPLING -> stringResource(R.string.ds3_enable_upsampling)
                        FamilySettings.EQ_SWITCH -> stringResource(R.string.ds3_enable_eq)
                        FamilySettings.USB_MODE -> stringResource(R.string.ds3_usb_restart, choice)
                        else -> stringResource(R.string.ds3_game_disconnect, choice)
                    },
                    style = Type.notice,
                    color = c.text,
                )
                val action = if (row.reconnectsAfterWrite) stringResource(R.string.ds3_switch, choice) else stringResource(R.string.ds3_turn_on)
                AppButton(action, { confirmMode = null; send(row, value, confirmed = true) }, Modifier.fillMaxWidth(), primary = true)
                AppButton(stringResource(R.string.action_cancel), { confirmMode = null }, Modifier.fillMaxWidth())
            }
        }

        choosing?.let { id -> settings.firstOrNull { it.id == id } }?.let { s ->
            val current = valueOf(s.id)
            ChoiceSheet(
                title = CoreText.translate(context, s.label),
                options = s.options.map { CoreText.translate(context, it) },
                current = current,
                onPick = { i ->
                    if (preview) {
                        local[s.id] = i
                        onSettingCommitted(s.id, i)
                    } else if (device.tapToConnect) {
                        choosing = null
                        device.connect()
                    } else if (s.writeEnabled && device.link == Link.CONNECTED) {
                        pick(s, i)
                    } else if (i != current) {
                        onNotSent(blocked(s.label))
                    }
                },
                onDone = { choosing = null },
            )
        }

        val line = when {
            device.writeTestLine != null -> device.writeTestLine
            preview -> "PREVIEW - NOTHING IS SENT"
            device.tapToConnect -> stringResource(R.string.dac_footer_tap_to_connect)
            device.link == Link.CONNECTED && device.settingsReading -> stringResource(R.string.dac_footer_reading)
            else -> null
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom + FOOTER_H).background(c.bg))
        if (line != null) {
            Text(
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
}

private fun formatSettingValue(context: Context, s: DacSetting, v: Int): String = when (s.kind) {
    SettingKind.TOGGLE -> CoreText.translate(context, s.options.getOrElse(v) { "--" })
    SettingKind.CHOICE -> CoreText.translate(context, s.shortOption(v))
    SettingKind.LEVEL -> s.valueText?.invoke(v) ?: if (s.scale > 1) "%.1f".format(Locale.ROOT, v.toDouble() / s.scale) else v.toString()
    SettingKind.BALANCE -> if (v == 0) context.getString(R.string.dac_balance_center) else if (v < 0) context.getString(R.string.dac_balance_left, -v) else context.getString(R.string.dac_balance_right, v)
}

@Composable
private fun HardwareSettingCard(
    s: DacSetting,
    value: Int?,
    shown: Shown,
    dim: Boolean,
    live: Boolean,
    max: Int,
    detail: String?,
    onPick: (Int) -> Unit,
    onSlide: (Int) -> Unit,
    onSlideEnd: () -> Unit,
    onStep: (Int) -> Unit,
    onOpenChoice: () -> Unit,
) {
    val context = LocalContext.current
    val c = pal
    val haptics = LocalHaptics.current
    val warning = detail?.takeIf { s.id == FamilySettings.UPSAMPLING && !s.readOnly && shown == Shown.VALUE }
    val valueText = when (shown) {
        Shown.VALUE -> {
            val formatted = formatSettingValue(context, s, requireNotNull(value))
            val unit = if (s.kind == SettingKind.LEVEL && s.unit.isNotEmpty()) " ${s.unit}" else ""
            "$formatted$unit"
        }
        Shown.NO_REPLY -> stringResource(R.string.dac_no_reply)
        Shown.PENDING -> "..."
        Shown.NONE -> "--"
    }

    ProtoCard(
        modifier = Modifier.testTag("dac_row_${s.id}"),
        paddingHorizontal = 12.dp,
        paddingVertical = 9.dp,
        spacing = 7.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().testTag("dac_value_${s.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = CoreText.translate(context, s.label),
                style = Type.paramLabel,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (s.readOnly) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("dac_readonly_${s.id}"),
                ) {
                    Text(valueText, style = Type.segment, color = if (shown == Shown.VALUE) c.text else c.textDim, maxLines = 1)
                    Text(detail ?: stringResource(R.string.dac_read_only), style = Type.small, color = c.textMute, maxLines = 1)
                }
            } else {
                Text(valueText, style = Type.segment, color = if (shown == Shown.VALUE) c.text else c.textDim, maxLines = 1)
            }
        }
        if (warning != null) {
            Text(warning, style = Type.small, color = c.accent, maxLines = 2)
        }
        if (!s.readOnly) {
            Box(Modifier.fillMaxWidth().alpha(if (dim) 0.4f else 1f)) {
                when (s.kind) {
                    SettingKind.TOGGLE, SettingKind.CHOICE -> {
                        if (s.longChoice || s.options.size > 4) {
                            val choiceShape = RoundedCornerShape(Radii.S)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(Grid.SEGMENT_H)
                                    .clip(choiceShape)
                                    .background(c.surface2)
                                    .border(1.dp, c.grid, choiceShape)
                                    .clickable(role = Role.Button) { haptics.tap(); onOpenChoice() }
                                    .padding(horizontal = 12.dp)
                                    .testTag("dac_choice_${s.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(valueText, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(MaterialIcons.Rounded.ExpandMore, contentDescription = null, tint = c.textDim, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            ProtoSegmentedControl(
                                labels = s.options.mapIndexed { idx, _ -> CoreText.translate(context, s.shortOption(idx)) },
                                selectedIndex = (value ?: 0).coerceIn(0, (s.options.size - 1).coerceAtLeast(0)),
                                onSelect = onPick,
                                enabled = !dim,
                                accentActive = true,
                                tagPrefix = "dac_opt_${s.id}",
                            )
                        }
                    }
                    SettingKind.LEVEL -> {
                        val min = s.min
                        val span = (max - min).coerceAtLeast(1)
                        val frac = if (value == null) 0f else ((value - min).toFloat() / span).coerceIn(0f, 1f)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ProtoStepButton(
                                icon = MaterialIcons.Rounded.Remove,
                                description = stringResource(R.string.tune_step_decrease, CoreText.translate(context, s.label)),
                                enabled = live && value != null && value > min,
                                onClick = { value?.let { onStep((it - 1).coerceIn(min, max)) } },
                                tag = "dac_step_minus_${s.id}",
                            )
                            ProtoSlider(
                                fraction = frac,
                                centered = false,
                                enabled = !dim && value != null,
                                onFractionChange = { f ->
                                    val next = (min + f * span).roundToInt().coerceIn(min, max)
                                    onSlide(next)
                                },
                                onDragEnd = onSlideEnd,
                                modifier = Modifier.weight(1f),
                                tag = "dac_slider_${s.id}",
                            )
                            ProtoStepButton(
                                icon = MaterialIcons.Rounded.Add,
                                description = stringResource(R.string.tune_step_increase, CoreText.translate(context, s.label)),
                                enabled = live && value != null && value < max,
                                onClick = { value?.let { onStep((it + 1).coerceIn(min, max)) } },
                                tag = "dac_step_plus_${s.id}",
                            )
                        }
                    }
                    SettingKind.BALANCE -> {
                        val bound = s.max.coerceAtLeast(1)
                        val frac = if (value == null) 0f else (value.toFloat() / bound).coerceIn(-1f, 1f)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ProtoStepButton(
                                icon = MaterialIcons.Rounded.Remove,
                                description = stringResource(R.string.tune_step_decrease, CoreText.translate(context, s.label)),
                                enabled = live && value != null && value > -bound,
                                onClick = { value?.let { onStep((it - 1).coerceIn(-bound, bound)) } },
                                tag = "dac_step_minus_${s.id}",
                            )
                            ProtoSlider(
                                fraction = frac,
                                centered = true,
                                enabled = !dim && value != null,
                                onFractionChange = { f ->
                                    val next = (f * bound).roundToInt().coerceIn(-bound, bound)
                                    onSlide(next)
                                },
                                onDragEnd = onSlideEnd,
                                modifier = Modifier.weight(1f),
                                tag = "dac_slider_${s.id}",
                            )
                            ProtoStepButton(
                                icon = MaterialIcons.Rounded.Add,
                                description = stringResource(R.string.tune_step_increase, CoreText.translate(context, s.label)),
                                enabled = live && value != null && value < bound,
                                onClick = { value?.let { onStep((it + 1).coerceIn(-bound, bound)) } },
                                tag = "dac_step_plus_${s.id}",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioChainCard(
    device: DeviceController,
    target: DeviceTarget,
    slotCount: Int,
    slotNames: Boolean,
    firmware: String?,
    headphone: AutoEqCatalog.Entry?,
    dacName: String,
    offersFlatEq: Boolean,
    offersReset: Boolean,
    flatSending: Boolean,
    onResetEqToFlat: () -> Unit,
    onToast: (UiText) -> Unit,
    onPickHeadphones: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    var expanded by remember(target) { mutableStateOf(false) }
    val caps = target.caps
    val filterTags = remember(caps.types) {
        caps.types.joinToString("/") {
            when (it) {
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
        }
    }
    val summary = pluralStringResource(
        R.plurals.dac_specs_summary_line,
        caps.bands,
        caps.bands,
        filterTags,
        (io.github.tom3k5.headphonesshapepeq.core.Dsp.REFERENCE_DAC_FS / 1000.0).roundToInt(),
    )
    val subBoxShape = RoundedCornerShape(Radii.M)

    ProtoCard(
        modifier = Modifier.animateContentSize().testTag("dac_audio_chain"),
        spacing = 8.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.dac_chain_title), style = Type.paramLabel, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (target.eqReadOnly) {
                Text(stringResource(R.string.dac_specs_read_only_badge), style = Type.small, color = c.textDim)
            } else if (target.fosi?.uac1 == true) {
                Text(stringResource(R.string.dac_specs_uac1_badge), style = Type.small, color = c.accent)
            }
        }

        // Expandable hardware limits + safety & memory sub-card (kept tucked away from the thumb zone)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(subBoxShape)
                .background(c.surface2)
                .border(1.dp, c.grid, subBoxShape)
                .testTag("dac_specs_card"),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { haptics.tap(); expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(summary, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = c.textDim,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SpecLine(stringResource(R.string.dac_specs_bands), "${caps.bands}")
                    SpecLine(stringResource(R.string.dac_specs_filters), filterTags)
                    SpecLine(stringResource(R.string.dac_specs_gain), "${caps.gainMinDb.roundToInt()}..+${caps.gainMaxDb.roundToInt()} dB")
                    SpecLine(stringResource(R.string.dac_specs_preamp), "${target.preampMin.roundToInt()}..+${target.preampMax.roundToInt()} dB")
                    if (slotCount > 0) {
                        SpecLine(
                            stringResource(R.string.dac_specs_slots),
                            "$slotCount${if (slotNames) stringResource(R.string.dac_specs_rename_yes) else ""}",
                        )
                    }
                    firmware?.let { SpecLine(stringResource(R.string.dac_specs_firmware), it) }
                    if (offersFlatEq || offersReset) {
                        Box(
                            Modifier
                                .padding(top = 6.dp, bottom = 2.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(c.grid),
                        )
                        SafetySection(
                            device = device,
                            offersFlatEq = offersFlatEq,
                            offersReset = offersReset,
                            flatSending = flatSending,
                            onResetEqToFlat = onResetEqToFlat,
                            onToast = onToast,
                        )
                    }
                }
            }
        }

        // Active OPRA headphone sub-card — bottom-most control on the DAC tab (thumb zone)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(subBoxShape)
                .background(c.surface2)
                .border(1.dp, c.grid, subBoxShape)
                .clickable(role = Role.Button) { haptics.tap(); onPickHeadphones() }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("dac_headphones_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.dac_headphones),
                    style = Type.paramLabel,
                    color = c.textMute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = headphone?.name ?: stringResource(R.string.dac_headphones_default_short),
                    style = Type.segment,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = headphone?.let { "${it.source} · ${it.rig}" } ?: stringResource(R.string.dac_headphones_default_detail, dacName),
                    style = Type.small,
                    color = c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(stringResource(R.string.library_action_edit), style = Type.small, color = c.accent)
        }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = Type.small, color = pal.textDim)
        Text(value, style = Type.small, color = pal.text)
    }
}

@Composable
private fun SafetySection(
    device: DeviceController,
    offersFlatEq: Boolean,
    offersReset: Boolean,
    flatSending: Boolean,
    onResetEqToFlat: () -> Unit,
    onToast: (UiText) -> Unit,
) {
    val c = pal
    val connected = device.link == Link.CONNECTED
    val resetBusy = device.resetUi != ResetUi.Idle

    Column(
        modifier = Modifier.fillMaxWidth().testTag("dac_safety_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                MaterialIcons.Outlined.Restore,
                contentDescription = null,
                tint = c.textDim,
                modifier = Modifier.size(14.dp),
            )
            Text(stringResource(R.string.dac_safety_title), style = Type.paramLabel, color = c.textDim)
        }
        if (offersFlatEq) {
            HoldAppButton(
                text = if (flatSending) stringResource(R.string.dac_flat_eq_clearing) else stringResource(R.string.dac_flat_eq_off_action),
                onConfirm = {
                    if (connected && !device.busy && !flatSending) onResetEqToFlat()
                },
                onQuickTap = { onToast(UiText.res(R.string.dac_flat_eq_hold_hint)) },
                primary = false,
                modifier = Modifier.fillMaxWidth().testTag("dac_flat_eq_hold"),
            )
        }
        if (offersReset) {
            HoldAppButton(
                text = stringResource(R.string.dac_factory_reset_action),
                onConfirm = {
                    if (connected && !device.busy && !resetBusy) device.askFactoryReset()
                },
                onQuickTap = { onToast(UiText.res(R.string.dac_factory_reset_hold_hint)) },
                primary = true,
                modifier = Modifier.fillMaxWidth().testTag("dac_factory_reset_hold"),
            )
        }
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
    val haptics = LocalHaptics.current
    val metrics = LocalAdaptiveMetrics.current
    val bottomPad = bottom + FOOTER_H + Grid.GAP

    val headphoneCard: @Composable () -> Unit = {
        ProtoCard(spacing = 8.dp, modifier = Modifier.testTag("dac_headphones_row")) {
            Text(stringResource(R.string.dac_headphones), style = Type.paramLabel, color = c.textDim)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radii.M))
                    .background(c.surface2)
                    .border(1.dp, c.grid, RoundedCornerShape(Radii.M))
                    .clickable(role = Role.Button) { haptics.tap(); onPickHeadphones() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = connectedHeadphone?.name ?: stringResource(R.string.dac_headphones_default_short),
                        style = Type.segment,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = connectedHeadphone?.let { "${it.source} · ${it.rig}" } ?: stringResource(R.string.dac_headphones_default_detail, dacName),
                        style = Type.small,
                        color = c.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(stringResource(R.string.library_action_edit), style = Type.small, color = c.accent)
            }
        }
    }

    val offlineCard: @Composable () -> Unit = {
        ProtoCard(spacing = 8.dp, modifier = Modifier.testTag("dac_offline_card")) {
            Text(stringResource(R.string.dac_offline_title), style = Type.rowName, color = c.text)
            Text(stringResource(R.string.dac_offline_detail), style = Type.small, color = c.textDim)
            if (device.tapToConnect) {
                AppButton(
                    text = stringResource(R.string.status_tap_to_connect),
                    onClick = { device.connect() },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("dac_connect_button"),
                    primary = true,
                )
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = top)
            .verticalScroll(rememberScrollState())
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
                Box(Modifier.weight(1f)) { headphoneCard() }
                Box(Modifier.weight(1f)) { offlineCard() }
            }
        } else {
            offlineCard()
            headphoneCard()
        }
    }
}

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

/** Sorts settings top-to-bottom from peripheral controls to frequent thumb-zone controls. */
internal fun orderDacSettings(settings: List<DacSetting>): List<DacSetting> =
    settings.withIndex()
        .sortedWith(compareBy({ settingOrderRank(it.value.id) }, { it.index }))
        .map { it.value }
