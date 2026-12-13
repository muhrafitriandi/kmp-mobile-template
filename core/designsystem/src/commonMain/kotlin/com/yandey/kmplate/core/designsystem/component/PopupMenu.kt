package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens

/**
 * One entry of a PopupMenu. [trailingText] is a shortcut hint like "Ctrl E", shown with `showTrailingText`.
 *
 * @property text The item's label.
 * @property icon An icon before the label, or null.
 * @property onClick Called when the item is chosen; the menu closes itself.
 * @property trailingText Text at the end of the row, e.g. a shortcut, or null.
 */
@Immutable
public data class MenuItem(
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
public data class PopupMenuColors(
    val containerColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [PopupMenu]. */
public object PopupMenuDefaults {
    /** [PopupMenuColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, textColor: Color = Color.Unspecified): PopupMenuColors = PopupMenuColors(containerColor, textColor)
}

/**
 * A temporary list of actions anchored to the element that opened it (M3 DropdownMenu). It is open while it is in the
 * composition: put it in a Box next to its anchor, behind `if (open)`, and close it in [onDismissRequest].
 * [showDivider] separates the last item (often a destructive one); [lastItemEnabled] = false greys it out.
 */
@Composable
public fun PopupMenu(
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
    // shortcut: no exit animation, because leaving the composition removes the popup at once; add an `expanded` flag if a screen needs it.
    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = shape ?: ShapeTokens.ExtraSmall,
        containerColor = colors.containerColor.takeOrElse { scheme.surfaceContainer },
    ) {
        items.forEachIndexed { index, item ->
            val last = index == items.lastIndex
            if (last && showDivider && items.size > 1) HorizontalDivider(color = scheme.outlineVariant)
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
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PopupMenuStatesPreview() {
    Box {
        PopupMenu(
            items = listOf(
                MenuItem("Edit", AppIcons.Edit, "Ctrl E"),
                MenuItem("Share", AppIcons.Share, "Ctrl S"),
                MenuItem("Delete", AppIcons.Delete, "Del"),
            ),
            onDismissRequest = {},
            showLeadingIcons = true,
            showTrailingText = true,
            showDivider = true,
            lastItemEnabled = false,
        )
    }
}