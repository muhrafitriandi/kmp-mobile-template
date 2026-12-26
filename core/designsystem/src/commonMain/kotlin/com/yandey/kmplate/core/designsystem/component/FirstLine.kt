package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/*
 * A marker or an icon next to text of one or more lines starts at the top of the text. It moves down with Modifier.centerBeside
 * only where a line is higher than the marker, as with large text, so that it never stands above the middle of the first line.
 */

/** How high one line of text in [style] is, with the user's text size. */
@Composable
internal fun lineHeight(style: TextStyle): Dp = with(LocalDensity.current) { rememberTextMeasurer().measure("0", style, maxLines = 1, density = this).size.height.toDp() }

/** How far down something of [height] starts to be beside the middle of [other], the height of what is next to it; 0 when it is the higher one. */
internal fun offsetBeside(other: Dp, height: Dp): Dp = ((other - height) / 2).coerceAtLeast(0.dp)

/** Moves something of [height] down to the middle of [other], the height of what is next to it. */
internal fun Modifier.centerBeside(other: Dp, height: Dp): Modifier = padding(top = offsetBeside(other, height))