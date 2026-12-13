package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * A thin line that groups content (M3 HorizontalDivider / VerticalDivider). The indents shorten the line at its start
 * and end: left/right when horizontal, top/bottom when vertical. A vertical one needs a bounded height from its parent.
 */
@Composable
public fun Separator(
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    thickness: Dp = Dp.Unspecified,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
    color: Color = Color.Unspecified,
) {
    val lineThickness = thickness.takeOrElse { DividerDefaults.Thickness }
    val lineColor = color.takeOrElse { MaterialTheme.colorScheme.outlineVariant }
    when (orientation) {
        Orientation.Horizontal -> HorizontalDivider(modifier.padding(start = startIndent, end = endIndent), lineThickness, lineColor)
        Orientation.Vertical -> VerticalDivider(modifier.padding(top = startIndent, bottom = endIndent), lineThickness, lineColor)
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun SeparatorHorizontalPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Morning run")
        Separator()
        Text("Evening swim")
        Separator(thickness = 4.dp, startIndent = Spacing.L, color = MaterialTheme.colorScheme.primary)
        Text("Indented and thick")
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun SeparatorVerticalPreview() {
    Row(Modifier.padding(Spacing.L).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Distance")
        Separator(orientation = Orientation.Vertical)
        Text("Duration")
    }
}