package io.github.tom3k5.headphonesshapepeq.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.kit.Haptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ChoiceSheet
import io.github.tom3k5.headphonesshapepeq.usb.AttachOpen
import kotlin.math.ceil

private val SETTING_ROW_H = 54.dp

@Composable
internal fun rememberOptionWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val words = listOf(
        R.string.switch_off,
        R.string.switch_on,
        R.string.haptics_low,
        R.string.haptics_medium,
        R.string.haptics_high,
    ).map { stringResource(it) }
    return remember(words, density, measurer) {
        val px = words.maxOf { measurer.measure(it, style = Type.segment, maxLines = 1, softWrap = false).size.width }
        Dp(ceil(with(density) { px.toDp() }.value)) + 16.dp
    }
}

internal fun wellWidth(optionW: Dp, options: Int): Dp = optionW * options + Grid.INSET * 2

@Composable
private fun AppSettingRow(label: String, controlWidth: Dp, modifier: Modifier, control: @Composable () -> Unit) {
    val c = pal
    Row(
        modifier.fillMaxWidth().height(SETTING_ROW_H).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Type.small, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.width(controlWidth).height(Grid.SEGMENT_H)) { control() }
    }
}

@Composable
fun UsbAttachRow(optionW: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(AttachOpen.isOn(context)) }
    AppSettingRow(
        label = stringResource(R.string.usb_attach_label),
        controlWidth = wellWidth(optionW, 2),
        modifier = modifier.testTag("usb_attach"),
    ) {
        ProtoSegmentedControl(
            labels = listOf(stringResource(R.string.switch_off), stringResource(R.string.switch_on)),
            selectedIndex = if (on) 1 else 0,
            onSelect = { i ->
                AttachOpen.set(context, i == 1)
                on = AttachOpen.isOn(context)
            },
            accentActive = true,
            tagPrefix = "usb_attach",
        )
    }
}

@Composable
fun HapticsRow(optionW: Dp, modifier: Modifier = Modifier) {
    val c = pal
    val haptics = LocalHaptics.current
    var level by remember { mutableIntStateOf(haptics.level) }
    var choosing by remember { mutableStateOf(false) }
    val names = listOf(
        stringResource(R.string.switch_off),
        stringResource(R.string.haptics_low),
        stringResource(R.string.haptics_medium),
        stringResource(R.string.haptics_high),
    )
    val shown = names.getOrElse(level) { "--" }
    val wellW = wellWidth(optionW, 2)
    val menuWidth = if (booleanResource(R.bool.translate_core_text)) with(LocalDensity.current) {
        val text = (optionW - Grid.INSET * 2).roundToPx()
        maxOf(wellW, (text + 24.dp.roundToPx() + MaterialIcons.Outlined.ExpandMore.defaultWidth.roundToPx()).toDp())
    } else wellW

    AppSettingRow(
        label = stringResource(R.string.haptics_label),
        controlWidth = menuWidth,
        modifier = modifier.testTag("haptics"),
    ) {
        val shape = RoundedCornerShape(Radii.S)
        Row(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(c.surface2)
                .border(1.dp, c.grid, shape)
                .clickable { haptics.tap(); choosing = true }
                .padding(horizontal = 10.dp)
                .testTag("haptics_choice"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(shown, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(MaterialIcons.Outlined.ExpandMore, contentDescription = null, tint = c.textDim)
        }
    }
    if (choosing) {
        ChoiceSheet(
            title = stringResource(R.string.haptics_label),
            options = names,
            current = level,
            onPick = { i ->
                haptics.level = i
                level = haptics.level
                if (i != Haptics.OFF) haptics.segTap()
            },
            onDone = { choosing = false },
        )
    }
}
