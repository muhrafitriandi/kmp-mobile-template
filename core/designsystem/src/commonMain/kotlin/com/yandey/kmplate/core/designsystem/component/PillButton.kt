package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * A fully rounded button with a text label (M3 Expressive Button). Set [checked] to make it a toggle: it turns square
 * while checked. Unspecified / null overrides keep the [style] and [size] tokens of the design system spec.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Filled,
    size: ComponentSize = ComponentSize.Small,
    leadingIcon: Painter? = null,
    trailingIcon: Painter? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    colors: ComponentColors = PillButtonDefaults.colors(),
    textStyle: TextStyle? = null,
    contentPadding: PaddingValues? = null,
    iconSize: Dp = Dp.Unspecified,
    iconSpacing: Dp = Dp.Unspecified,
    elevation: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
) = TextButtonCore(
    text = text,
    onClick = onClick,
    modifier = modifier,
    boxShaped = false,
    style = style,
    size = size,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    checked = checked,
    enabled = enabled,
    colors = colors,
    textStyle = textStyle,
    contentPadding = contentPadding,
    iconSize = iconSize,
    iconSpacing = iconSpacing,
    shape = null,
    elevation = elevation,
    border = border,
)

object PillButtonDefaults {
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified) = ComponentColors(containerColor, contentColor)
}

@Preview
@Composable
private fun PillButtonStylesPreview() = AppTheme(dynamicColor = false) {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ButtonStyle.entries.forEach { PillButton(text = it.name, onClick = {}, style = it, leadingIcon = AppIcons.Add) }
    }
}

@Preview
@Composable
private fun PillButtonSizesPreview() = AppTheme(dynamicColor = false) {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ComponentSize.entries.forEach { PillButton(text = it.name, onClick = {}, size = it) }
    }
}

@Preview
@Composable
private fun PillButtonTogglePreview() = AppTheme(dynamicColor = false) {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PillButton(text = "Checked", onClick = {}, checked = true)
        PillButton(text = "Unchecked", onClick = {}, checked = false)
        PillButton(text = "Disabled", onClick = {}, enabled = false)
    }
}