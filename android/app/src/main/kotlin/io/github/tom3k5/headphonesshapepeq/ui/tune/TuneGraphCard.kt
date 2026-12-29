package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.kit.Fmt
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import kotlin.math.abs

/**
 * Material 3 Primary Focus Pane for the EQ screen:
 * 1) Legend row (Target OPRA / Simulation · Original (−EQ) · Corrected)
 * 2) Single-source Inspector Bar (touch-readout in Simple; active band + contextual action in Expert)
 * 3) Frequency Response Graph canvas + Simplified DAC preview pill + transient GraphNotice
 * 4) Expert-only strict 1-row 3-column toolbar (Axis lock · 48k Nyquist · Delta Δ) outside the plot area.
 */
@Composable
internal fun TuneGraphCard(
    model: AppModel,
    profile: Profile,
    experienceMode: TuneExperienceMode,
    expertInMixer: Boolean,
    targetLabel: String?,
    isSimulation: Boolean,
    headphoneName: String?,
    showTarget: Boolean,
    showOriginal: Boolean,
    showCorrected: Boolean,
    abBypassed: Boolean,
    bandsEnabled: Boolean,
    previewing: Boolean,
    simplified: Sender.OnDacSimplified?,
    targetCurve: DoubleArray?,
    originalCurve: DoubleArray?,
    axisLock: GraphAxisLock,
    showCramping: Boolean,
    deltaView: Boolean,
    inspectReading: GraphInspectReading?,
    onInspect: (GraphInspectReading?) -> Unit,
    onTargetClick: () -> Unit,
    onTargetLongClick: () -> Unit,
    onOriginalClick: () -> Unit,
    onOriginalLongClick: () -> Unit,
    onCorrectedClick: () -> Unit,
    onAxisLockCycle: () -> Unit,
    onToggleCramping: () -> Unit,
    onToggleDelta: () -> Unit,
    onExpertBarAction: () -> Unit,
    modifier: Modifier = Modifier,
    onGraphEqEdited: (immediate: Boolean) -> Unit = {},
    canRevertProfile: Boolean = false,
    onRevertProfile: () -> Unit = {},
) {
    val c = pal
    val graphShape = RoundedCornerShape(Radii.L)
    val isExpert = experienceMode == TuneExperienceMode.EXPERT
    val selIdx = model.selectedBand.coerceIn(0, (profile.bands.size - 1).coerceAtLeast(0))
    val selBand = profile.bands.getOrNull(selIdx)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .lift(graphShape)
                .clip(graphShape)
                .background(c.surface)
                .border(1.dp, c.grid, graphShape)
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = 5.dp,
                    bottom = if (isExpert && profile.bands.isNotEmpty()) 2.dp else 5.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            CurveLegendRow(
                targetLabel = targetLabel,
                isSimulation = isSimulation,
                headphoneName = headphoneName,
                showTarget = showTarget && !abBypassed,
                showOriginal = (showOriginal && originalCurve != null) || abBypassed,
                highlightOriginal = abBypassed,
                showCorrected = showCorrected && profile.bands.isNotEmpty() && !abBypassed,
                onTargetClick = onTargetClick,
                onTargetLongClick = onTargetLongClick,
                onOriginalClick = onOriginalClick,
                onOriginalLongClick = onOriginalLongClick,
                onCorrectedClick = onCorrectedClick,
            )

            GraphInspectorBar(
                isExpert = isExpert,
                expertInMixer = expertInMixer,
                bandIndex = selIdx,
                band = selBand,
                hasNonFlatEq = model.hasNonFlatEq(profile),
                canRevertProfile = canRevertProfile,
                reading = inspectReading,
                enabled = bandsEnabled,
                onActionClick = onExpertBarAction,
                onRevertClick = onRevertProfile,
            )

            Box(Modifier.fillMaxWidth().weight(1f)) {
                ResponseGraph(
                    model = model,
                    profile = profile,
                    modifier = Modifier.fillMaxSize(),
                    bypassed = abBypassed,
                    enabled = bandsEnabled,
                    interactiveNodes = isExpert,
                    showTargetLine = showTarget,
                    showCorrectedCurve = showCorrected,
                    deltaView = isExpert && deltaView,
                    inspectFreqHz = inspectReading?.freqHz,
                    onInspect = onInspect,
                    onGraphEqEdited = onGraphEqEdited,
                    dac = if (previewing && simplified != null) simplified.bands else null,
                    targetCurve = if (showTarget) targetCurve else null,
                    originalCurve = if (showOriginal || abBypassed) originalCurve else null,
                    axisLock = axisLock,
                    showCramping = isExpert && showCramping,
                    crampingRateHz = Dsp.REFERENCE_DAC_FS,
                    surfaceLifted = false,
                )
                if (previewing && simplified != null) {
                    SimplifiedPill(simplified, Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 36.dp, end = 12.dp))
                } else {
                    GraphNotice(model, Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 36.dp, end = 12.dp))
                }
            }

            if (isExpert && profile.bands.isNotEmpty()) {
                val crampDeltaDb = remember(profile.bands, model.protocol.shelfForm) {
                    Dsp.maxCrampingDb(profile.bands, model.protocol.shelfForm, Dsp.REFERENCE_DAC_FS)
                }
                ExpertGraphToolsRow(
                    axisLock = axisLock,
                    crampDeltaDb = crampDeltaDb,
                    showCramping = showCramping,
                    deltaView = deltaView && targetCurve != null,
                    enabled = bandsEnabled,
                    crampingEnabled = !abBypassed,
                    deltaEnabled = !abBypassed && targetCurve != null,
                    onAxisLockClick = onAxisLockCycle,
                    onCrampingClick = onToggleCramping,
                    onDeltaClick = onToggleDelta,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurveLegendRow(
    targetLabel: String?,
    isSimulation: Boolean,
    headphoneName: String?,
    showTarget: Boolean,
    showOriginal: Boolean,
    highlightOriginal: Boolean,
    showCorrected: Boolean,
    onTargetClick: () -> Unit,
    onTargetLongClick: () -> Unit,
    onOriginalClick: () -> Unit,
    onOriginalLongClick: () -> Unit,
    onCorrectedClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val dark = c.shadowAlpha > 0.5f
    val origColor = originalCurveColor(dark)
    val targColor = if (isSimulation) targetCurveColor(dark) else opraZeroTargetColor(dark)
    val targetDesc = stringResource(R.string.graph_target_picker_desc)
    val origDesc = stringResource(R.string.graph_original_toggle_desc)
    val customDesc = stringResource(R.string.graph_custom_mode_desc)
    val targetText = if (isSimulation && targetLabel != null) {
        "${stringResource(R.string.graph_curve_target)} · $targetLabel"
    } else {
        stringResource(R.string.graph_curve_target_opra)
    }

    Row(
        Modifier.fillMaxWidth().testTag("graph_legend"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurveLegendItem(
            label = targetText,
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
                .padding(horizontal = 4.dp, vertical = 2.dp)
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
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("legend_original"),
        )
        CurveLegendItem(
            label = stringResource(R.string.graph_curve_corrected),
            lineColor = c.accent,
            dashed = false,
            active = showCorrected,
            modifier = Modifier
                .clip(RoundedCornerShape(Radii.S))
                .semantics { contentDescription = customDesc }
                .clickable(role = Role.Button) { haptics.tap(); onCorrectedClick() }
                .padding(horizontal = 4.dp, vertical = 2.dp)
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
    Row(
        modifier.alpha(if (active) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(Modifier.width(14.dp).height(4.dp)) {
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

@Composable
private fun GraphInspectorBar(
    isExpert: Boolean,
    expertInMixer: Boolean,
    bandIndex: Int,
    band: Band?,
    hasNonFlatEq: Boolean,
    canRevertProfile: Boolean,
    reading: GraphInspectReading?,
    enabled: Boolean,
    onActionClick: () -> Unit,
    onRevertClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(10.dp)
    val live = reading != null
    val bg = if (c.shadowAlpha > 0.5f) c.bg.copy(alpha = 0.45f) else c.surface2
    val borderColor = if (live) c.accent.copy(alpha = 0.45f) else c.grid

    val text = when {
        reading != null -> {
            val freqTxt = "${Fmt.freq(reading.freqHz)} Hz"
            val origTxt = formatSignedDb(reading.origDb)
            val corrTxt = formatSignedDb(reading.correctedDb)
            stringResource(R.string.graph_inspect_reading, freqTxt, origTxt, corrTxt)
        }
        isExpert && band != null -> {
            "#${bandIndex + 1} · ${filterShortTag(band.type)} · ${Fmt.freq(band.freqHz)} Hz · ${Fmt.gain(band.gainDb)} dB · Q ${Fmt.q(band.q)}"
        }
        else -> stringResource(R.string.graph_inspect_prompt)
    }

    val barHeight = (28f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .testTag("graph_inspector_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = text,
            style = Type.small,
            color = if (live || (isExpert && band?.enabled == true)) c.text else c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (reading != null) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.accent.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(reading.zoneLabelRes()),
                    style = Type.small,
                    color = c.accent,
                    maxLines = 1,
                )
            }
        } else if (isExpert && band != null) {
            if (expertInMixer && canRevertProfile) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.surface2)
                        .border(1.dp, c.grid, RoundedCornerShape(50))
                        .clickable(enabled = enabled, role = Role.Button) {
                            haptics.segTap()
                            onRevertClick()
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("mixer_restore_profile"),
                ) {
                    Text(
                        text = stringResource(R.string.library_action_restore),
                        style = Type.small,
                        color = c.textDim,
                        maxLines = 1,
                    )
                }
            }
            val showAction = if (expertInMixer) hasNonFlatEq else true
            if (showAction) {
                val actionLabel = if (expertInMixer) {
                    stringResource(R.string.tune_mixer_zero)
                } else if (band.enabled) {
                    stringResource(R.string.tune_band_active)
                } else {
                    stringResource(R.string.tune_band_muted)
                }
                val actionHighlighted = !expertInMixer && !band.enabled
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (actionHighlighted) c.accent.copy(alpha = 0.20f) else c.surface2)
                        .border(1.dp, if (actionHighlighted) c.accent else c.grid, RoundedCornerShape(50))
                        .clickable(enabled = enabled, role = Role.Button) {
                            haptics.segTap()
                            onActionClick()
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag(if (expertInMixer) "mixer_zero_all" else "peq_mute_band"),
                ) {
                    Text(
                        text = actionLabel,
                        style = Type.small,
                        color = if (actionHighlighted) c.accent else c.textDim,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Strict 1-row, 3-equal-column toolbar below the plot area in Expert mode (never wraps onto 2 rows). */
@Composable
private fun ExpertGraphToolsRow(
    axisLock: GraphAxisLock,
    crampDeltaDb: Double,
    showCramping: Boolean,
    deltaView: Boolean,
    enabled: Boolean,
    crampingEnabled: Boolean,
    deltaEnabled: Boolean,
    onAxisLockClick: () -> Unit,
    onCrampingClick: () -> Unit,
    onDeltaClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val crampColor = crampingCurveColor(c.shadowAlpha > 0.5f)
    val axisShort = when (axisLock) {
        GraphAxisLock.FREE -> stringResource(R.string.tune_axis_lock_free)
        GraphAxisLock.FREQ_ONLY -> stringResource(R.string.tune_axis_lock_freq)
        GraphAxisLock.GAIN_ONLY -> stringResource(R.string.tune_axis_lock_gain)
    }
    val axisLabel = stringResource(R.string.graph_tool_axis, axisShort)
    val nyquistLabel = if (crampDeltaDb >= 0.15) {
        stringResource(R.string.tune_nyquist_chip_diff, 48, crampDeltaDb)
    } else {
        stringResource(R.string.tune_nyquist_chip, 48)
    }
    val deltaLabel = stringResource(R.string.graph_tool_delta)

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.grid))
        Row(
            Modifier
                .fillMaxWidth()
                .testTag("graph_tools_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GraphToolButton(
                label = axisLabel,
                active = axisLock != GraphAxisLock.FREE,
                activeColor = c.accent,
                enabled = enabled,
                desc = stringResource(R.string.tune_axis_lock_desc, axisShort),
                tag = "graph_axis_lock",
                modifier = Modifier.weight(1f),
                onClick = { haptics.segTap(); onAxisLockClick() },
            )
            GraphToolButton(
                label = nyquistLabel,
                active = showCramping,
                activeColor = crampColor,
                enabled = crampingEnabled,
                desc = stringResource(R.string.tune_nyquist_desc, 48),
                tag = "graph_nyquist_toggle",
                modifier = Modifier.weight(1f),
                onClick = { haptics.segTap(); onCrampingClick() },
            )
            GraphToolButton(
                label = deltaLabel,
                active = deltaView,
                activeColor = c.accent,
                enabled = deltaEnabled,
                desc = deltaLabel,
                tag = "graph_delta_toggle",
                modifier = Modifier.weight(1f),
                onClick = { haptics.segTap(); onDeltaClick() },
            )
        }
    }
}

@Composable
private fun GraphToolButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    enabled: Boolean,
    desc: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = pal
    val shape = RoundedCornerShape(10.dp)
    val bg = if (active && enabled) activeColor.copy(alpha = 0.16f).compositeOver(c.surface) else c.surface2
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .heightIn(min = 34.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .semantics { contentDescription = desc }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp)
                .clip(shape)
                .background(bg)
                .border(1.dp, if (active && enabled) activeColor else c.grid, shape)
                .indication(interaction, LocalIndication.current)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = Type.small,
                color = if (active && enabled) activeColor else c.textDim,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun formatSignedDb(db: Double): String {
    val clean = if (abs(db) < 0.05) 0.0 else db
    return if (clean > 0.0) String.format(java.util.Locale.US, "+%.1f", clean)
    else String.format(java.util.Locale.US, "%.1f", clean)
}

internal fun filterShortTag(type: FilterType): String = when (type) {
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
