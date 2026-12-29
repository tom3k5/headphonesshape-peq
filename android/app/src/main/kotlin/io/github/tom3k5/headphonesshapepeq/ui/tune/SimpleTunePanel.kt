package io.github.tom3k5.headphonesshapepeq.ui.tune

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSlider
import io.github.tom3k5.headphonesshapepeq.ui.ProtoStepButton
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.pal
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean-slate Simple mode tuning panel:
 * 4 mood preset chips + 3 centered bipolar Tone Tilt sliders (Bass / Vocals / Air) + manual-edits banner.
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
    val dirty = abs(bassDb) >= 0.05 || abs(vocalsDb) >= 0.05 || abs(airDb) >= 0.05

    ProtoCard(
        modifier = modifier.testTag("tone_tilt_panel"),
        paddingHorizontal = 10.dp,
        paddingVertical = 4.dp,
        spacing = 0.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.tune_tone_title), style = Type.small, color = c.textDim, maxLines = 1)
            Box(
                Modifier
                    .clip(RoundedCornerShape(Radii.S))
                    .clickable(enabled = dirty && enabled, role = Role.Button) {
                        haptics.tap()
                        onChange(0.0, 0.0, 0.0)
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("tilt_reset"),
            ) {
                Text(
                    stringResource(R.string.tune_tone_reset),
                    style = Type.small,
                    color = if (dirty && enabled) c.accent else c.textMute,
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().testTag("mood_presets_row"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            ToneMood.entries.forEach { mood ->
                val active = mood.matches(bassDb, vocalsDb, airDb)
                val chipShape = RoundedCornerShape(Radii.S)
                val interaction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled,
                            role = Role.Button,
                        ) {
                            haptics.segTap()
                            onChange(mood.bassDb, mood.vocalsDb, mood.airDb)
                        }
                        .testTag("mood_${mood.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 32.dp)
                            .clip(chipShape)
                            .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface2)
                            .border(1.dp, if (active) c.accent else c.grid, chipShape)
                            .indication(interaction, LocalIndication.current)
                            .padding(horizontal = 4.dp),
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
        }

        TiltSliderRow(stringResource(R.string.tune_tone_bass), bassDb, "tilt_bass", enabled) { onChange(it, vocalsDb, airDb) }
        TiltSliderRow(stringResource(R.string.tune_tone_vocals), vocalsDb, "tilt_vocals", enabled) { onChange(bassDb, it, airDb) }
        TiltSliderRow(stringResource(R.string.tune_tone_air), airDb, "tilt_air", enabled) { onChange(bassDb, vocalsDb, it) }

        if (hasManualExpertEdits) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radii.S))
                    .background(c.surface2)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
                    .testTag("manual_edits_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.tune_manual_edits_banner),
                    style = Type.small,
                    color = c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (canRestoreOpra) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(enabled = enabled, role = Role.Button) {
                                haptics.tap()
                                onRestoreOpra()
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("restore_opra_button"),
                    ) {
                        Text(stringResource(R.string.tune_restore_opra), style = Type.small, color = c.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun TiltSliderRow(
    label: String,
    valueDb: Double,
    tag: String,
    enabled: Boolean,
    onSlide: (Double) -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val quantize: (Double) -> Double = { raw ->
        ((raw / ToneTilt.STEP_DB).roundToInt() * ToneTilt.STEP_DB).coerceIn(ToneTilt.MIN_DB, ToneTilt.MAX_DB)
    }
    val step: (Int) -> Unit = { dir ->
        val next = quantize(valueDb + dir * ToneTilt.STEP_DB)
        if (next == valueDb) haptics.reject() else { haptics.tap(); onSlide(next) }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Grid.ACTION_H),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(54.dp))
        ProtoStepButton(
            icon = MaterialIcons.Rounded.Remove,
            description = stringResource(R.string.tune_step_decrease, label),
            enabled = enabled && valueDb > ToneTilt.MIN_DB + 1e-6,
            onClick = { step(-1) },
            tag = "${tag}_minus",
        )
        ProtoSlider(
            fraction = (valueDb / ToneTilt.MAX_DB).toFloat().coerceIn(-1f, 1f),
            centered = true,
            enabled = enabled,
            onFractionChange = { f ->
                val next = quantize(f.toDouble() * ToneTilt.MAX_DB)
                if (next != valueDb) {
                    if (abs(next) < 0.05) haptics.segTap() else haptics.tap()
                    onSlide(next)
                }
            },
            modifier = Modifier.weight(1f),
            tag = tag,
        )
        ProtoStepButton(
            icon = MaterialIcons.Rounded.Add,
            description = stringResource(R.string.tune_step_increase, label),
            enabled = enabled && valueDb < ToneTilt.MAX_DB - 1e-6,
            onClick = { step(+1) },
            tag = "${tag}_plus",
        )
        Text(
            text = "${formatSignedDb(valueDb)} dB",
            style = Type.small,
            color = if (abs(valueDb) >= 0.05) c.accent else c.textDim,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(46.dp),
        )
    }
}
