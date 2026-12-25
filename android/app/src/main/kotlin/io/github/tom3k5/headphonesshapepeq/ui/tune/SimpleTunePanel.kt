package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Daily-use Simple mode tuning card:
 * - 4 mood preset chips (Neutral / Warm / Vocal / Bright)
 * - Always-visible centered bipolar 3-band Tone Tilt sliders (Bass / Vocals / Air) with +/- micro-steps and Reset
 * - Optional banner when the active profile contains manual PEQ edits from Expert mode.
 */
@Composable
internal fun SimpleTunePanel(
    bassDb: Double,
    vocalsDb: Double,
    airDb: Double,
    hasManualExpertEdits: Boolean,
    canRestoreOpra: Boolean,
    enabled: Boolean,
    onChange: (bassDb: Double, vocalsDb: Double, airDb: Double) -> Unit,
    onRestoreOpra: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    val dirty = abs(bassDb) >= 0.05 || abs(vocalsDb) >= 0.05 || abs(airDb) >= 0.05

    Column(
        modifier = modifier
            .fillMaxWidth()
            .lift(shape)
            .clip(shape)
            .background(c.surface)
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag("tone_tilt_panel"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.tune_tone_title),
                style = Type.small,
                color = c.textDim,
                maxLines = 1,
            )
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(Radii.S))
                    .clickable(enabled = dirty && enabled, role = Role.Button) {
                        haptics.tap()
                        onChange(0.0, 0.0, 0.0)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("tilt_reset"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tune_tone_reset),
                    style = Type.small,
                    color = if (dirty && enabled) c.accent else c.textMute,
                )
            }
        }

        // 4 Mood preset chips in a single balanced row (>= 48 dp touch target)
        Row(
            Modifier.fillMaxWidth().testTag("mood_presets_row"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            ToneMood.entries.forEach { mood ->
                val active = mood.matches(bassDb, vocalsDb, airDb)
                val chipShape = RoundedCornerShape(10.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(chipShape)
                        .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface2)
                        .border(1.dp, if (active) c.accent else c.grid, chipShape)
                        .clickable(enabled = enabled, role = Role.Button) {
                            haptics.segTap()
                            onChange(mood.bassDb, mood.vocalsDb, mood.airDb)
                        }
                        .padding(horizontal = 4.dp)
                        .testTag("mood_${mood.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(mood.labelRes),
                        style = Type.small,
                        color = if (active) c.accent else c.textDim,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        SimpleTiltSliderRow(
            label = stringResource(R.string.tune_tone_bass),
            valueDb = bassDb,
            tag = "tilt_bass",
            enabled = enabled,
            onSlide = { onChange(it, vocalsDb, airDb) },
        )
        SimpleTiltSliderRow(
            label = stringResource(R.string.tune_tone_vocals),
            valueDb = vocalsDb,
            tag = "tilt_vocals",
            enabled = enabled,
            onSlide = { onChange(bassDb, it, airDb) },
        )
        SimpleTiltSliderRow(
            label = stringResource(R.string.tune_tone_air),
            valueDb = airDb,
            tag = "tilt_air",
            enabled = enabled,
            onSlide = { onChange(bassDb, vocalsDb, it) },
        )

        if (hasManualExpertEdits) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.surface2)
                    .padding(horizontal = 9.dp, vertical = 2.dp)
                    .testTag("manual_edits_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.tune_manual_edits_banner),
                    style = Type.small,
                    color = c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (canRestoreOpra) {
                    Box(
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(enabled = enabled, role = Role.Button) {
                                haptics.tap()
                                onRestoreOpra()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("restore_opra_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.tune_restore_opra),
                            style = Type.small,
                            color = c.accent,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Centered bipolar Tone Tilt row (-6..+6 dB, 0.0 dB = neutral center with zero orange fill).
 * Uses 48 dp row height for comfortable touch targets while keeping compact visual track geometry.
 */
@Composable
private fun SimpleTiltSliderRow(
    label: String,
    valueDb: Double,
    tag: String,
    enabled: Boolean,
    onSlide: (Double) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val onSlideNow = rememberUpdatedState(onSlide)
    val enabledNow = rememberUpdatedState(enabled)
    val quantize: (Double) -> Double = { raw ->
        ((raw / ToneTilt.STEP_DB).roundToInt() * ToneTilt.STEP_DB).coerceIn(ToneTilt.MIN_DB, ToneTilt.MAX_DB)
    }
    val stepTilt: (Int) -> Unit = { dir ->
        val next = quantize(valueDb + dir * ToneTilt.STEP_DB)
        if (next == valueDb) haptics.reject() else { haptics.tap(); onSlide(next) }
    }
    val formatted = formatSignedDb(valueDb)
    val frac = (valueDb / ToneTilt.MAX_DB).toFloat().coerceIn(-1f, 1f)

    Row(
        Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = Type.small,
            color = c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(56.dp),
        )
        ParamStepButton(
            icon = MaterialIcons.Rounded.Remove,
            description = stringResource(R.string.tune_step_decrease, label),
            enabled = enabled && valueDb > ToneTilt.MIN_DB + 1e-6,
            tag = "${tag}_minus",
            width = 36.dp,
            verticalPad = 6.dp,
            iconSize = 16.dp,
            onClick = { stepTilt(-1) },
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .holdsPager(pagerLock)
                .pointerInput(tag) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!enabledNow.value) return@awaitEachGesture
                        down.consume()
                        fun xToDb(x: Float): Double {
                            val pad = 10.dp.toPx()
                            val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                            val t = ((x - pad) / usable).coerceIn(0f, 1f)
                            val raw = ToneTilt.MIN_DB + t * (ToneTilt.MAX_DB - ToneTilt.MIN_DB)
                            return quantize(raw)
                        }
                        var last = xToDb(down.position.x)
                        haptics.grab()
                        onSlideNow.value(last)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            ch.consume()
                            val next = xToDb(ch.position.x)
                            if (next != last) {
                                last = next
                                if (abs(next) < 0.05) haptics.segTap() else haptics.tap()
                                onSlideNow.value(next)
                            }
                        }
                    }
                }
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                val trackH = 8.dp.toPx()
                val cy = size.height / 2f
                val pad = 10.dp.toPx()
                val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
                val centerX = pad + trackW / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)

                // Recessed track
                drawRoundRect(
                    color = c.track,
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = corner,
                )
                // Center 0 dB tick
                drawLine(
                    color = c.textMute.copy(alpha = 0.7f),
                    start = Offset(centerX, cy - trackH * 0.9f),
                    end = Offset(centerX, cy + trackH * 0.9f),
                    strokeWidth = 1.5.dp.toPx(),
                )
                // Bipolar accent fill growing from center (zero width at 0.0 dB)
                val fillW = abs(frac) * (trackW / 2f)
                if (fillW > 0.5f) {
                    val left = if (frac >= 0f) centerX else centerX - fillW
                    drawRoundRect(
                        color = c.accent,
                        topLeft = Offset(left, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner,
                    )
                }
                // Crisp thumb pill
                val thumbX = centerX + frac * (trackW / 2f)
                val thumbR = 8.dp.toPx()
                drawCircle(
                    color = if (abs(frac) > 0.01f) c.accent else c.fill,
                    radius = thumbR,
                    center = Offset(thumbX, cy),
                )
                drawCircle(
                    color = c.surface,
                    radius = thumbR * 0.42f,
                    center = Offset(thumbX, cy),
                )
            }
        }
        ParamStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_step_increase, label),
            enabled = enabled && valueDb < ToneTilt.MAX_DB - 1e-6,
            tag = "${tag}_plus",
            width = 36.dp,
            verticalPad = 6.dp,
            iconSize = 16.dp,
            onClick = { stepTilt(+1) },
        )
        Text(
            text = "$formatted dB",
            style = Type.small,
            color = if (abs(valueDb) >= 0.05) c.accent else c.textDim,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(46.dp),
        )
    }
}
