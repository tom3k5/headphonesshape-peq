package io.github.tom3k5.headphonesshapepeq.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SegmentTravel
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Standard press-and-hold duration (ms) for hardware commits and destructive actions. */
const val HOLD_MS = 550

/** Visual height of compact header capsules (undo, save, DAC pill, device status). */
val HEADER_CAPSULE_H = 40.dp

/** Visual state of the status LED inside [StatusLedPill]. */
enum class StatusLedState { CONNECTED, ACCENT, OFFLINE }

/** Unified bordered M3 surface card matching the prototype. */
@Composable
fun ProtoCard(
    modifier: Modifier = Modifier,
    paddingHorizontal: Dp = 12.dp,
    paddingVertical: Dp = 9.dp,
    spacing: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.L)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.grid, shape)
            .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/**
 * Clean-slate Material 3 dialog container shared across onboarding, save prompts, import confirmations,
 * and slot rename dialogs — replaces stock `AlertDialog` so every overlay matches the prototype tokens.
 */
@Composable
fun ProtoDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = pal.accent,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.L)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = modifier
                .padding(horizontal = Grid.SIDE)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .lift(shape, Lift.HERO)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.grid, shape)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (icon != null) {
                        val badgeShape = RoundedCornerShape(Radii.M)
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(badgeShape)
                                .background(iconTint.copy(alpha = 0.14f))
                                .border(1.dp, iconTint.copy(alpha = 0.45f), badgeShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                        }
                    }
                    Text(
                        text = title,
                        style = Type.tabTitle,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            content()
        }
    }
}

/**
 * Unified in-page M3/HIG Segmented Control used across EQ (`Simple|Expert`, `Mixer|PEQ`, `SlotRow`) and DAC:
 * compact 38 dp height, recessed `c.track` well, elevated `c.surface2` thumb with crisp border
 * (accent outline/ink when [accentActive] is true) — visually distinct from the solid orange bottom navigation bar.
 */
