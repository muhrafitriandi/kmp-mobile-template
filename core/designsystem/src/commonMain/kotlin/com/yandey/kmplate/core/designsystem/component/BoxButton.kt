package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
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
 * A rounded-rectangle button with a text label (M3 Expressive Button, square shape). Set [checked] to make it a toggle:
 * it turns round while checked. [shape] replaces the size's corner radius in every state.
 */
@Composable
fun BoxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Filled,
    size: ComponentSize = ComponentSize.Small,
    leadingIcon: Painter? = null,
    trailingIcon: Painter? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    colors: ComponentColors = BoxButtonDefaults.colors(),
    textStyle: TextStyle? = null,
    contentPadding: PaddingValues? = null,
    iconSize: Dp = Dp.Unspecified,
    iconSpacing: Dp = Dp.Unspecified,
    shape: Shape? = null,
    elevation: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
): Unit = TextButtonCore(
    text = text,
    onClick = onClick,
    modifier = modifier,
    boxShaped = true,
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
    shape = shape,
    elevation = elevation,
    border = border,
)

/** Default values for [BoxButton]. */
object BoxButtonDefaults {
    /** [ComponentColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ComponentColors = ComponentColors(containerColor, contentColor)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BoxButtonStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ButtonStyle.entries.forEach { BoxButton(text = it.name, onClick = {}, style = it, trailingIcon = AppIcons.ChevronRight) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BoxButtonSizesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ComponentSize.entries.forEach { BoxButton(text = it.name.replace("Extra", "Extra "), onClick = {}, size = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BoxButtonTogglePreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        BoxButton(text = "Checked", onClick = {}, checked = true)
        BoxButton(text = "Unchecked", onClick = {}, checked = false)
        BoxButton(text = "Disabled", onClick = {}, enabled = false)
    }
}