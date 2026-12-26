package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

// Text grows with the user's text size, up to 200%, and usually wraps. These are for the places where it can't: a word next
// to other words in a bar, a number that has to stay in one piece, a letter in a circle (KMP-6303).

/** [content] with the user's text size, but at most [max] times the normal one. */
@Composable
internal fun LimitedTextSize(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val limited = if (density.fontScale <= max) density else remember(density, max) { Density(density.density, max) }
    CompositionLocalProvider(LocalDensity provides limited, content = content)
}

/**
 * The largest text size, up to the user's, at which [texts] in [style] fit: [fits] gets how wide each of them is then. Never
 * below the normal size: what doesn't fit then has to end in "…". For labels side by side, so that they all keep one size.
 */
@Composable
internal fun textSizeThatFits(
    texts: List<String>,
    style: TextStyle,
    fits: (widths: List<Dp>) -> Boolean,
): Float {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // Tried out, not calculated: Android 14+ makes small text grow more than large text.
    val sizes = generateSequence(density.fontScale) { it - TEXT_SIZE_STEP }.takeWhile { it > 1f }
    return sizes.firstOrNull { fits(measurer.widths(texts, style, Density(density.density, it))) } ?: density.fontScale.coerceAtMost(1f)
}

/** How wide each of [texts] is on one line in [style], with the user's text size. */
@Composable
internal fun textWidths(texts: List<String>, style: TextStyle): List<Dp> = rememberTextMeasurer().widths(texts, style, LocalDensity.current)

private fun TextMeasurer.widths(
    texts: List<String>,
    style: TextStyle,
    density: Density,
): List<Dp> = texts.map { with(density) { measure(it, style, maxLines = 1, density = this).size.width.toDp() } }

private const val TEXT_SIZE_STEP = 0.1f

/**
 * For each of [texts], labels in places of one width: with large text they are drawn smaller where the widest needs it, all by
 * the same amount, but not below their normal size, where one that is too long ends in "…". [reserved] is the part of the place
 * that large labels leave free. Unlike `BoxWithConstraints`, this works in a parent that asks for the size of its content (`IntrinsicSize`).
 */
@Composable
internal fun Modifier.shrinkTogether(
    texts: List<String>,
    style: TextStyle,
    reserved: Dp = 0.dp,
): Modifier {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val widest = measurer.widths(texts, style, density).maxOrNull() ?: 0.dp
    val normal = measurer.widths(texts, style, Density(density.density, density.fontScale.coerceAtMost(1f))).maxOrNull() ?: 0.dp
    return if (widest > 0.dp) shrink(widest, normal / widest, reserved) else this
}

private fun Modifier.shrink(
    widest: Dp,
    smallest: Float,
    reserved: Dp,
): Modifier = layout { measurable, constraints ->
    val bounded = constraints.hasBoundedWidth
    val scale = if (bounded) ((constraints.maxWidth - reserved.toPx()) / widest.toPx()).coerceIn(smallest.coerceAtMost(1f), 1f) else 1f
    // The whole width, not only what isn't reserved: at its normal size a label may take what M3 gives it.
    val content = measurable.measure(Constraints(maxWidth = if (bounded) (constraints.maxWidth / scale).roundToInt() else Constraints.Infinity))
    layoutScaled(content, scale, constraints)
}

/** Keeps one-line content in one piece: wider than its place, it is drawn smaller, all of it by the same amount. */
internal fun Modifier.shrinkToFit(): Modifier = layout { measurable, constraints ->
    val content = measurable.measure(Constraints())
    val scale = if (constraints.hasBoundedWidth && content.width > constraints.maxWidth) constraints.maxWidth / content.width.toFloat() else 1f
    layoutScaled(content, scale, constraints)
}

/**
 * For a text that may wrap: its longest word stays in one piece. Where large text makes that word wider than the place, the
 * whole text is drawn smaller, but not below its normal size.
 */
internal fun Modifier.keepWordsWhole(): Modifier = layout { measurable, constraints ->
    val word = measurable.minIntrinsicWidth(Constraints.Infinity)
    val fits = !constraints.hasBoundedWidth || word <= constraints.maxWidth
    val scale = if (fits) 1f else (constraints.maxWidth / word.toFloat()).coerceAtLeast(1f / fontScale.coerceAtLeast(1f))
    val content = measurable.measure(Constraints(maxWidth = if (constraints.hasBoundedWidth) ceil(constraints.maxWidth / scale).toInt() else Constraints.Infinity))
    layoutScaled(content, scale, constraints)
}

/** [content] is measured without a height limit: the place is as high as the text is after shrinking, too low for it before. */
private fun MeasureScope.layoutScaled(
    content: Placeable,
    scale: Float,
    constraints: Constraints,
): MeasureResult = layout(constraints.constrainWidth((content.width * scale).roundToInt()), constraints.constrainHeight((content.height * scale).roundToInt())) {
    content.placeWithLayer(0, 0) {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0f, 0f)
    }
}

/** Initials or a number in a shape of a fixed size: the text is [size] high whatever the user's text size, as an icon would be. */
@Composable
internal fun MarkText(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    fontWeight: FontWeight = FontWeight.Medium,
) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(text, modifier, color = color, fontSize = fontSize, lineHeight = fontSize * MARK_LINE_HEIGHT, fontWeight = fontWeight, maxLines = 1, softWrap = false)
}

private const val MARK_LINE_HEIGHT = 1.2f