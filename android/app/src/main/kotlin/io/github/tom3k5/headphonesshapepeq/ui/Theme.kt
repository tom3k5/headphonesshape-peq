package io.github.tom3k5.headphonesshapepeq.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.shadow.DropShadowPainter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.shadow.ShadowContext
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Clean-slate InnoVibe + Material 3 color tokens matching the approved OPRA prototype 1:1.
 */
@Immutable
data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val track: Color,
    val fill: Color,
    val text: Color,
    val textDim: Color,
    val textMute: Color,
    val grid: Color,
    val accent: Color,
    val onAccent: Color,
    val ok: Color,
    val sunken: Color,
    val shadow: Color,
    val shadowAlpha: Float,
)

val DarkPalette = Palette(
    bg = Color(0xFF0C0A09),
    surface = Color(0xFF161210),
    surface2 = Color(0xFF221C18),
    track = Color(0xFF2D251F),
    fill = Color(0xFFE6DFD7),
    text = Color(0xFFFAFAF9),
    textDim = Color(0xFFBDB4AB),
    textMute = Color(0xFF948A80),
    grid = Color(0xFF2B231E),
    accent = Color(0xFFFF8A1F),
    onAccent = Color(0xFF1A0E00),
    ok = Color(0xFF34D399),
    sunken = Color(0xFF070605),
    shadow = Color(0xFF000000),
    shadowAlpha = 1f,
)

