package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Preamp
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.isPass
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSegmentedControl
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSlider
import io.github.tom3k5.headphonesshapepeq.ui.ProtoStepButton
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.GainFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.Scale
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.waitUp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val BAND_DELETE_HOLD_MS = 450L

private fun compactFreqLabel(hz: Double): String = when {
    hz >= 1000.0 -> {
        val k = hz / 1000.0
        if (abs(k - k.roundToInt()) < 0.05) "${k.roundToInt()}k" else String.format(java.util.Locale.US, "%.1fk", k)
    }
    else -> "${hz.roundToInt()}"
}

@Composable
private fun filterTypeLabel(type: FilterType): String = when (type) {
    FilterType.PEAK -> stringResource(R.string.filter_peak)
    FilterType.LOW_SHELF -> stringResource(R.string.filter_low_shelf)
    FilterType.HIGH_SHELF -> stringResource(R.string.filter_high_shelf)
    FilterType.HIGH_PASS -> stringResource(R.string.filter_high_pass)
    FilterType.LOW_PASS -> stringResource(R.string.filter_low_pass)
    FilterType.BAND_PASS -> stringResource(R.string.filter_band_pass)
    FilterType.ALL_PASS -> stringResource(R.string.filter_all_pass)
    FilterType.NOTCH -> stringResource(R.string.filter_notch)
    FilterType.BAND_STOP -> stringResource(R.string.filter_band_stop)
}

/**
 * Clean-slate Expert tuning panel matching `compact_eq_expert_mixer.png` and `compact_eq_expert_peq.png` 1:1:
 * - Mode switcher (`Mixer (N) | Precision PEQ`) via unified `ProtoSegmentedControl(accentActive = true)`.
 * - Vertical bipolar Mixer with centered 0 dB hairline, orange/blue bipolar fill, drag + double-tap reset.
 * - Precision PEQ card with band chips (`- | 1..N | +`), filter type selector, 4-tab param strip (`FREQ|GAIN|Q|PREAMP`),
 *   tappable value readout (`ValueSheet`), `AUTO` preamp toggle, and unified `ProtoSlider` + `ProtoStepButton`.
 */
@Composable
internal fun ExpertTunePanel(
    model: AppModel,
    profile: Profile,
    sender: Sender,
    actions: TuneActions,
    mode: EqEditMode,
    onModeChange: (EqEditMode) -> Unit,
    activeParam: Param,
    onParamChange: (Param) -> Unit,
    enabled: Boolean,
    onManualEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasFilterTypes = model.protocol.caps.types.size > 1
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val valueRowHeight = (42f * fontScale).dp
    val expertCardHeight = maxOf(166.dp, (if (hasFilterTypes) 128.dp else 92.dp) + valueRowHeight)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProtoSegmentedControl(
            labels = listOf(
                stringResource(R.string.tune_mode_mixer, profile.bands.size),
                stringResource(R.string.tune_mode_peq),
            ),
            selectedIndex = if (mode == EqEditMode.MIXER) 0 else 1,
            onSelect = { idx -> onModeChange(if (idx == 0) EqEditMode.MIXER else EqEditMode.PEQ) },
            height = 36.dp,
            accentActive = true,
            tagPrefix = "eq_mode",
            modifier = Modifier.testTag("eq_mode_switch"),
        )
        Box(Modifier.fillMaxWidth().alpha(if (sender.bypassed) 0.42f else 1f)) {
            if (mode == EqEditMode.MIXER) {
                BipolarVerticalMixer(
                    model = model,
                    profile = profile,
                    sender = sender,
                    enabled = enabled,
                    cardHeight = expertCardHeight,
                    onManualEdit = onManualEdit,
                )
            } else {
                PrecisionPeqCard(
                    model = model,
                    profile = profile,
                    sender = sender,
                    actions = actions,
                    enabled = enabled,
                    activeParam = activeParam,
                    cardHeight = expertCardHeight,
                    onParamChange = onParamChange,
                    onManualEdit = onManualEdit,
                )
            }
        }
    }
}

