package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_loading
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.TimeSource

/** Rectangle and Rounded are blocks, Circle an avatar, TextLines a paragraph of [Shimmer]'s `lineCount` lines. */
enum class ShimmerShape { Rectangle, Rounded, Circle, TextLines }

/** The way a [ShimmerEffect.Sweep] travels. */
enum class ShimmerDirection { LeftToRight, RightToLeft, TopToBottom, BottomToTop }

/**
 * Color overrides for a shimmer. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property baseColor The placeholder's color.
 * @property highlightColor The highlight's color.
 */
@Immutable
data class ShimmerColors(
    val baseColor: Color = Color.Unspecified,
    val highlightColor: Color = Color.Unspecified,
)

/** Default values for shimmers. */
object ShimmerDefaults {
    /** [ShimmerColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(baseColor: Color = Color.Unspecified, highlightColor: Color = Color.Unspecified): ShimmerColors = ShimmerColors(baseColor, highlightColor)

    /** The shape `Modifier.shimmer` gives a placeholder unless told otherwise: a line of text's rounded ends. */
    val shape: Shape = RoundedCornerShape(6.dp)
}

/**
 * How a placeholder shimmers. The presets are [Sweep], [Pulse] and [None] (reduced motion); `AppTheme(shimmerEffect = …)`
 * sets the app's default. A custom effect supplies only [brush] (and [cycleMillis] to change its pace).
 */
@Stable
interface ShimmerEffect {
    /** One cycle of the shared animation, in milliseconds; 0 for an effect that doesn't move (no animation runs). */
    val cycleMillis: Int get() = DEFAULT_DURATION_MILLIS

    /** The fill of a placeholder of [size] at [progress] (0..1 through one cycle). [base] and [highlight] are the theme's. */
    fun brush(
        progress: Float,
        size: Size,
        base: Color,
        highlight: Color,
    ): Brush

    /**
     * A band that sweeps across each placeholder. [colors] are the band's (a rainbow is a list of colors); empty means
     * the theme's highlight. [delayMillis] is a pause between sweeps; [highlightWidth] is the band's width in % of the
     * placeholder, [angle] its tilt in degrees.
     *
     * @property durationMillis how long one sweep takes.
     * @property easing the band's pace through a sweep.
     * @property direction where the band starts and ends.
     */
    @Immutable
    data class Sweep(
        val colors: List<Color> = emptyList(),
        val durationMillis: Int = DEFAULT_DURATION_MILLIS,
        val delayMillis: Int = 0,
        val easing: Easing = LinearEasing,
        val direction: ShimmerDirection = ShimmerDirection.LeftToRight,
        val angle: Float = DEFAULT_ANGLE,
        val highlightWidth: Int = DEFAULT_HIGHLIGHT_WIDTH,
    ) : ShimmerEffect {
        override val cycleMillis: Int get() = durationMillis.coerceAtLeast(MIN_DURATION_MILLIS) + delayMillis.coerceAtLeast(0)

        override fun brush(
            progress: Float,
            size: Size,
            base: Color,
            highlight: Color,
        ): Brush {
            val band = shimmerBand(progress, size, this) ?: return SolidColor(base)
            return Brush.linearGradient(listOf(base) + colors.ifEmpty { listOf(highlight) } + base, band.first, band.second)
        }
    }

    /**
     * The whole placeholder fades between the base color and [color] (the theme's highlight when unspecified) and back.
     *
     * @property durationMillis how long one fade there and back takes.
     * @property easing the fade's pace.
     */
    @Immutable
    data class Pulse(
        val color: Color = Color.Unspecified,
        val durationMillis: Int = DEFAULT_DURATION_MILLIS,
        val easing: Easing = FastOutSlowInEasing,
    ) : ShimmerEffect {
        override val cycleMillis: Int get() = durationMillis.coerceAtLeast(MIN_DURATION_MILLIS)

        override fun brush(
            progress: Float,
            size: Size,
            base: Color,
            highlight: Color,
        ): Brush {
            // There and back in one cycle.
            val fraction = easing.transform(1f - abs(2 * progress - 1f))
            return SolidColor(lerp(base, color.takeOrElse { highlight }, fraction))
        }
    }

    /** The base color, still: for reduced motion. */
    data object None : ShimmerEffect {
        override val cycleMillis: Int get() = 0