val LightPalette = Palette(
    bg = Color(0xFFF6F2EC),
    surface = Color(0xFFFFFDF9),
    surface2 = Color(0xFFEDE6DD),
    track = Color(0xFFE4DDD3),
    fill = Color(0xFF2B231E),
    text = Color(0xFF14110F),
    textDim = Color(0xFF6B6259),
    textMute = Color(0xFF948A80),
    grid = Color(0xFFE7E0D7),
    accent = Color(0xFFFF8A1F),
    onAccent = Color(0xFF1A0E00),
    ok = Color(0xFF059669),
    sunken = Color(0xFFEAE3DA),
    shadow = Color(0xFF1A1410),
    shadowAlpha = 0.24f,
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val pal: Palette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

enum class Lift { CARD, RAISED, HERO }

private fun liftShadow(level: Lift, p: Palette): Shadow {
    val (r, y, a) = when (level) {
        Lift.CARD -> Triple(8f, 2f, 0.34f)
        Lift.RAISED -> Triple(5f, 2f, 0.45f)
        Lift.HERO -> Triple(12f, 4f, 0.48f)
    }
    return Shadow(radius = r.dp, color = p.shadow, offset = DpOffset(0.dp, y.dp), alpha = a * p.shadowAlpha)
}

@Composable
fun Modifier.lift(shape: Shape, level: Lift = Lift.CARD): Modifier = dropShadow(shape, liftShadow(level, pal))

@Composable
fun rememberLiftAnyHeight(shape: Shape, level: Lift = Lift.CARD): DrawScope.() -> Unit {
    val shadow = liftShadow(level, pal)
    val context = LocalGraphicsContext.current.shadowContext
    val painter = remember(context, shape, shadow) { context.createDropShadowPainter(shape, shadow) }
    return remember(painter, shape, shadow) { { drawLiftAnyHeight(painter, shape, shadow) } }
}

private fun DrawScope.drawLiftAnyHeight(painter: DropShadowPainter, shape: Shape, shadow: Shadow) {
    val w = size.width
    val h = size.height
    val corner = (shape.createOutline(size, layoutDirection, this) as? Outline.Rounded)?.roundRect?.let {
        maxOf(it.topLeftCornerRadius.y, it.topRightCornerRadius.y, it.bottomLeftCornerRadius.y, it.bottomRightCornerRadius.y)
    }
    val end = if (corner == null) 0f else ceil(corner + 2f * shadow.radius.toPx() + abs(shadow.offset.y.toPx()) + 2.dp.toPx())
    val ref = 2f * end + ceil(8.dp.toPx())
    if (corner == null || h <= ref) {
        with(painter) { draw(size) }
        return
    }
    val refSize = Size(w, ref)
    val far = 4f * end
    clipRect(-far, -far, w + far, end) { with(painter) { draw(refSize) } }
    clipRect(-far, end, w + far, h - end) {
        withTransform({
            translate(0f, end)
            scale(1f, (h - 2f * end) / (ref - 2f * end), Offset.Zero)
            translate(0f, -end)
        }) { with(painter) { draw(refSize) } }
    }
    clipRect(-far, h - end, w + far, h + far) { translate(0f, h - ref) { with(painter) { draw(refSize) } } }
}

@Composable
fun Modifier.sink(shape: Shape, strength: Float = 0.7f): Modifier {
    val p = pal
    return innerShadow(shape, Shadow(radius = 4.dp, color = p.shadow, offset = DpOffset(0.dp, 2.dp), alpha = 0.45f * strength * p.shadowAlpha))
}

class ShadowSteps internal constructor(private val context: ShadowContext, private val shape: Shape, private val color: Color) {
    private val painters = HashMap<Int, DropShadowPainter>()
    fun painter(radiusDp: Float): DropShadowPainter {
        val step = (radiusDp / 0.5f).roundToInt().coerceAtLeast(0)
        return painters.getOrPut(step) { context.createDropShadowPainter(shape, Shadow(radius = (step * 0.5f).dp, color = color)) }
    }
}

@Composable
fun rememberShadowSteps(shape: Shape, color: Color): ShadowSteps {
    val context = LocalGraphicsContext.current.shadowContext
    return remember(context, shape, color) { ShadowSteps(context, shape, color) }
}

fun Modifier.steppedShadow(steps: ShadowSteps, radiusDp: () -> Float, offsetYDp: () -> Float, alpha: () -> Float): Modifier = drawBehind {
    val a = alpha().coerceAtMost(1f)
    if (a <= 0f) return@drawBehind
    val painter = steps.painter(radiusDp())
    translate(top = offsetYDp().dp.toPx()) { with(painter) { draw(size, alpha = a) } }
}

@Composable
private fun ReleaseShadowsWhenHidden() {
    val shadows = LocalGraphicsContext.current.shadowContext
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { shadows.clearCache() }
}

@OptIn(ExperimentalTextApi::class)
val Display = FontFamily(
    Font(DeviceFontFamilyName("google-sans"), FontWeight.Normal),
    Font(DeviceFontFamilyName("google-sans"), FontWeight.Medium),
    Font(DeviceFontFamilyName("google-sans"), FontWeight.SemiBold),
    Font(DeviceFontFamilyName("google-sans"), FontWeight.Bold),
)

val TEXT_DIRECTION = TextDirection.ContentOrLtr

object Type {
    private fun s(size: Int, w: FontWeight, ls: TextUnit = 0.em) =
        TextStyle(fontFamily = Display, fontSize = size.sp, fontWeight = w, letterSpacing = ls, fontFeatureSettings = "tnum", textDirection = TEXT_DIRECTION)

    val screenTitle = s(34, FontWeight.Bold, (-0.01).em)
    val profileTitle = s(24, FontWeight.Bold, (-0.01).em)
    val tabTitle = s(20, FontWeight.Bold, (-0.01).em).copy(lineHeight = 23.sp)
    val value = s(17, FontWeight.SemiBold, 0.01.em)
    val paramLabel = s(10, FontWeight.SemiBold, 0.06.em)
    val chip = s(18, FontWeight.SemiBold)
    val rowName = s(16, FontWeight.Bold, (-0.01).em)
    val button = s(14, FontWeight.Bold, 0.03.em)
    val segment = s(12, FontWeight.SemiBold, 0.04.em)
    val label = s(12, FontWeight.SemiBold, 0.05.em)
    val sub = s(11, FontWeight.Medium, 0.04.em)
    val small = s(10, FontWeight.SemiBold, 0.05.em)
    val graph = s(10, FontWeight.Medium)
    val node = s(11, FontWeight.Bold)
    val notice = s(13, FontWeight.Medium).copy(lineHeight = 18.sp, lineBreak = LineBreak.Heading)
}

private fun typography(): Typography {
    val t = Typography()
    fun TextStyle.f() = copy(fontFamily = Display, textDirection = TEXT_DIRECTION)
    return Typography(
        displayLarge = t.displayLarge.f(), displayMedium = t.displayMedium.f(), displaySmall = t.displaySmall.f(),
        headlineLarge = t.headlineLarge.f(), headlineMedium = t.headlineMedium.f(), headlineSmall = t.headlineSmall.f(),
        titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), titleSmall = t.titleSmall.f(),
        bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
        labelLarge = t.labelLarge.f(), labelMedium = t.labelMedium.f(), labelSmall = t.labelSmall.f(),
    )
}

