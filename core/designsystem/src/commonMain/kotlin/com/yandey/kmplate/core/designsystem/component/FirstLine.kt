package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp

/*
 * A marker or an icon next to text of one or more lines lines up with the first line, at every text size: put it in a box as
 * high as the taller one of the marker and lineHeight(style), and give the text Modifier.centerFirstLine with both heights.
 */

/** How high one line of text in [style] is, with the user's text size. */
@Composable
internal fun lineHeight(style: TextStyle): Dp = with(LocalDensity.current) { rememberTextMeasurer().measure("0", style, maxLines = 1, density = this).size.height.toDp() }

/** Centers the first [line] of what is in here in a row of height [row]; the rest follows below it. */
internal fun Modifier.centerFirstLine(row: Dp, line: Dp): Modifier = padding(top = (row - line) / 2)