package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
 * A round icon-only button (M3 IconButton family). [contentDescription] is required for accessibility: pass null only
 * when a visible label next to it already says what it does. Set [checked] to make it a toggle (turns square when checked).
 */
@Composable
public fun CircleIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Standard,
    size: ComponentSize = ComponentSize.Small,
    width: IconButtonWidth = IconButtonWidth.Default,
    checked: Boolean? = null,
    enabled: Boolean = true,
    colors: ComponentColors = CircleIconButtonDefaults.colors(),
    iconSize: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
): Unit = IconButtonCore(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    boxShaped = false,
    style = style,
    size = size,
    width = width,
    checked = checked,
    enabled = enabled,
    colors = colors,
    iconSize = iconSize,
    shape = null,
    border = border,
)

/** Default values for [CircleIconButton]. */
public object CircleIconButtonDefaults {
    /** [ComponentColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ComponentColors = ComponentColors(containerColor, contentColor)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CircleIconButtonStylesPreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        IconButtonStyle.entries.forEach { CircleIconButton(icon = AppIcons.Favorite, contentDescription = it.name, onClick = {}, style = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CircleIconButtonTogglePreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        CircleIconButton(icon = AppIcons.FavoriteFilled, contentDescription = "Checked", onClick = {}, style = IconButtonStyle.Filled, checked = true)
        CircleIconButton(icon = AppIcons.Favorite, contentDescription = "Unchecked", onClick = {}, style = IconButtonStyle.Filled, checked = false)
        CircleIconButton(icon = AppIcons.Favorite, contentDescription = "Disabled", onClick = {}, style = IconButtonStyle.Filled, enabled = false)
        CircleIconButton(icon = AppIcons.Add, contentDescription = "Wide", onClick = {}, style = IconButtonStyle.Tonal, width = IconButtonWidth.Wide)
    }
}