package io.github.tom3k5.headphonesshapepeq.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.tune.HOLD_MS
import io.github.tom3k5.headphonesshapepeq.ui.tune.waitUp
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The status LED when the DAC is connected. */
private val LED_ON = Color(0xFF46D17A)

/** Visual height of compact header capsules (EQ undo/save, DAC pill, Library status pill). */
val HEADER_CAPSULE_H = 40.dp

/** Visual state of the status LED inside [StatusLedPill]. */
enum class StatusLedState { CONNECTED, ACCENT, OFFLINE }

/**
 * Shared header status capsule used by both EQ's DAC pill and Library's device status pill:
 * pill-shaped surface with subtle border and the status LED on the right, inside a 48 dp touch box.
 */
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
    val shape = RoundedCornerShape(50)
    val touchBox = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                .border(1.dp, p.track, shape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                label,
                style = textStyle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Canvas(Modifier.size(8.dp)) {
                val r = size.minDimension / 2
                when (led) {
                    StatusLedState.CONNECTED -> drawCircle(LED_ON, r)
                    StatusLedState.ACCENT -> drawCircle(p.accent, r)
                    StatusLedState.OFFLINE -> drawCircle(p.textMute, r - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
    }
}

/**
 * Device status in the Library (a pill: label + right-aligned LED): tap = USB permission / connect, long-press = service screen.
 * Uses [StatusLedPill] so its capsule matches the EQ tab's DAC pill identically.
 */
@Composable
fun DeviceStatus(device: DeviceController, onService: () -> Unit, modifier: Modifier = Modifier, unknown: UnknownDac? = null, onReport: (UnknownDac) -> Unit = {}, unknownAlways: Boolean = false) {
    val haptics = LocalHaptics.current
    val noDac = !device.busy && !device.tapToConnect && device.link == Link.NO_DAC
    // [unknownAlways] (review hook `simulate unknown-real`): the real DAC is the unknown device, so the pill says so whatever the link is
    val report = if (noDac || unknownAlways) unknown else null
    // a DAC on the shared list of rejected DACs is no NEW DAC: plain USB AUDIO, no accent dot; the tap still opens its sheet with the reason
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

/**
 * The app's one standard button (every sheet button): [Grid.ROW] tall, L corners, a raised [Palette.surface2]
 * block with [Type.segment] text. [primary] = the orange of HOLD TO SEND. Disabled = muted text, same block.
 */
@Composable
fun AppButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, primary: Boolean = false) {
    val p = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    Box(
        modifier
            .height(Grid.ROW)
            .lift(shape, Lift.RAISED)
            .clip(shape)
            .background(if (primary) p.accent else p.surface2)
            .clickable(enabled = enabled, role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = Type.segment,
            color = when {
                !enabled -> if (primary) p.onAccent.copy(alpha = 0.5f) else p.textMute
                primary -> p.onAccent
                else -> p.text
            },
            maxLines = 1,
        )
    }
}

/**
 * Press-and-hold action button matching HoldToSend: fills left-to-right over [HOLD_MS] while sinking
 * so destructive or overwrite actions cannot be triggered by an accidental tap.
 */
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
    val shape = RoundedCornerShape(Radii.L)
    val holdShadow = rememberShadowSteps(shape, p.shadow)
    Box(
        modifier
            .height(Grid.ROW)
            .steppedShadow(
                holdShadow,
                radiusDp = { 10f * (1f - 0.6f * fill.value) },
                offsetYDp = { 4f * (1f - 0.7f * fill.value) },
                alpha = { 0.45f * p.shadowAlpha },
            )
            .clip(shape)
            .background(if (primary) p.accent else p.surface2)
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
                .background(if (primary) p.onAccent.copy(alpha = 0.22f) else p.accent.copy(alpha = 0.28f)),
        )
        BasicText(
            text = text,
            style = Type.button.copy(color = if (primary) p.onAccent else p.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

/**
 * Raised high-contrast light action button (`c.text` fill, `c.bg` text): [Grid.ROW] tall, L corners,
 * with tap haptics. Used for primary actions in sheets and the test-DAC page.
 */
@Composable
fun LightActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    Box(
        modifier
            .height(Grid.ROW)
            .lift(shape, Lift.RAISED)
            .clip(shape)
            .background(p.text)
            .clickable(enabled = enabled, role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.segment, color = p.bg, maxLines = 1)
    }
}

/** A small real-response thumbnail of [bands] (enabled bands, -12..+12 dB), shelves drawn in [form] (the attached DAC's, [ShelfForm]); the key of the remembered curve holds both, so another DAC redraws it. */
@Composable
fun ResponseThumb(bands: List<Band>, form: ShelfForm, color: Color, modifier: Modifier = Modifier) {
    val db = remember(bands, form) { runCatching { Dsp.responseDb(bands, form, THUMB_GRID) }.getOrNull() }
    Canvas(modifier) {
        if (db == null) return@Canvas // Invalid response must never be drawn as a flat or NaN curve.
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

/** The words after ON DAC when the DAC holds a simplified version of the profile ([io.github.tom3k5.headphonesshapepeq.model.Sender.simplifiedOnDac]): "SIMPLIFIED 10 TO 8 BANDS", or "SIMPLIFIED" with the same count. */
@Composable
fun simplifiedNote(s: io.github.tom3k5.headphonesshapepeq.model.Sender.OnDacSimplified?): String? {
    val info = s?.info ?: return null
    return if (info.fewer) androidx.compose.ui.res.pluralStringResource(R.plurals.on_dac_simplified_bands, info.to, info.from, info.to)
    else stringResource(R.string.on_dac_simplified)
}

/** dB with one decimal for the preview of EQ simplified ("0.6"), the same digits in every language. */
fun oneDecimalDb(db: Double): String = String.format(java.util.Locale.ROOT, "%.1f", db)

/**
 * Project support card matching the desktop InnoVibe companion workflow: highlights project support copy
 * and opens the locale-aware InnoVibe Ko-fi page in the browser, copying the URL on failure.
 */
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
            .drawBehind {
                drawRect(p.accent, topLeft = Offset.Zero, size = Size(3.dp.toPx(), size.height))
            }
            .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.support_group), style = Type.segment, color = p.text)
        Text(stringResource(R.string.support_body), style = Type.small, color = p.textDim)
        AppButton(
            text = stringResource(R.string.support_coffee_button),
            primary = true,
            onClick = {
                if (!ReportLink.openExternal(context, coffeeUrl)) {
                    onOpenFailed(coffeeUrl)
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("support_coffee"),
        )
    }
}

/**
 * Unified 56 dp tab header shared by DAC and Profile tabs (Option A):
 * left-aligned 30 sp Bold title (auto-scaled on long hardware names) above a 10 sp subtitle in one column,
 * with an optional trailing status pill on the right.
 */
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

/**
 * Unified title + subtitle stack shared across all three main tabs (DAC, EQ, PROFILES) so title height,
 * subtitle size, line height, and vertical placement inside the 56 dp header row stay identical.
 */
@Composable
fun TabTitleBlock(
    title: String,
    subtitle: AnnotatedString,
    modifier: Modifier = Modifier,
    titleTag: String? = null,
    subtitleTag: String? = null,
    subtitleColor: Color = pal.textDim,
    subtitleAlpha: Float = 1f,
    minTitleSp: Int = 16,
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
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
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
        modifier.fillMaxWidth().height(Grid.ROW),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Grid.GAP),
    ) {
        TabTitleBlock(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.weight(1f).padding(start = 6.dp),
            titleTag = titleTag,
            subtitleTag = subtitleTag,
            subtitleColor = subtitleColor,
        )
        trailing?.invoke()
    }
}
