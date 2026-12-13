package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * A rounded-square icon-only button (M3 IconButton family, square shape). Set [checked] to make it a toggle (turns round
 * when checked). [shape] replaces the size's corner radius in every state.
 */
@Composable
public fun SquareIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Standard,
    size: ComponentSize = ComponentSize.Small,
    width: IconButtonWidth = IconButtonWidth.Default,
    checked: Boolean? = null,
    enabled: Boolean = true,
    colors: ComponentColors = SquareIconButtonDefaults.colors(),
    iconSize: Dp = Dp.Unspecified,
    shape: Shape? = null,
    border: BorderStroke? = null,
): Unit = IconButtonCore(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    boxShaped = true,
    style = style,
    size = size,
    width = width,
    checked = checked,
    enabled = enabled,
    colors = colors,
    iconSize = iconSize,
    shape = shape,
    border = border,
)

/** Default values for [SquareIconButton]. */
public object SquareIconButtonDefaults {
    /** [ComponentColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ComponentColors = ComponentColors(containerColor, contentColor)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun SquareIconButtonStylesPreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        IconButtonStyle.entries.forEach { SquareIconButton(icon = AppIcons.Edit, contentDescription = it.name, onClick = {}, style = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun SquareIconButtonTogglePreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SquareIconButton(icon = AppIcons.Bookmark, contentDescription = "Checked", onClick = {}, style = IconButtonStyle.Tonal, checked = true)
        SquareIconButton(icon = AppIcons.Bookmark, contentDescription = "Unchecked", onClick = {}, style = IconButtonStyle.Tonal, checked = false)
        SquareIconButton(icon = AppIcons.Delete, contentDescription = "Disabled", onClick = {}, style = IconButtonStyle.Outlined, enabled = false)
        SquareIconButton(icon = AppIcons.Add, contentDescription = "Medium", onClick = {}, style = IconButtonStyle.Filled, size = ComponentSize.Medium)
    }
}