private fun scheme(p: Palette, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = p.text, onPrimary = p.bg,
        primaryContainer = p.surface2, onPrimaryContainer = p.text,
        secondary = p.textDim, onSecondary = p.bg,
        secondaryContainer = p.surface2, onSecondaryContainer = p.text,
        tertiary = p.textDim, onTertiary = p.bg,
        background = p.bg, onBackground = p.text,
        surface = p.bg, onSurface = p.text,
        surfaceVariant = p.surface2, onSurfaceVariant = p.textDim,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = p.sunken, surfaceContainerLow = p.surface,
        surfaceContainer = p.surface, surfaceContainerHigh = p.surface2,
        surfaceContainerHighest = p.track,
        inverseSurface = p.text, inverseOnSurface = p.bg, inversePrimary = p.accent,
        outline = p.textMute, outlineVariant = p.track,
    )
} else {
    lightColorScheme(
        primary = p.text, onPrimary = p.surface,
        primaryContainer = p.surface2, onPrimaryContainer = p.text,
        secondary = p.textDim, onSecondary = p.surface,
        secondaryContainer = p.surface2, onSecondaryContainer = p.text,
        tertiary = p.textDim, onTertiary = p.surface,
        background = p.bg, onBackground = p.text,
        surface = p.bg, onSurface = p.text,
        surfaceVariant = p.surface2, onSurfaceVariant = p.textDim,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = p.surface, surfaceContainerLow = p.surface,
        surfaceContainer = p.surface, surfaceContainerHigh = p.surface2,
        surfaceContainerHighest = p.track,
        inverseSurface = p.text, inverseOnSurface = p.bg, inversePrimary = p.accent,
        outline = p.textMute, outlineVariant = p.track,
    )
}

private val TYPOGRAPHY = typography()

@Composable
fun HeadphonesShapeTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    ReleaseShadowsWhenHidden()
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme(p, dark), typography = TYPOGRAPHY, content = content)
    }
}

const val DESIGN_WIDTH_DP = 411f
const val MAX_FONT_SCALE = 1.15f

fun fitDensity(screen: Density, widthPx: Int): Density = Density(
    density = if (widthPx > 0) minOf(screen.density, widthPx / DESIGN_WIDTH_DP) else screen.density,
    fontScale = minOf(screen.fontScale, MAX_FONT_SCALE),
)

val Tabular = TextStyle(fontFeatureSettings = "tnum", textDirection = TEXT_DIRECTION)

/** Clean-slate spacing tokens matching the approved M3 prototype. */
object Grid {
    val SIDE = 16.dp
    val GAP = 8.dp
    val ROW = 46.dp
    val INSET = 3.dp
    val TEXT = 14.dp
    val GROUP = 12.dp
    val SEGMENT_H = 38.dp
    val ACTION_H = 46.dp
    val BAR_H = 50.dp
    val BAR_EDGE = 8.dp
}

object Radii {
    val L = 18.dp
    val M = 14.dp
    val S = 10.dp
}
