package com.yandey.kmplate.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import kotlin.math.roundToInt

/*
 * A marker or an icon next to text of one or more lines lines up with the first line, at every text size: put it in a box
 * of firstLineRowHeight, and give the text Modifier.firstLineIn with the same height.
 */

/** The height of the row [marker] shares with the first line of a text in [style]: the taller one of the two. */
@Composable
internal fun firstLineRowHeight(marker: Dp, style: TextStyle): Dp = with(LocalDensity.current) { maxOf(marker, lineHeight(style, marker)) }

/** Centers the first line of a text in [style] in a row of [height]; more lines follow below it. */
internal fun Modifier.firstLineIn(height: Dp, style: TextStyle): Modifier = layout { measurable, constraints ->
    val top = ((height - lineHeight(style, height)) / 2).toPx().roundToInt()
    val placeable = measurable.measure(constraints.offset(vertical = -top))
    layout(placeable.width, placeable.height + top) { placeable.place(0, top) }
}

/** A style without a line height of its own counts as [otherwise] high, which leaves the text where it is. */
private fun Density.lineHeight(style: TextStyle, otherwise: Dp): Dp = if (style.lineHeight.isSp) style.lineHeight.toDp() else otherwise