        override fun brush(
            progress: Float,
            size: Size,
            base: Color,
            highlight: Color,
        ): Brush = SolidColor(base)
    }
}

private const val DEFAULT_DURATION_MILLIS = 1400
private const val DEFAULT_ANGLE = 20f
private const val DEFAULT_HIGHLIGHT_WIDTH = 40
private const val PERCENT = 100f
private const val HALF_TURN_DEGREES = 180f
private const val MIN_DURATION_MILLIS = 1

/**
 * The band's gradient start and end for [progress] (0..1 over one sweep plus the pause), or null while the band rests
 * off the placeholder during the pause. The band enters and leaves fully outside the placeholder.
 */
internal fun shimmerBand(
    progress: Float,
    size: Size,
    sweep: ShimmerEffect.Sweep,
): Pair<Offset, Offset>? {
    val duration = sweep.durationMillis.coerceAtLeast(MIN_DURATION_MILLIS)
    val linear = progress * (duration + sweep.delayMillis.coerceAtLeast(0)) / duration
    if (linear > 1f) return null
    val travel = sweep.easing.transform(linear)
    val vertical = sweep.direction == ShimmerDirection.TopToBottom || sweep.direction == ShimmerDirection.BottomToTop
    val reverse = sweep.direction == ShimmerDirection.RightToLeft || sweep.direction == ShimmerDirection.BottomToTop
    val extent = if (vertical) size.height else size.width
    val band = extent * sweep.highlightWidth / PERCENT
    val along = -band / 2 + (if (reverse) 1f - travel else travel) * (extent + band)
    val radians = sweep.angle * PI.toFloat() / HALF_TURN_DEGREES
    val axis = if (vertical) Offset(-sin(radians), cos(radians)) else Offset(cos(radians), sin(radians))
    val center = if (vertical) Offset(size.width / 2, along) else Offset(along, size.height / 2)
    return (center - axis * (band / 2)) to (center + axis * (band / 2))
}

/**
 * One running shimmer: an effect, its colors and one animation clock, shared by every placeholder drawn with it
 * (`Modifier.shimmer(shimmer)`), so a whole skeleton moves as one. Made by [rememberShimmer].
 */
@Stable
class ShimmerState internal constructor(
    private val effect: ShimmerEffect,
    private val base: Color,
    private val highlight: Color,
    private val progress: State<Float>,
) {
    /** The fill for a placeholder of [size] now; read while drawing, so only the drawing follows the animation. */
    internal fun brush(size: Size): Brush = effect.brush(progress.value, size, base, highlight)
}

/** The moment every shimmer counts from. */
private val shimmerOrigin = TimeSource.Monotonic.markNow()

/**
 * A cycle of [cycleMillis] that repeats, joined where a shimmer that has run for [elapsed] is now. So all shimmers of one
 * pace move together, and one that comes back onto the screen goes on instead of starting over.
 */
internal fun shimmerCycle(cycleMillis: Int, elapsed: Duration): InfiniteRepeatableSpec<Float> = infiniteRepeatable(
    animation = tween(cycleMillis, easing = LinearEasing),
    initialStartOffset = StartOffset((elapsed.inWholeMilliseconds % cycleMillis).toInt(), StartOffsetType.FastForward),
)

/**
 * Starts one shimmer for a skeleton: [effect] (the theme's by default, `AppTheme.shimmerEffect`) in [colors] (the
 * theme's roles by default). An effect that doesn't move runs no animation.
 */
@Composable
fun rememberShimmer(effect: ShimmerEffect = AppTheme.shimmerEffect, colors: ShimmerColors = ShimmerDefaults.colors()): ShimmerState {
    val base = colors.baseColor.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHigh }
    val highlight = colors.highlightColor.takeOrElse { MaterialTheme.colorScheme.surfaceBright }
    val cycle = effect.cycleMillis
    val progress = if (cycle > 0) {
        rememberInfiniteTransition().animateFloat(0f, 1f, remember(cycle) { shimmerCycle(cycle, shimmerOrigin.elapsedNow()) })
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    return remember(effect, base, highlight, progress) { ShimmerState(effect, base, highlight, progress) }
}

/**
 * Turns this element into a placeholder while [shimmer] is not null: it keeps its size and place in the layout, but
 * draws the shimmer in [shape] instead of its content and is hidden from screen readers (the skeleton's container says
 * "Loading" once). With a null [shimmer] it is the element as usual, so one composable draws both the row and its
 * skeleton.
 */
