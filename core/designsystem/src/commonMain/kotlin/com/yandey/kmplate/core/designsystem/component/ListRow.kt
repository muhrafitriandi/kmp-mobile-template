package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme

/**
 * Color overrides for [ListRow]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property headlineColor The headline color.
 * @property supportingColor The supporting color.
 */
@Immutable
public data class ListRowColors(
    val containerColor: Color = Color.Unspecified,
    val headlineColor: Color = Color.Unspecified,
    val supportingColor: Color = Color.Unspecified,
)

/** Default values for [ListRow]. */
public object ListRowDefaults {
    /** [ListRowColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        containerColor: Color = Color.Unspecified,
        headlineColor: Color = Color.Unspecified,
        supportingColor: Color = Color.Unspecified,
    ): ListRowColors = ListRowColors(containerColor, headlineColor, supportingColor)
}

/** M3's fixed inset in a non-clickable ListItem. */
private val PlainListItemInset = 16.dp

/**
 * One row of a list (M3 ListItem): optional [overline], [headline], [supportingText] and leading/trailing content. The
 * row grows to two or three lines with its text. With [onClick] the whole row is one touch target. [showDivider] draws
 * a [Separator] under it. [contentPadding] sets the row's inner start/end inset.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ListRow(
    headline: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ListRowColors = ListRowDefaults.colors(),
    contentPadding: PaddingValues? = null,
) {
    val itemColors = ListItemDefaults.colors(
        containerColor = colors.containerColor,
        headlineColor = colors.headlineColor,
        supportingColor = colors.supportingColor,
    )
    val overlineContent = overline?.let { @Composable { Text(it) } }
    val supportingContent = supportingText?.let { @Composable { Text(it) } }
    Column(modifier) {
        if (onClick != null) {
            ListItem(
                onClick = onClick,
                enabled = enabled,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                overlineContent = overlineContent,
                supportingContent = supportingContent,
                colors = itemColors,
                contentPadding = contentPadding ?: ListItemDefaults.ContentPadding,
            ) { Text(headline) }
        } else {
            // shortcut: M3's non-clickable ListItem has a fixed 16 dp inset, so a smaller contentPadding can't shrink it;
            // switch to the expressive overload (which takes contentPadding) if M3 adds a non-clickable one.
            val direction = LocalLayoutDirection.current
            val extra = contentPadding?.let {
                PaddingValues(
                    start = (it.calculateStartPadding(direction) - PlainListItemInset).coerceAtLeast(0.dp),
                    end = (it.calculateEndPadding(direction) - PlainListItemInset).coerceAtLeast(0.dp),
                )
            } ?: PaddingValues(0.dp)
            ListItem(
                headlineContent = { Text(headline) },
                // The extra inset sits outside the ListItem, so it gets the row's container color too.
                modifier = Modifier.background(colors.containerColor.takeOrElse { MaterialTheme.colorScheme.surface }).padding(extra),
                overlineContent = overlineContent,
                supportingContent = supportingContent,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                colors = itemColors,
            )
        }
        if (showDivider) Separator()
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ListRowLinesPreview() {
    Column {
        ListRow(headline = "Glacier hike", showDivider = true)
        ListRow(headline = "Glacier hike", supportingText = "Saturday · 6.4 km", leadingContent = { Icon(AppIcons.DirectionsRun, contentDescription = null) }, showDivider = true)
        ListRow(
            headline = "Glacier hike",
            overline = "Weekend",
            supportingText = "Saturday · 6.4 km loop with a steep climb to the viewpoint and a lake swim after.",
            trailingContent = { Text("7:05") },
        )
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ListRowInteractivePreview() {
    Column {
        ListRow(headline = "Wi-Fi", onClick = {}, trailingContent = { Switch(checked = true, onCheckedChange = null) })
        ListRow(headline = "Remember me", onClick = {}, leadingContent = { Checkbox(checked = true, onCheckedChange = null) })
        ListRow(headline = "Unavailable", supportingText = "Disabled row", onClick = {}, enabled = false)
    }
}