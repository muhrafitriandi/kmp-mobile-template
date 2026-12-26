package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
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
 * @property containerColor The container color. Without one the row is transparent, so it has the color of what it is on.
 * @property headlineColor The headline color.
 * @property supportingColor The supporting color.
 */
@Immutable
data class ListRowColors(
    val containerColor: Color = Color.Unspecified,
    val headlineColor: Color = Color.Unspecified,
    val supportingColor: Color = Color.Unspecified,
)

/** Default values for [ListRow]. */
object ListRowDefaults {
    /** [ListRowColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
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
 *
 * With [shimmer] the row is its own loading skeleton: it keeps its layout, draws each line of its texts as a shimmer
 * line, isn't clickable and is hidden from screen readers. Its leading and trailing content stay the caller's, who
 * draws them with the same shimmer (`Modifier.shimmer`), so a row with sample text is the skeleton of a loaded one.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListRow(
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
    shimmer: ShimmerState? = null,
) {
    // Without a color of its own the row shows what it is on: a screen, a sheet or a card.
    val container = colors.containerColor.takeOrElse { Color.Transparent }
    val itemColors = ListItemDefaults.colors(
        containerColor = container,
        headlineColor = colors.headlineColor,
        supportingColor = colors.supportingColor,
    )
    val headlineContent = @Composable { RowText(headline, shimmer) }
    val overlineContent = overline?.let { @Composable { RowText(it, shimmer) } }
    val supportingContent = supportingText?.let { @Composable { RowText(it, shimmer) } }
    Column(if (shimmer == null) modifier else modifier.clearAndSetSemantics {}) {
        if (onClick != null) {
            ClickableListItem(
                onClick = onClick,
                enabled = enabled && shimmer == null,
                headlineContent = headlineContent,
                overlineContent = overlineContent,
                supportingContent = supportingContent,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                colors = itemColors,
                contentPadding = contentPadding ?: ListItemDefaults.ContentPadding,
            )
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
                headlineContent = headlineContent,
                // The extra inset sits outside the ListItem, so it gets the row's container color too.
                modifier = Modifier.background(container).padding(extra),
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

/**
 * M3's clickable ListItem, with its colors drawn here: M3 fades each of them to any new color, so another theme would reach
 * the row after the rest of the screen (KMP-6302).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClickableListItem(
    onClick: () -> Unit,
    enabled: Boolean,
    headlineContent: @Composable () -> Unit,
    overlineContent: (@Composable () -> Unit)?,
    supportingContent: (@Composable () -> Unit)?,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
    colors: ListItemColors,
    contentPadding: PaddingValues,
) {
    ListItem(
        onClick = onClick,
        modifier = Modifier.background(colors.containerColor, ListItemDefaults.shapes().shape),
        enabled = enabled,
        leadingContent = leadingContent?.inColor(if (enabled) colors.leadingContentColor else colors.disabledLeadingContentColor),
        trailingContent = trailingContent?.inColor(if (enabled) colors.trailingContentColor else colors.disabledTrailingContentColor),
        overlineContent = overlineContent?.inColor(if (enabled) colors.overlineContentColor else colors.disabledOverlineContentColor),
        supportingContent = supportingContent?.inColor(if (enabled) colors.supportingContentColor else colors.disabledSupportingContentColor),
        colors = colors.copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
        contentPadding = contentPadding,
        content = headlineContent.inColor(if (enabled) colors.contentColor else colors.disabledContentColor),
    )
}

private fun (@Composable () -> Unit).inColor(color: Color): @Composable () -> Unit = { CompositionLocalProvider(LocalContentColor provides color, content = this) }

/** [text] as usual, or with [shimmer] one shimmer line where each line of the text would be. */
@Composable
private fun RowText(text: String, shimmer: ShimmerState?) {
    if (shimmer == null) {
        Text(text)
        return
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(text, onTextLayout = { layout = it }, modifier = Modifier.drawWithContent { layout?.let { drawShimmerLines(it, shimmer) } })
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ListRowLinesPreview() {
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
internal fun ListRowInteractivePreview() {
    Column {
        ListRow(headline = "Wi-Fi", onClick = {}, trailingContent = { Switch(checked = true, onCheckedChange = null) })
        ListRow(headline = "Remember me", onClick = {}, leadingContent = { Checkbox(checked = true, onCheckedChange = null) })
        ListRow(headline = "Unavailable", supportingText = "Disabled row", onClick = {}, enabled = false)
    }
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ListRowPlaceholderPreview() {
    val shimmer = rememberShimmer(ShimmerEffect.None)
    Column {
        ListRow(headline = "Glacier hike", supportingText = "Saturday · 6.4 km", shimmer = shimmer, showDivider = true)
        ListRow(
            headline = "Glacier hike",
            overline = "Weekend",
            supportingText = "Saturday · 6.4 km loop with a steep climb to the viewpoint and a lake swim after.",
            leadingContent = { Avatar(initials = "AL", modifier = Modifier.shimmer(shimmer, CircleShape)) },
            shimmer = shimmer,
        )
    }
}