@Composable
fun ProtoSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = Grid.SEGMENT_H,
    enabled: Boolean = true,
    accentActive: Boolean = false,
    tagPrefix: String? = null,
) {
    if (labels.isEmpty()) return
    val c = pal
    val haptics = LocalHaptics.current
    val well = RoundedCornerShape(Radii.M)
    val pill = RoundedCornerShape(Radii.S)
    val idx = selectedIndex.coerceIn(0, labels.lastIndex)
    val atState = animateFloatAsState(idx.toFloat(), label = "proto-seg")
    SegmentTravel(atState, idx)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(well)
            .background(c.track)
            .sink(well, strength = 0.6f)
            .padding(Grid.INSET),
    ) {
        val w = maxWidth / labels.size
        Box(
            Modifier
                .offset { IntOffset((w * atState.value).roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .lift(pill, Lift.RAISED)
                .clip(pill)
                .background(c.surface2)
                .border(
                    if (accentActive) 1.2.dp else 1.dp,
                    if (accentActive) c.accent else c.text.copy(alpha = 0.22f),
                    pill,
                ),
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { i, label ->
                val sel = i == idx
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .clickable(enabled = enabled, role = Role.Tab) {
                            if (!sel) {
                                haptics.segTap()
                                onSelect(i)
                            }
                        }
                        .then(if (tagPrefix != null) Modifier.testTag("${tagPrefix}_$i") else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = Type.segment,
                        color = when {
                            !enabled -> c.textMute
                            sel && accentActive -> c.accent
                            sel -> c.text
                            else -> c.textDim
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Compact `-` / `+` micro-step icon button with an accessible touch target around a crisp visual pill. */
@Composable
fun ProtoStepButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 30.dp,
    height: Dp = 30.dp,
    touchWidth: Dp = Grid.ACTION_H,
    touchHeight: Dp = Grid.ACTION_H,
    iconSize: Dp = 14.dp,
    tag: String? = null,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.S)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .defaultMinSize(minWidth = touchWidth, minHeight = touchHeight)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(width)
                .height(height)
                .clip(shape)
                .background(if (enabled) c.surface2 else c.surface2.copy(alpha = 0.45f))
                .border(1.dp, if (enabled) c.grid else c.grid.copy(alpha = 0.45f), shape)
                .indication(interaction, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) c.text else c.textMute, modifier = Modifier.size(iconSize))
        }
    }
}

/**
 * Unified thin 4 dp track + 14 dp glowing circular-thumb slider used across EQ (`Strength`, `Tone Tilt`, `PEQ`) and DAC.
 * - Unipolar ([centered] = false): [fraction] in `0f..1f`, accent fill from left edge.
 * - Bipolar ([centered] = true): [fraction] in `-1f..1f`, accent fill grows from center (neutral at 0).
 */
@Composable
fun ProtoSlider(
    fraction: Float,
    centered: Boolean,
    enabled: Boolean,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onDragEnd: (() -> Unit)? = null,
    tag: String? = null,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val onChangeNow = rememberUpdatedState(onFractionChange)
    val onEndNow = rememberUpdatedState(onDragEnd)
    val enabledNow = rememberUpdatedState(enabled)
    val clamped = if (centered) fraction.coerceIn(-1f, 1f) else fraction.coerceIn(0f, 1f)

    Box(
        modifier
            .height(34.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .holdsPager(pagerLock)
            .pointerInput(centered) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!enabledNow.value) return@awaitEachGesture
                    down.consume()
                    fun xToFrac(x: Float): Float {
                        val pad = 9.dp.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val t = ((x - pad) / usable).coerceIn(0f, 1f)
                        return if (centered) t * 2f - 1f else t
                    }
                    haptics.grab()
                    onChangeNow.value(xToFrac(down.position.x))
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        ch.consume()
                        onChangeNow.value(xToFrac(ch.position.x))
                    }
                    onEndNow.value?.invoke()
                }
            }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(24.dp)) {
            val trackH = 4.dp.toPx()
            val cy = size.height / 2f
            val pad = 9.dp.toPx()
            val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
            val corner = CornerRadius(trackH / 2f, trackH / 2f)
            drawRoundRect(
                color = c.track,
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size(trackW, trackH),
                cornerRadius = corner,
            )
            if (centered) {
                val centerX = pad + trackW / 2f
                drawLine(
                    color = c.textMute.copy(alpha = 0.55f),
                    start = Offset(centerX, cy - trackH * 1.15f),
                    end = Offset(centerX, cy + trackH * 1.15f),
                    strokeWidth = 1.dp.toPx(),
                )
                val fillW = abs(clamped) * (trackW / 2f)
                if (fillW > 0.5f) {
                    val left = if (clamped >= 0f) centerX else centerX - fillW
                    drawRoundRect(
                        color = c.accent,
                        topLeft = Offset(left, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner,
                    )
                }
                val thumbX = centerX + clamped * (trackW / 2f)
                val thumbR = 7.dp.toPx()
                drawCircle(color = c.accent, radius = thumbR, center = Offset(thumbX, cy))
                drawCircle(color = c.fill, radius = thumbR - 2.dp.toPx(), center = Offset(thumbX, cy))
            } else {
                val fillW = clamped * trackW
                if (fillW > 0.5f) {
                    drawRoundRect(
                        color = c.accent,
                        topLeft = Offset(pad, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner,
                    )
                }
                val thumbX = pad + fillW
                val thumbR = 7.dp.toPx()
                drawCircle(color = c.accent, radius = thumbR, center = Offset(thumbX, cy))
                drawCircle(color = c.fill, radius = thumbR - 2.dp.toPx(), center = Offset(thumbX, cy))
            }
        }
    }
}

