package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.cos
import kotlin.math.sin

/** Rectangle and Rounded are blocks, Circle an avatar, TextLines a paragraph of [Shimmer]'s `lineCount` lines. */
public enum class ShimmerShape { Rectangle, Rounded, Circle, TextLines }

/** ShimmerTemplate's skeleton of a list of rows, a card, a profile header or an article. */
public enum class ShimmerLayout { ListRow, Card, Profile, Article }

/** The way the highlight travels. */
public enum class ShimmerDirection { LeftToRight, RightToLeft, TopToBottom, BottomToTop }

/**
 * Color overrides for [Shimmer]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property baseColor The base color.
 * @property highlightColor The highlight color.
 */
@Immutable
public data class ShimmerColors(
    val baseColor: Color = Color.Unspecified,
    val highlightColor: Color = Color.Unspecified,
)

/** Default values for [Shimmer]. */
public object ShimmerDefaults {
    /** [ShimmerColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(baseColor: Color = Color.Unspecified, highlightColor: Color = Color.Unspecified): ShimmerColors = ShimmerColors(baseColor, highlightColor)
}

/** Everything that drives the moving highlight; Shimmer and ShimmerTemplate share it so a whole skeleton sweeps as one. */
internal data class ShimmerLook(
    val direction: ShimmerDirection,
    val angle: Float,
    val durationMillis: Int,
    val delayMillis: Int,
    val highlightWidth: Int,
    val animated: Boolean,
    val base: Color,
    val highlight: Color,
)

private const val PERCENT = 100f
private const val HALF_TURN_DEGREES = 180f
private const val MIN_DURATION_MILLIS = 1

/**
 * The highlight band's gradient start and end for [progress] (0..1 over one sweep plus the pause), or null while the
 * band rests off the component during the pause. The band enters and leaves fully outside the component.
 */
internal fun shimmerBand(
    progress: Float,
    size: Size,
    look: ShimmerLook,
): Pair<Offset, Offset>? {
    val duration = look.durationMillis.coerceAtLeast(MIN_DURATION_MILLIS)
    val travel = progress * (duration + look.delayMillis.coerceAtLeast(0)) / duration
    if (travel > 1f) return null
    val vertical = look.direction == ShimmerDirection.TopToBottom || look.direction == ShimmerDirection.BottomToTop
    val reverse = look.direction == ShimmerDirection.RightToLeft || look.direction == ShimmerDirection.BottomToTop
    val extent = if (vertical) size.height else size.width
    val band = extent * look.highlightWidth / PERCENT
    val along = -band / 2 + (if (reverse) 1f - travel else travel) * (extent + band)
    val radians = look.angle * PI.toFloat() / HALF_TURN_DEGREES
    val axis = if (vertical) Offset(-sin(radians), cos(radians)) else Offset(cos(radians), sin(radians))
    val center = if (vertical) Offset(size.width / 2, along) else Offset(along, size.height / 2)
    return (center - axis * (band / 2)) to (center + axis * (band / 2))
}

@Composable
internal fun shimmerLook(
    direction: ShimmerDirection,
    angle: Float,
    durationMillis: Int,
    delayMillis: Int,
    highlightWidth: Int,
    animated: Boolean,
    colors: ShimmerColors,
): ShimmerLook = ShimmerLook(
    direction,
    angle,
    durationMillis,
    delayMillis,
    highlightWidth,
    animated,
    colors.baseColor.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHigh },
    colors.highlightColor.takeOrElse { MaterialTheme.colorScheme.surfaceBright },
)

/** 0..1 over one sweep plus the pause, repeating; fixed at 0 when not animated. */
@Composable
internal fun shimmerProgress(look: ShimmerLook): State<Float> {
    if (!look.animated) return remember { mutableFloatStateOf(0f) }
    val cycle = look.durationMillis.coerceAtLeast(MIN_DURATION_MILLIS) + look.delayMillis.coerceAtLeast(0)
    return rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(cycle, easing = LinearEasing)))
}

/** A placeholder block in [look]'s base color with the highlight drawn at [progress] (read at draw time only). */
@Composable
internal fun ShimmerBlock(
    modifier: Modifier,
    look: ShimmerLook,
    progress: State<Float>,
    shape: Shape,
) {
    Box(
        modifier.clip(shape).drawBehind {
            drawRect(look.base)
            if (look.animated) {
                shimmerBand(progress.value, size, look)?.let { (start, end) ->
                    drawRect(Brush.linearGradient(listOf(look.base, look.highlight, look.base), start, end))
                }
            }
        },
    )
}

internal val ShimmerLineHeight = 12.dp
internal val ShimmerLineShape = RoundedCornerShape(6.dp)
private val ShimmerLineGap = 8.dp
private val DefaultHeight = 120.dp
private val DefaultCornerShape = RoundedCornerShape(12.dp)

/**
 * A placeholder with a moving highlight while content loads; [shape] matches what's coming (a block, an avatar or
 * lines of text). Width comes from [modifier] (it fills the width by default). Screen readers hear "Loading".
 * Set [animated] to false to respect reduced motion.
 */
@Composable
public fun Shimmer(
    modifier: Modifier = Modifier,
    shape: ShimmerShape = ShimmerShape.Rounded,
    height: Dp = Dp.Unspecified,
    cornerShape: Shape? = null,
    lineCount: Int = 3,
    lastLineWidth: Float = 0.6f,
    direction: ShimmerDirection = ShimmerDirection.LeftToRight,
    angle: Float = 20f,
    durationMillis: Int = 1400,
    delayMillis: Int = 0,
    highlightWidth: Int = 40,
    animated: Boolean = true,
    colors: ShimmerColors = ShimmerDefaults.colors(),
) {
    val look = shimmerLook(direction, angle, durationMillis, delayMillis, highlightWidth, animated, colors)
    val progress = shimmerProgress(look)
    val loading = stringResource(Res.string.cd_loading)
    val busy = modifier.semantics { contentDescription = loading }
    val blockHeight = height.takeOrElse { DefaultHeight }
    when (shape) {
        ShimmerShape.TextLines -> Column(busy.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ShimmerLineGap)) {
            val lines = lineCount.coerceAtLeast(1)
            repeat(lines) { index ->
                val width = if (index == lines - 1 && lines > 1) lastLineWidth.coerceIn(0f, 1f) else 1f
                ShimmerBlock(Modifier.fillMaxWidth(width).height(ShimmerLineHeight), look, progress, ShimmerLineShape)
            }
        }

        // The smaller of the width and height, like the playground: a square inside the given bounds.
        ShimmerShape.Circle -> Box(busy.height(blockHeight)) {
            ShimmerBlock(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), look, progress, CircleShape)
        }

        ShimmerShape.Rectangle, ShimmerShape.Rounded -> ShimmerBlock(
            busy.fillMaxWidth().height(blockHeight),
            look,
            progress,
            if (shape == ShimmerShape.Rectangle) RectangleShape else cornerShape ?: DefaultCornerShape,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ShimmerShapesPreview() {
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
private fun ShimmerStaticPreview() {
    // Not animated: what reduced motion shows, and what a static preview renders anyway.
    Shimmer(Modifier.padding(Spacing.L).width(280.dp), shape = ShimmerShape.TextLines, lineCount = 5, animated = false)
}