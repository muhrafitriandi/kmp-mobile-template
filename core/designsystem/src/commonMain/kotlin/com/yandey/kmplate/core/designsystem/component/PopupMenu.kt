package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * One entry of a PopupMenu. [trailingText] is a shortcut hint like "Ctrl E", shown with `showTrailingText`.
 *
 * @property text The item's label.
 * @property icon An icon before the label, or null.
 * @property onClick Called when the item is chosen; the menu closes itself.
 * @property trailingText Text at the end of the row, e.g. a shortcut, or null.
 */
@Immutable
data class MenuItem(
    val text: String,
    val icon: Painter? = null,
    val trailingText: String? = null,
    val onClick: () -> Unit = {},
)

/**
 * Color overrides for [PopupMenu]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property textColor The text color.
 */
@Immutable
data class PopupMenuColors(
    val containerColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [PopupMenu]. */
object PopupMenuDefaults {
    /** [PopupMenuColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, textColor: Color = Color.Unspecified): PopupMenuColors = PopupMenuColors(containerColor, textColor)
}

/**
 * A temporary list of actions anchored to the element that opened it (M3 DropdownMenu). It is open while it is in the
 * composition: put it in a Box next to its anchor, behind `if (open)`, and close it in [onDismissRequest].
 * [showDivider] separates the last item (often a destructive one); [lastItemEnabled] = false greys it out.
 */
@Composable
fun PopupMenu(
    items: List<MenuItem>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showLeadingIcons: Boolean = false,
    showTrailingText: Boolean = false,
    showDivider: Boolean = false,
    lastItemEnabled: Boolean = true,
    colors: PopupMenuColors = PopupMenuDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val menuShape = shape ?: ShapeTokens.ExtraSmall
    val container = colors.containerColor.takeOrElse { scheme.surfaceContainer }
    val sized = modifier.widthIn(MenuMinWidth, MenuMaxWidth)
    val content: @Composable () -> Unit = {
        items.forEachIndexed { index, item ->
            val last = index == items.lastIndex
            if (last && showDivider && items.size > 1) HorizontalDivider(Modifier.padding(vertical = Spacing.S), color = scheme.outlineVariant)
            DropdownMenuItem(
                text = { Text(item.text, style = textStyle ?: MaterialTheme.typography.labelLarge) },
                onClick = item.onClick,
                leadingIcon = item.icon?.takeIf { showLeadingIcons }?.let { { Icon(it, contentDescription = null) } },
                trailingIcon = item.trailingText?.takeIf { showTrailingText }?.let { { Text(it, style = MaterialTheme.typography.labelLarge) } },
                enabled = !last || lastItemEnabled,
                colors = MenuDefaults.itemColors(textColor = colors.textColor),
            )
        }
    }
    if (LocalInspectionMode.current) {
        PreviewMenu(menuShape, container, sized, content)
        return
    }
    // shortcut: no exit animation, because leaving the composition removes the popup at once; add an `expanded` flag if a screen needs it.
    DropdownMenu(expanded = true, onDismissRequest = onDismissRequest, modifier = sized, shape = menuShape, containerColor = container) { content() }
}

/** The open menu in place. A preview shows only the first frame, and there the real menu is still invisible. */
@Composable
private fun PreviewMenu(
    shape: Shape,
    containerColor: Color,
    modifier: Modifier,
    items: @Composable () -> Unit,
) {
    Surface(shape = shape, color = containerColor, shadowElevation = MenuDefaults.ShadowElevation) {
        Column(modifier.padding(vertical = Spacing.S).width(IntrinsicSize.Max)) { items() }
    }
}

private val MenuMinWidth = 180.dp
private val MenuMaxWidth = 280.dp

private val SampleMenu
    @Composable get() = listOf(
        MenuItem("Edit", AppIcons.Edit, "Ctrl E"),
        MenuItem("Share", AppIcons.Share, "Ctrl S"),
        MenuItem("Delete", AppIcons.Delete, "Del"),
    )

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PopupMenuStatesPreview() {
    Box(Modifier.padding(Spacing.L)) {
        PopupMenu(SampleMenu, onDismissRequest = {}, showLeadingIcons = true, showTrailingText = true, showDivider = true, lastItemEnabled = false)
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PopupMenuTextOnlyPreview() {
    Box(Modifier.padding(Spacing.L)) { PopupMenu(SampleMenu, onDismissRequest = {}) }
}