/**
 * Standard action button (`48 dp`, `Radii.M`) shared across tabs, sheets, dialogs, and detail panes.
 * - [primary] (default outlined accent): matches `HoldSendButton` ("Send to DAC") — `surface2` fill, `1.2 dp` accent border, accent text.
 * - [filled]: solid accent fill reserved exclusively for `SupportCoffeeCard` ("Buy me a coffee") so it stands out alongside the bottom bar.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    filled: Boolean = false,
) {
    val p = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    val bg = if (filled) p.accent else p.surface2
    val borderWidth = if (primary && !filled) 1.2.dp else 1.dp
    val borderColor = when {
        filled -> p.accent
        primary -> if (enabled) p.accent else p.accent.copy(alpha = 0.45f)
        else -> p.grid
    }
    Box(
        modifier
            .height(Grid.ACTION_H)
            .lift(shape, Lift.RAISED)
            .clip(shape)
            .background(bg)
            .border(borderWidth, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = Type.segment,
            color = when {
                !enabled -> if (filled) p.onAccent.copy(alpha = 0.5f) else if (primary) p.accent.copy(alpha = 0.45f) else p.textMute
                filled -> p.onAccent
                primary -> p.accent
                else -> p.text
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Press-and-hold confirmation button (`46 dp`, `Radii.M`) for destructive or overwrite actions. */
@Composable
fun HoldAppButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickTap: () -> Unit = {},
    primary: Boolean = true,
) {
    val p = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val onConfirmNow = rememberUpdatedState(onConfirm)
    val onQuickNow = rememberUpdatedState(onQuickTap)
    val shape = RoundedCornerShape(Radii.M)
    val holdShadow = rememberShadowSteps(shape, p.shadow)
    Box(
        modifier
            .height(Grid.ACTION_H)
            .steppedShadow(
                holdShadow,
                radiusDp = { 8f * (1f - 0.6f * fill.value) },
                offsetYDp = { 3f * (1f - 0.7f * fill.value) },
                alpha = { 0.42f * p.shadowAlpha },
            )
            .clip(shape)
            .background(if (primary) p.accent.copy(alpha = 0.14f) else p.surface)
            .border(1.2.dp, if (primary) p.accent else p.grid, shape)
            .semantics {
                role = Role.Button
                onClick(label = text) {
                    onConfirmNow.value()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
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
                            haptics.release()
                            onConfirmNow.value()
                            scope.launch { fill.animateTo(0f, tween(250)) }
                            waitUp(down)
                        } else {
                            job.cancel()
                            holdLive = false
                            haptics.holdCancel(fill.value)
                            scope.launch { fill.animateTo(0f, tween(150)) }
                            if (quick && done == true) onQuickNow.value()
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
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(fill.value)
                .background(p.accent),
        )
        val filling = fill.value > 0.35f
        BasicText(
            text = text,
            style = Type.button.copy(color = if (filling) p.onAccent else if (primary) p.accent else p.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

/** Only the initiating finger can finish a tap or hold; leaving bounds cancels cleanly. */
internal suspend fun AwaitPointerEventScope.waitUp(down: PointerInputChange, onUp: (Long) -> Unit = {}): Boolean {
    while (true) {
        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return false
        if (ch.isConsumed || ch.position.x < 0f || ch.position.x >= size.width ||
            ch.position.y < 0f || ch.position.y >= size.height) return false
        val released = ch.changedToUp()
        ch.consume()
        if (released) {
            onUp(ch.uptimeMillis - down.uptimeMillis)
            return true
        }
        if (!ch.pressed) return false
    }
}

/** Shared header status pill used by EQ's DAC pill and Profiles' device status pill. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatusLedPill(
    label: String,
    led: StatusLedState,
    modifier: Modifier = Modifier,
    minWidth: Dp = 84.dp,
    maxWidth: Dp = Dp.Unspecified,
    textColor: Color = if (led == StatusLedState.CONNECTED) pal.text else pal.textDim,
    textStyle: TextStyle = Type.label,
    alignRightFlush: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val p = pal
    val shape = RoundedCornerShape(12.dp)
    val touchBox = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
        .let { m ->
            when {
                onClick != null && onLongClick != null -> m.combinedClickable(
                    indication = null,
                    interactionSource = null,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                onClick != null -> m.clickable(
                    indication = null,
                    interactionSource = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                else -> m
            }
        }
        .padding(start = 4.dp, end = if (alignRightFlush) 0.dp else 4.dp)
    Box(touchBox, contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .height(HEADER_CAPSULE_H)
                .widthIn(min = minWidth, max = maxWidth)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(p.surface)
                .border(1.dp, p.grid, shape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                val r = size.minDimension / 2
                when (led) {
                    StatusLedState.CONNECTED -> drawCircle(p.ok, r)
                    StatusLedState.ACCENT -> drawCircle(p.accent, r)
                    StatusLedState.OFFLINE -> drawCircle(p.textMute, r - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                }
            }
            Text(
                label,
                style = textStyle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
fun DeviceStatus(
    device: DeviceController,
    onService: () -> Unit,
    modifier: Modifier = Modifier,
    unknown: UnknownDac? = null,
    onReport: (UnknownDac) -> Unit = {},
    unknownAlways: Boolean = false,
) {
    val haptics = LocalHaptics.current
    val noDac = !device.busy && !device.tapToConnect && device.link == Link.NO_DAC
    val report = if (noDac || unknownAlways) unknown else null
    val newDac = report?.likelyEq == true && report.rejection(LocalContext.current) == null
    val connected = device.link == Link.CONNECTED
    val label = when {
        device.busy -> stringResource(R.string.status_busy)
        device.tapToConnect -> stringResource(R.string.status_tap_to_connect)
        report != null -> stringResource(if (newDac) R.string.status_new_dac else R.string.status_usb_audio)
        noDac -> stringResource(R.string.status_no_dac)
        device.protocol.isTest && connected -> stringResource(R.string.status_test)
        else -> device.protocol.caps.name
    }
    val led = when {
        newDac -> StatusLedState.ACCENT
        connected -> StatusLedState.CONNECTED
        else -> StatusLedState.OFFLINE
    }
    StatusLedPill(
        label = label,
        led = led,
        modifier = modifier.testTag("device_status"),
        minWidth = 82.dp,
        maxWidth = 148.dp,
        textStyle = Type.label.copy(letterSpacing = 0.02.em),
        textColor = if (connected) pal.text else pal.textDim,
        onClick = { haptics.tap(); if (report != null) onReport(report) else device.connect() },
        onLongClick = { haptics.longPress(); onService() },
    )
}

@Composable
fun ResponseThumb(bands: List<Band>, form: ShelfForm, color: Color, modifier: Modifier = Modifier) {
    val db = remember(bands, form) { runCatching { Dsp.responseDb(bands, form, THUMB_GRID) }.getOrNull() }
    Canvas(modifier) {
        if (db == null) return@Canvas
        val h = size.height
        val path = Path()
        for (i in db.indices) {
            val x = size.width * i / (db.size - 1)
            val y = (h / 2 - (db[i].coerceIn(-12.0, 12.0) / 12.0 * h / 2)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private val THUMB_GRID = Dsp.FreqGrid(Dsp.logFreqs(64))

@Composable
fun simplifiedNote(s: Sender.OnDacSimplified?): String? {
    val info = s?.info ?: return null
    return if (info.fewer) pluralStringResource(R.plurals.on_dac_simplified_bands, info.to, info.from, info.to)
    else stringResource(R.string.on_dac_simplified)
}

fun oneDecimalDb(db: Double): String = String.format(java.util.Locale.ROOT, "%.1f", db)

@Composable
fun SupportCoffeeCard(
    modifier: Modifier = Modifier,
    onOpenFailed: (String) -> Unit = {},
) {
    val p = pal
    val context = LocalContext.current
    val coffeeUrl = stringResource(R.string.support_coffee_url)
    val shape = RoundedCornerShape(Radii.L)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.grid, shape)
            .drawBehind {
                drawRect(p.accent, topLeft = Offset.Zero, size = Size(3.dp.toPx(), size.height))
            }
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.support_group).uppercase(), style = Type.paramLabel, color = p.textDim)
        Text(stringResource(R.string.support_body), style = Type.small, color = p.textDim)
        AppButton(
            text = stringResource(R.string.support_coffee_button),
            primary = true,
            filled = true,
            onClick = {
                if (!ReportLink.openExternal(context, coffeeUrl)) {
                    onOpenFailed(coffeeUrl)
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("support_coffee"),
        )
    }
}

@Composable
fun TabHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    titleTag: String? = null,
    subtitleTag: String? = null,
    subtitleColor: Color = pal.textDim,
    trailing: (@Composable () -> Unit)? = null,
) {
    TabHeader(
        title = title,
        subtitle = AnnotatedString(subtitle),
        modifier = modifier,
        titleTag = titleTag,
        subtitleTag = subtitleTag,
        subtitleColor = subtitleColor,
        trailing = trailing,
    )
}

@Composable
fun TabTitleBlock(
    title: String,
    subtitle: AnnotatedString,
    modifier: Modifier = Modifier,
    titleTag: String? = null,
    subtitleTag: String? = null,
    subtitleColor: Color = pal.textDim,
    subtitleAlpha: Float = 1f,
    minTitleSp: Int = 15,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val c = pal
    val textAlign = if (horizontalAlignment == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start
    val titleStyle = Type.tabTitle.copy(
        color = c.text,
        textAlign = textAlign,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val subtitleStyle = Type.small.copy(
        textAlign = textAlign,
        lineHeight = 13.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    Column(
        modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
    ) {
        BasicText(
            text = title,
            style = titleStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = minTitleSp.sp, maxFontSize = Type.tabTitle.fontSize, stepSize = 1.sp),
            modifier = if (titleTag != null) Modifier.testTag(titleTag) else Modifier,
        )
        Text(
            text = subtitle,
            style = subtitleStyle,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = (if (subtitleTag != null) Modifier.testTag(subtitleTag) else Modifier)
                .then(if (subtitleAlpha < 1f) Modifier.alpha(subtitleAlpha) else Modifier),
        )
    }
}

@Composable
fun TabHeader(
    title: String,
    subtitle: AnnotatedString,
    modifier: Modifier = Modifier,
    titleTag: String? = null,
    subtitleTag: String? = null,
    subtitleColor: Color = pal.textDim,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Grid.GAP),
    ) {
        TabTitleBlock(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.weight(1f).padding(start = 2.dp),
            titleTag = titleTag,
            subtitleTag = subtitleTag,
            subtitleColor = subtitleColor,
        )
        trailing?.invoke()
    }
}
