package io.github.tom3k5.headphonesshapepeq.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.model.Page
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.pal

/** Material 3 canonical width breakpoints: Compact (<600 dp), Medium (600–839 dp), Expanded (>=840 dp). */
enum class WindowClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/** Responsive layout metrics derived from Material 3 Canonical Layouts (Supporting Pane, Feed, List-Detail). */
@Immutable
data class AdaptiveMetrics(
    val windowClass: WindowClass = WindowClass.COMPACT,
    val maxWidth: Dp = 412.dp,
    val maxHeight: Dp = 892.dp,
) {
    val isTwoPane: Boolean get() = windowClass != WindowClass.COMPACT
    val isCompactHeight: Boolean get() = maxHeight < 560.dp && isTwoPane
    val useNavigationRail: Boolean get() = isTwoPane
    val useSideSheet: Boolean get() = isTwoPane

    val outerMargin: Dp
        get() = when (windowClass) {
            WindowClass.COMPACT -> Grid.SIDE
            WindowClass.MEDIUM -> 20.dp
            WindowClass.EXPANDED -> 24.dp
        }

    val paneGap: Dp
        get() = when (windowClass) {
            WindowClass.COMPACT -> Grid.GAP
            WindowClass.MEDIUM -> 18.dp
            WindowClass.EXPANDED -> 24.dp
        }

    /** Canonical M3 Supporting Pane / List pane width (340 dp on Medium, 360 dp on Expanded). */
    val supportingPaneWidth: Dp
        get() = when (windowClass) {
            WindowClass.COMPACT -> maxWidth
            WindowClass.MEDIUM -> 340.dp
            WindowClass.EXPANDED -> 360.dp
        }

    val listPaneWidth: Dp
        get() = when (windowClass) {
            WindowClass.COMPACT -> maxWidth
            WindowClass.MEDIUM -> 320.dp
            WindowClass.EXPANDED -> 360.dp
        }

    val sideSheetWidth: Dp
        get() = minOf(392.dp, maxWidth * 0.52f)
}

val LocalAdaptiveMetrics = staticCompositionLocalOf { AdaptiveMetrics() }

fun classifyWindow(width: Dp): WindowClass = when {
    width >= 840.dp -> WindowClass.EXPANDED
    width >= 600.dp -> WindowClass.MEDIUM
    else -> WindowClass.COMPACT
}

@Composable
fun ProvideAdaptiveMetrics(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(AdaptiveMetrics) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val metrics = remember(maxWidth, maxHeight) {
            AdaptiveMetrics(
                windowClass = classifyWindow(maxWidth),
                maxWidth = maxWidth,
                maxHeight = maxHeight,
            )
        }
        CompositionLocalProvider(LocalAdaptiveMetrics provides metrics) {
            content(metrics)
        }
    }
}

/** Material 3 Navigation Rail for Medium and Expanded window size classes (replaces bottom PageBar). */
@Composable
fun AdaptiveNavigationRail(
    pages: List<Int>,
    current: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = pal
    val haptics = LocalHaptics.current
    Column(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight()
            .background(c.surface)
            .alpha(if (enabled) 1f else 0.38f)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 14.dp, horizontal = 8.dp)
            .testTag("nav_rail"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        pages.forEach { page ->
            val isSelected = page == current
            val label = when (page) {
                Page.DAC -> stringResource(R.string.page_dac)
                Page.TUNE -> stringResource(R.string.page_eq)
                else -> stringResource(R.string.page_library)
            }
            val desc = when (page) {
                Page.DAC -> stringResource(R.string.page_description_dac)
                Page.TUNE -> stringResource(R.string.page_description_tune)
                else -> stringResource(R.string.page_description_library)
            }
            val icon = when (page) {
                Page.DAC -> MaterialIcons.Outlined.Tune
                Page.TUNE -> MaterialIcons.Outlined.GraphicEq
                else -> MaterialIcons.Outlined.LibraryMusic
            }
            val tag = when (page) {
                Page.DAC -> "rail_dac"
                Page.TUNE -> "rail_tune"
                else -> "rail_library"
            }
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(Radii.M))
                    .semantics {
                        contentDescription = desc
                        selected = isSelected
                    }
                    .clickable(enabled = enabled, role = Role.Tab) {
                        if (!isSelected) {
                            haptics.segTap()
                            onSelect(page)
                        }
                    }
                    .padding(vertical = 4.dp)
                    .testTag(tag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) c.accent else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) c.onAccent else c.textDim,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = label,
                    style = Type.small,
                    color = if (isSelected) c.text else c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

/**
 * Adaptive M3 sheet host:
 * - On Compact (<600 dp): content-hugging ModalBottomSheet (max ~88% height, no empty dead space).
 * - On Medium / Expanded (>=600 dp): Modal Side Sheet anchored to the trailing edge (392 dp max)
 *   over a light scrim so the primary focus pane (e.g., frequency response graph) remains visible live.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheetHost(
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    maxBottomFraction: Float = 0.88f,
    content: @Composable (requestClose: () -> Unit) -> Unit,
) {
    val metrics = LocalAdaptiveMetrics.current
    val c = pal
    if (!metrics.useSideSheet) {
        val scope = rememberCoroutineScope()
        val state = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = { dismissible || it != SheetValue.Hidden },
        )
        val requestClose: () -> Unit = {
            if (dismissible) {
                scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { if (dismissible) onDismiss() },
            sheetState = state,
            dragHandle = null,
            containerColor = c.surface,
            contentColor = c.text,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = metrics.maxHeight * maxBottomFraction)
                    .navigationBarsPadding()
                    .imePadding()
                    .semantics { testTagsAsResourceId = true },
            ) {
                content(requestClose)
            }
        }
    } else {
        val requestClose: () -> Unit = {
            if (dismissible) onDismiss()
        }
        Dialog(
            onDismissRequest = { if (dismissible) onDismiss() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = dismissible,
                dismissOnClickOutside = false,
            ),
        ) {
            val scrimColor = if (c.shadowAlpha > 0.5f) Color.Black.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.22f)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .semantics { testTagsAsResourceId = true },
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { if (dismissible) onDismiss() },
                )
                val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    val sideShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    Box(
                        Modifier
                            .width(metrics.sideSheetWidth)
                            .fillMaxHeight()
                            .clip(sideShape)
                            .background(c.surface)
                            .border(1.dp, c.track, sideShape)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .testTag("adaptive_side_sheet"),
                    ) {
                        content(requestClose)
                    }
                }
            }
        }
    }
}