@Composable
private fun BipolarVerticalMixer(
    model: AppModel,
    profile: Profile,
    sender: Sender,
    enabled: Boolean,
    cardHeight: Dp,
    onManualEdit: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val negColor = originalCurveColor(c.shadowAlpha > 0.5f)
    val sorted = remember(profile.bands) { profile.bands.mapIndexed { idx, band -> idx to band }.sortedBy { it.second.freqHz } }
    val selOrig = model.selectedBand.coerceIn(0, (profile.bands.size - 1).coerceAtLeast(0))
    val scroll = rememberScrollState()
    val profState = rememberUpdatedState(profile)
    val manualState = rememberUpdatedState(onManualEdit)

    ProtoCard(
        modifier = Modifier.height(cardHeight).testTag("bipolar_mixer"),
        paddingHorizontal = 8.dp,
        paddingVertical = 9.dp,
        spacing = 2.dp,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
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
                        val span = (hi - lo).coerceAtLeast(1.0)
                        val zeroFrac = ((0.0 - lo) / span).toFloat().coerceIn(0f, 1f)
                        val valFrac = ((band.gainDb - lo) / span).toFloat().coerceIn(0f, 1f)
                        val gainValState = rememberUpdatedState(band.gainDb)

                        Column(
                            Modifier
                                .width(colW)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(Radii.S))
                                .then(if (isSel) Modifier.background(c.surface2.copy(alpha = 0.78f)) else Modifier)
                                .padding(vertical = 3.dp, horizontal = 1.dp)
                                .testTag("mixer_band_$origIdx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = when {
                                    !band.enabled -> "--"
                                    abs(band.gainDb) < 0.05 -> "0"
                                    else -> String.format(java.util.Locale.US, "%+.1f", band.gainDb)
                                },
                                style = Type.small.copy(fontSize = 9.sp, lineHeight = 12.sp),
                                color = when {
                                    !band.enabled -> c.textMute
                                    band.gainDb > 0.05 -> c.accent
                                    band.gainDb < -0.05 -> negColor
                                    isSel -> c.text
                                    else -> c.textDim
                                },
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
                                                if (!gainLocked && !sender.bypassed && !sender.abBusy) {
                                                    haptics.segTap()
                                                    manualState.value()
                                                    model.selectBand(origIdx)
                                                    model.transformBandIfCurrent(profState.value.id, origIdx, band.id) { it.copy(gainDb = 0.0) }
                                                    model.byId(profState.value.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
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
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        haptics.grab()
                                                        model.selectBand(origIdx)
                                                        manualState.value()
                                                        acc = gainValState.value
                                                        feel.start(acc)
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val hPx = size.height.coerceAtLeast(1).toFloat()
                                                        val delta = (-dragAmount / hPx) * span
                                                        acc = (acc + delta).coerceIn(lo, hi)
                                                        val q = gainScale.quantize(acc).onGainGrid(
                                                            if (band.type == FilterType.HIGH_SHELF) model.protocol.highShelfStepDb else null,
                                                        )
                                                        feel.move(q, q <= lo || q >= hi, 0.35f)
                                                        if (sender.bypassed || sender.abBusy) return@detectVerticalDragGestures
                                                        model.transformBandIfCurrent(profState.value.id, origIdx, band.id) { it.copy(gainDb = q) }
                                                        model.byId(profState.value.id)?.let { sender.auditionInRam(it, delayMs = 150L) }
                                                    },
                                                    onDragEnd = { haptics.release() },
                                                )
                                            },
                                    ),
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val padY = 8.dp.toPx()
                                    val trackH = (size.height - padY * 2f).coerceAtLeast(1f)
                                    val trackW = 4.dp.toPx()
                                    val zeroY = padY + trackH * (1f - zeroFrac)
                                    val valY = padY + trackH * (1f - valFrac)
                                    val corner = CornerRadius(trackW / 2f, trackW / 2f)

                                    drawLine(
                                        color = c.grid,
                                        start = Offset(2.dp.toPx(), zeroY),
                                        end = Offset(size.width - 2.dp.toPx(), zeroY),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                                    )
                                    drawRoundRect(
                                        color = c.track,
                                        topLeft = Offset(cx - trackW / 2f, padY),
                                        size = Size(trackW, trackH),
                                        cornerRadius = corner,
                                    )
                                    if (band.enabled && !band.type.isPass && abs(valY - zeroY) > 0.5f) {
                                        val topY = minOf(zeroY, valY)
                                        val fillH = abs(valY - zeroY)
                                        drawRoundRect(
                                            color = if (band.gainDb >= 0.0) c.accent else negColor,
                                            topLeft = Offset(cx - trackW / 2f, topY),
                                            size = Size(trackW, fillH),
                                            cornerRadius = corner,
                                        )
                                    }
                                    val pillW = 14.dp.toPx()
                                    val pillH = 6.dp.toPx()
                                    drawRoundRect(
                                        color = if (!band.enabled) c.textMute else if (isSel) c.text else c.fill,
                                        topLeft = Offset(cx - pillW / 2f, valY - pillH / 2f),
                                        size = Size(pillW, pillH),
                                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                                    )
                                }
                            }
                            Text(
                                text = compactFreqLabel(band.freqHz),
                                style = Type.small.copy(fontSize = 9.sp, lineHeight = 11.sp),
                                color = if (isSel) c.text else c.textDim,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = filterShortTag(band.type),
                                style = Type.small.copy(fontSize = 8.sp, lineHeight = 10.sp),
                                color = if (isSel) c.accent else c.textMute,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PrecisionPeqCard(
    model: AppModel,
    profile: Profile,
    sender: Sender,
    actions: TuneActions,
    enabled: Boolean,
    activeParam: Param,
    cardHeight: Dp,
    onParamChange: (Param) -> Unit,
    onManualEdit: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val caps = model.protocol.caps
    val selIdx = model.selectedBand.coerceIn(0, (profile.bands.size - 1).coerceAtLeast(0))
    val band = profile.bands.getOrNull(selIdx) ?: return
    val types = remember(caps) { caps.types.toList() }

    ProtoCard(
        modifier = Modifier.height(cardHeight).testTag("precision_peq_panel"),
        paddingHorizontal = 10.dp,
        paddingVertical = 5.dp,
        spacing = 4.dp,
    ) {
        // 1. Band strip: `-` (hold to delete) | 1..N chips | `+` (add)
        BandChipStrip(
            bands = profile.bands,
            selectedIndex = selIdx,
            maxBands = model.maxBands,
            enabled = enabled,
            onSelect = { idx -> haptics.segTap(); model.selectBand(idx) },
            onDoubleTap = { idx ->
                if (sender.bypassed || sender.abBusy) return@BandChipStrip
                onManualEdit()
                model.toggleBypass(idx)
                model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
            },
            onLongPress = { idx -> haptics.longPress(); actions.band(idx) },
            onDeleteCurrent = {
                if (sender.bypassed || sender.abBusy) return@BandChipStrip
                onManualEdit()
                model.deleteBand(selIdx)
                model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
            },
            onAddBand = {
                if (sender.bypassed || sender.abBusy) return@BandChipStrip
                onManualEdit()
                model.addBand()
                model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
            },
        )

        // 2. Filter type strip (only shown when the DAC offers >1 filter type)
        if (types.size > 1) {
            val typeLabels = types.map { filterTypeLabel(it) }
            val currentTypeIdx = types.indexOf(band.type).coerceAtLeast(0)
            if (types.size <= 4) {
                ProtoSegmentedControl(
                    labels = typeLabels,
                    selectedIndex = currentTypeIdx,
                    onSelect = { idx ->
                        if (sender.bypassed || sender.abBusy) return@ProtoSegmentedControl
                        onManualEdit()
                        model.setType(types[idx])
                        model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
                    },
                    height = 32.dp,
                    enabled = enabled,
                    accentActive = true,
                    tagPrefix = "filter_type",
                    modifier = Modifier.testTag("filter_type_row"),
                )
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("filter_type_row"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    types.forEachIndexed { idx, ft ->
                        val active = idx == currentTypeIdx
                        val shape = RoundedCornerShape(Radii.S)
                        Box(
                            Modifier
                                .height(32.dp)
                                .clip(shape)
                                .background(if (active) c.surface2 else c.track)
                                .border(1.dp, if (active) c.accent else c.grid, shape)
                                .clickable(enabled = enabled, role = Role.Tab) {
                                    if (sender.bypassed || sender.abBusy) return@clickable
                                    haptics.segTap()
                                    onManualEdit()
                                    model.setType(ft)
                                    model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("filter_type_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = typeLabels[idx],
                                style = Type.small,
                                color = if (active) c.accent else c.textDim,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // 3. Parameter selector (FREQ | GAIN | Q | PREAMP)
        val params = listOf(Param.FREQ, Param.GAIN, Param.Q, Param.PREAMP)
        ProtoSegmentedControl(
            labels = params.map { stringResource(it.labelRes) },
            selectedIndex = params.indexOf(activeParam).coerceAtLeast(0),
            onSelect = { idx -> onParamChange(params[idx]) },
            height = 32.dp,
            enabled = true,
            accentActive = true,
            tagPrefix = "peq_param",
            modifier = Modifier.testTag("peq_param_tabs"),
        )

        // 4. Active parameter readout (tap -> ValueSheet) + ProtoStepButton + ProtoSlider
        PeqValueSliderRow(
            model = model,
            profile = profile,
            band = band,
            bandIndex = selIdx,
            param = activeParam,
            sender = sender,
            actions = actions,
            enabled = enabled,
            onManualEdit = onManualEdit,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BandChipStrip(
    bands: List<Band>,
    selectedIndex: Int,
    maxBands: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    onDoubleTap: (Int) -> Unit,
    onLongPress: (Int) -> Unit,
    onDeleteCurrent: () -> Unit,
    onAddBand: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val canDelete = enabled && bands.size > 1
    val canAdd = enabled && bands.size < maxBands
    var deleteFill by remember { mutableFloatStateOf(0f) }
    val onDelNow = rememberUpdatedState(onDeleteCurrent)
    val canDelNow = rememberUpdatedState(canDelete)

    val deleteBandDesc = stringResource(R.string.tune_delete_band)
    Row(
        Modifier.fillMaxWidth().height(42.dp).testTag("band_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Hold-to-delete `-` button (accessible touch target around 32 dp visual pill)
        val delShape = RoundedCornerShape(Radii.S)
        Box(
            Modifier
                .width(Grid.ACTION_H)
                .height(42.dp)
                .semantics { contentDescription = deleteBandDesc }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (!canDelNow.value) {
                            haptics.reject()
                            return@awaitEachGesture
                        }
                        down.consume()
                        haptics.holdStart(BAND_DELETE_HOLD_MS.toInt())
                        val animJob = scope.launch {
                            val steps = 15
                            for (s in 1..steps) {
                                delay(BAND_DELETE_HOLD_MS / steps)
                                deleteFill = s.toFloat() / steps
                            }
                        }
                        val released = withTimeoutOrNull(BAND_DELETE_HOLD_MS + 20L) { waitUp(down) }
                        animJob.cancel()
                        if (released == null) {
                            haptics.release()
                            deleteFill = 0f
                            onDelNow.value()
                            waitUp(down)
                        } else {
                            haptics.holdCancel(deleteFill)
                            deleteFill = 0f
                        }
                    }
                }
                .testTag("band_delete"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(delShape)
                    .background(if (canDelete) c.surface2 else c.surface2.copy(alpha = 0.45f))
                    .border(1.dp, if (deleteFill > 0.05f) c.accent else c.grid, delShape),
                contentAlignment = Alignment.Center,
            ) {
                if (deleteFill > 0f) {
                    Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(deleteFill).background(c.accent.copy(alpha = 0.35f)))
                }
                Icon(MaterialIcons.Rounded.Remove, contentDescription = null, tint = if (canDelete) c.text else c.textMute, modifier = Modifier.size(15.dp))
            }
        }

        // Scrollable / even-width band chips 1..N (32 dp visual pill inside 42 dp strip)
        val scroll = rememberScrollState()
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (bands.size > 8) Modifier.horizontalScroll(scroll) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bands.forEachIndexed { idx, band ->
                val sel = idx == selectedIndex
                val chipShape = RoundedCornerShape(Radii.S)
                val chipMod = if (bands.size > 8) Modifier.width(34.dp) else Modifier.weight(1f)
                val interaction = remember { MutableInteractionSource() }
                Box(
                    chipMod
                        .fillMaxHeight()
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(idx) },
                            onDoubleClick = { onDoubleTap(idx) },
                            onLongClick = { onLongPress(idx) },
                        )
                        .testTag("band_chip_$idx"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(chipShape)
                            .background(
                                when {
                                    sel -> c.accent.copy(alpha = 0.18f)
                                    !band.enabled -> c.bg
                                    else -> c.surface2
                                },
                            )
                            .border(1.dp, if (sel) c.accent else c.grid, chipShape)
                            .indication(interaction, LocalIndication.current),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = Type.segment,
                            color = when {
                                !band.enabled -> c.textMute
                                sel -> c.accent
                                else -> c.textDim
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Add band `+` button (accessible touch target around 32 dp visual pill)
        ProtoStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_empty_bands_add),
            enabled = canAdd,
            onClick = { haptics.tap(); onAddBand() },
            width = 32.dp,
            height = 32.dp,
            touchHeight = 42.dp,
            iconSize = 15.dp,
            tag = "band_add",
        )
    }
}

@Composable
private fun PeqValueSliderRow(
    model: AppModel,
    profile: Profile,
    band: Band,
    bandIndex: Int,
    param: Param,
    sender: Sender,
    actions: TuneActions,
    enabled: Boolean,
    onManualEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val caps = model.protocol.caps
    val isPreamp = param == Param.PREAMP
    val wholeDb = model.protocol.preampStep == 1.0
    val autoPreamp = isPreamp && profile.preampDb == null
    val gainStep = if (param == Param.GAIN && band.type == FilterType.HIGH_SHELF) model.protocol.highShelfStepDb
        else if (isPreamp) model.protocol.preampStep else null

    val scale: Scale = remember(param, band.type, model.protocol) {
        if (isPreamp) {
            Scale.GAIN.bounded(model.protocol.preampMin, model.protocol.preampMax)
        } else {
            param.scaleFor(caps, band.type)!!
        }
    }

    val currentValue = remember(param, band, profile.preampDb, model.protocol) {
        if (isPreamp) runCatching { model.shownPreamp(profile) }.getOrDefault(0.0)
        else param.of(band)
    }

    val controlEnabled = enabled && when {
        isPreamp -> !autoPreamp && model.protocol.preampMax > model.protocol.preampMin
        param == Param.GAIN -> !band.type.isPass && band.enabled
        param == Param.Q -> scale.max > scale.min && band.enabled
        else -> band.enabled
    }

    val applyValue: (Double, Boolean) -> Unit = { next, immediate ->
        if (!sender.bypassed && !sender.abBusy) {
            onManualEdit()
            if (isPreamp) {
                model.setPreamp(next)
            } else {
                model.transformBandIfCurrent(profile.id, bandIndex, band.id) { param.set(it, next) }
            }
            model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = if (immediate) 20L else 150L) }
        }
    }

    val centered = param == Param.GAIN
    val fraction = remember(currentValue, scale, centered) {
        val t = scale.toPos(currentValue).coerceIn(0f, 1f)
        if (centered) {
            val z = scale.toPos(0.0).coerceIn(0f, 1f)
            if (currentValue >= 0.0 && z < 1f) ((t - z) / (1f - z)).coerceIn(0f, 1f)
            else if (currentValue < 0.0 && z > 0f) -((z - t) / z).coerceIn(0f, 1f)
            else 0f
        } else t
    }

    Row(
        modifier.fillMaxWidth().heightIn(min = 42.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        // Tappable value readout (opens ValueSheet for exact numeric entry)
        Column(
            Modifier
                .width(78.dp)
                .clip(RoundedCornerShape(Radii.S))
                .clickable(enabled = enabled && (!isPreamp || !autoPreamp), role = Role.Button) {
                    haptics.tap()
                    actions.value(param)
                }
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("peq_value_${param.name.lowercase()}"),
        ) {
            Text(
                text = stringResource(param.labelRes),
                style = Type.paramLabel,
                color = c.textDim,
                maxLines = 1,
            )
            Text(
                text = param.text(currentValue, wholeDb),
                style = Type.segment,
                color = if (controlEnabled) c.text else c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isPreamp) {
            val autoShape = RoundedCornerShape(Radii.S)
            Box(
                Modifier
                    .height(30.dp)
                    .clip(autoShape)
                    .background(if (autoPreamp) c.accent.copy(alpha = 0.16f) else c.surface2)
                    .border(1.dp, if (autoPreamp) c.accent else c.grid, autoShape)
                    .clickable(enabled = enabled, role = Role.Switch) {
                        if (sender.bypassed || sender.abBusy) return@clickable
                        haptics.segTap()
                        model.setPreampAuto(!autoPreamp)
                        model.byId(profile.id)?.let { sender.auditionInRam(it, delayMs = 20L) }
                    }
                    .padding(horizontal = 8.dp)
                    .testTag("preamp_auto_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tune_preamp_auto),
                    style = Type.small,
                    color = if (autoPreamp) c.accent else c.textDim,
                    maxLines = 1,
                )
            }
        }

        ProtoStepButton(
            icon = MaterialIcons.Rounded.Remove,
            description = stringResource(R.string.tune_step_decrease, stringResource(param.labelRes)),
            enabled = controlEnabled && currentValue > scale.min + 1e-6,
            onClick = {
                val next = param.stepBy(currentValue, -1, scale, gainStep)
                if (next == currentValue) haptics.reject() else { haptics.tap(); applyValue(next, true) }
            },
            touchHeight = 42.dp,
            tag = "peq_step_minus",
        )

        ProtoSlider(
            fraction = fraction,
            centered = centered,
            enabled = controlEnabled,
            onFractionChange = { f ->
                val raw = if (centered) {
                    if (f >= 0f) f.toDouble() * scale.max else (-f).toDouble() * scale.min
                } else {
                    scale.fromPos(f)
                }
                val next = if (isPreamp) {
                    Preamp.floorTo(raw.coerceIn(scale.min, scale.max), model.protocol.preampStep)
                } else {
                    scale.quantize(raw.coerceIn(scale.min, scale.max)).onGainGrid(gainStep)
                }
                if (next != currentValue) {
                    if (param.crossing(currentValue, next) > 0) haptics.segTap() else haptics.tap()
                    applyValue(next, false)
                }
            },
            modifier = Modifier.weight(1f),
            tag = "peq_slider_${param.name.lowercase()}",
        )

        ProtoStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_step_increase, stringResource(param.labelRes)),
            enabled = controlEnabled && currentValue < scale.max - 1e-6,
            onClick = {
                val next = param.stepBy(currentValue, +1, scale, gainStep)
                if (next == currentValue) haptics.reject() else { haptics.tap(); applyValue(next, true) }
            },
            touchHeight = 42.dp,
            tag = "peq_step_plus",
        )
    }
}