fun Modifier.shimmer(shimmer: ShimmerState?, shape: Shape = ShimmerDefaults.shape): Modifier = if (shimmer == null) {
    this
} else {
    clearAndSetSemantics {}
        .clip(shape)
        .drawWithContent { drawRect(shimmer.brush(size)) }
}

/**
 * Draws [layout]'s lines as shimmer lines instead of the text: one per line, as wide as the line's text and as tall as
 * its glyphs (without the line's leading), so a text with sample words is the skeleton of the real one.
 */
internal fun DrawScope.drawShimmerLines(layout: TextLayoutResult, shimmer: ShimmerState) {
    val brush = shimmer.brush(size)
    val radius = CornerRadius(ShimmerLineCorner.toPx())
    for (line in 0 until layout.lineCount) {
        val top = layout.getLineTop(line)
        val inset = (layout.getLineBottom(line) - top) * LINE_LEADING
        val left = layout.getLineLeft(line)
        drawRoundRect(brush, Offset(left, top + inset), Size(layout.getLineRight(line) - left, layout.getLineBottom(line) - top - 2 * inset), radius)
    }
}

/** The share of a line's height above and below its glyphs that a shimmer line leaves out. */
private const val LINE_LEADING = 0.2f
private val ShimmerLineCorner = 6.dp
private val ShimmerLineHeight = 12.dp
private val ShimmerLineShape = RoundedCornerShape(ShimmerLineCorner)
private val ShimmerLineGap = 8.dp
private val DefaultHeight = 120.dp
private val DefaultCornerShape = RoundedCornerShape(12.dp)

/**
 * A placeholder while content loads; [shape] matches what's coming (a block, an avatar or lines of text). Width comes
 * from [modifier] (it fills the width by default). It shimmers with [effect] (the theme's by default; `None` for
 * reduced motion) in [colors]. Screen readers hear "Loading". To turn a real layout into its own skeleton, use
 * `Modifier.shimmer` instead.
 */
@Composable
fun Shimmer(
    modifier: Modifier = Modifier,
    shape: ShimmerShape = ShimmerShape.Rounded,
    height: Dp = Dp.Unspecified,
    cornerShape: Shape? = null,
    lineCount: Int = 3,
    lastLineWidth: Float = 0.6f,
    effect: ShimmerEffect = AppTheme.shimmerEffect,
    colors: ShimmerColors = ShimmerDefaults.colors(),
) {
    val shimmer = rememberShimmer(effect, colors)
    val loading = stringResource(Res.string.cd_loading)
    val busy = modifier.semantics { contentDescription = loading }
    val blockHeight = height.takeOrElse { DefaultHeight }
    when (shape) {
        ShimmerShape.TextLines -> Column(busy.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ShimmerLineGap)) {
            val lines = lineCount.coerceAtLeast(1)
            repeat(lines) { index ->
                val width = if (index == lines - 1 && lines > 1) lastLineWidth.coerceIn(0f, 1f) else 1f
                Box(Modifier.fillMaxWidth(width).height(ShimmerLineHeight).shimmer(shimmer, ShimmerLineShape))
            }
        }

        // The smaller of the width and height, like the playground: a square inside the given bounds.
        ShimmerShape.Circle -> Box(busy.height(blockHeight)) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true).shimmer(shimmer, CircleShape))
        }

        ShimmerShape.Rectangle, ShimmerShape.Rounded -> Box(
            busy.fillMaxWidth().height(blockHeight).shimmer(shimmer, if (shape == ShimmerShape.Rectangle) RectangleShape else cornerShape ?: DefaultCornerShape),
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ShimmerShapesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Shimmer(Modifier.width(280.dp), shape = ShimmerShape.Rectangle, height = 80.dp)
        Shimmer(Modifier.width(280.dp), height = 80.dp)
        Shimmer(shape = ShimmerShape.Circle, height = 56.dp)
        Shimmer(Modifier.width(280.dp), shape = ShimmerShape.TextLines)
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ShimmerStaticPreview() {
    // Not animated: what reduced motion shows, and what a static preview renders anyway.
    Shimmer(Modifier.padding(Spacing.L).width(280.dp), shape = ShimmerShape.TextLines, lineCount = 5, effect = ShimmerEffect.None)
}