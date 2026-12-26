package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlin.math.sqrt

/** The corner of the content the badge folds into. Start and End follow the layout direction. */
enum class Corner { TopStart, TopEnd, BottomStart, BottomEnd }

/** Triangle = a filled corner with the text along its diagonal, Ribbon = a band across the corner. */
enum class CornerBadgeStyle { Triangle, Ribbon }

/**
 * Color overrides for [CornerBadge]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class CornerBadgeColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [CornerBadge]. */
object CornerBadgeDefaults {
    /** [CornerBadgeColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): CornerBadgeColors = CornerBadgeColors(containerColor, contentColor)
}

private val DefaultSize = 72.dp
private val DefaultThickness = 24.dp
private const val DIAGONAL_DEGREES = 45f
private const val TRIANGLE_TEXT_INSET = 0.3f
private const val MAX_TEXT_SIZE = 1.3f
private const val TRIANGLE_TEXT_LENGTH = 1.2f
private val SQRT_2 = sqrt(2f)

private val Corner.top get() = this == Corner.TopStart || this == Corner.TopEnd
private val Corner.end get() = this == Corner.TopEnd || this == Corner.BottomEnd

private val Corner.alignment: Alignment
    get() = when (this) {
        Corner.TopStart -> Alignment.TopStart
        Corner.TopEnd -> Alignment.TopEnd
        Corner.BottomStart -> Alignment.BottomStart
        Corner.BottomEnd -> Alignment.BottomEnd
    }

/** The filled triangle of the corner: its two sides run along the content's edges. */
private fun triangle(corner: Corner) = GenericShape { size, direction ->
    val right = corner.end == (direction == LayoutDirection.Ltr)
    val (w, h) = size.width to size.height
    when {
        corner.top && right -> {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
        }

        corner.top -> {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(0f, h)
        }

        right -> {
            moveTo(w, 0f)
            lineTo(w, h)
            lineTo(0f, h)
        }

        else -> {
            moveTo(0f, 0f)
            lineTo(0f, h)
            lineTo(w, h)
        }
    }
    close()
}

/**
 * A label folded into a [corner] of [content] (a card or an image), like NEW or -20%: a filled triangle or a diagonal
 * ribbon, clipped to the content's bounds. [size] is the triangle's side, or the ribbon's distance from the corner. It covers
 * what is under it, so put it on a picture, not on text; in a [ContentCard] use the `media` slot, which also gives the badge
 * the card's rounded corner.
 */
@Composable
fun CornerBadge(
    text: String,
    modifier: Modifier = Modifier,
    corner: Corner = Corner.TopEnd,
    style: CornerBadgeStyle = CornerBadgeStyle.Triangle,
    size: Dp = Dp.Unspecified,
    thickness: Dp = Dp.Unspecified,
    colors: CornerBadgeColors = CornerBadgeDefaults.colors(),
    textStyle: TextStyle? = null,
    elevation: Dp = Dp.Unspecified,
    content: (@Composable () -> Unit)?,
) {
    val side = size.takeOrElse { DefaultSize }
    val shadow = elevation.takeOrElse { 0.dp }
    val container = colors.containerColor.takeOrElse { MaterialTheme.colorScheme.error }
    // The text runs along the diagonal that faces the content: down-right for top-right / bottom-left corners.
    val right = corner.end == (LocalLayoutDirection.current == LayoutDirection.Ltr)
    val rotation = if (corner.top == right) DIAGONAL_DEGREES else -DIAGONAL_DEGREES
    val label: @Composable (Modifier) -> Unit = { labelModifier ->
        // The corner doesn't grow, so its text can only grow a little.
        LimitedTextSize(MAX_TEXT_SIZE) {
            Text(
                text,
                modifier = labelModifier,
                color = colors.contentColor.takeOrElse { MaterialTheme.colorScheme.onError },
                style = textStyle ?: MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
    Box(modifier) {
        content?.invoke()
        Box(Modifier.matchParentSize().clipToBounds()) {
            if (style == CornerBadgeStyle.Ribbon) {
                Ribbon(
                    corner,
                    side / SQRT_2,
                    side * 2 + thickness.takeOrElse {
                        DefaultThickness
                    } * 2,
                    thickness.takeOrElse { DefaultThickness },
                    rotation,
                    shadow,
                    container,
                    label,
                )
            } else {
                val shape = triangle(corner)
                Box(Modifier.align(corner.alignment).size(side).shadow(shadow, shape).background(container, shape))
                // A box twice the inset wide, in the corner: its center is where the text's center goes.
                Box(Modifier.align(corner.alignment).size(side * TRIANGLE_TEXT_INSET * 2), contentAlignment = Alignment.Center) {
                    label(Modifier.wrapContentSize(unbounded = true).widthIn(max = side * TRIANGLE_TEXT_LENGTH).graphicsLayer { rotationZ = rotation }.shrinkToFit())
                }
            }
        }
    }
}

/** A band [length] × [thickness] whose center sits [offset] from the corner on both axes. */
@Composable
private fun BoxScope.Ribbon(
    corner: Corner,
    offset: Dp,
    length: Dp,
    thickness: Dp,
    rotation: Float,
    elevation: Dp,
    container: Color,
    label: @Composable (Modifier) -> Unit,
) {
    Box(Modifier.align(corner.alignment).size(offset * 2), contentAlignment = Alignment.Center) {
        Box(
            Modifier.requiredSize(length, thickness).graphicsLayer { rotationZ = rotation }.shadow(elevation).background(container),
            contentAlignment = Alignment.Center,
        ) { label(Modifier) }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CornerBadgeStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CornerBadgeStyle.entries.forEach { style ->
            ContentCard(
                media = { CornerBadge(text = "-20%", style = style) { SampleMedia() } },
                title = "Glacier hike",
                body = "6.4 km loop · 3 h. Early-bird price until Friday.",
            )
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CornerBadgeCornersPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Corner.entries.forEach { corner ->
            CornerBadge(text = "NEW", modifier = Modifier.clip(ShapeTokens.Medium), corner = corner, style = CornerBadgeStyle.Ribbon, elevation = 4.dp) { SampleMedia() }
        }
    }
}