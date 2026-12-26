package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Color overrides for [SectionHeader]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property titleColor The title color.
 * @property actionColor The action color.
 */
@Immutable
data class SectionHeaderColors(
    val titleColor: Color = Color.Unspecified,
    val actionColor: Color = Color.Unspecified,
)

/** Default values for [SectionHeader]. */
object SectionHeaderDefaults {
    /** [SectionHeaderColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(titleColor: Color = Color.Unspecified, actionColor: Color = Color.Unspecified): SectionHeaderColors = SectionHeaderColors(titleColor, actionColor)
}

private val SectionHeaderPadding = PaddingValues(horizontal = Spacing.L)
private val SectionHeaderMinHeight = 48.dp

/**
 * The title above a group of content, marked as a heading for screen readers. [actionLabel] adds a text action
 * ("See all") that calls [onActionClick]; [showDivider] draws a [Separator] under it.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    leadingIcon: Painter? = null,
    showDivider: Boolean = false,
    colors: SectionHeaderColors = SectionHeaderDefaults.colors(),
    textStyle: TextStyle? = null,
    contentPadding: PaddingValues? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier) {
        Row(
            Modifier.heightIn(min = SectionHeaderMinHeight).padding(contentPadding ?: SectionHeaderPadding).padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            leadingIcon?.let { Icon(it, contentDescription = null, tint = scheme.onSurfaceVariant) }
            Column(Modifier.weight(1f).padding(vertical = Spacing.Xs).semantics(mergeDescendants = true) { heading() }) {
                overline?.let { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall) }
                Text(title, color = colors.titleColor.takeOrElse { scheme.onSurface }, style = textStyle ?: MaterialTheme.typography.titleMedium)
            }
            actionLabel?.let {
                BoxButton(
                    text = it,
                    onClick = onActionClick ?: {},
                    style = ButtonStyle.Text,
                    colors = BoxButtonDefaults.colors(contentColor = colors.actionColor.takeOrElse { scheme.primary }),
                )
            }
        }
        if (showDivider) Separator()
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SectionHeaderStatesPreview() {
    Column {
        SectionHeader(title = "Upcoming trips")
        SectionHeader(title = "Upcoming trips", actionLabel = "See all", showDivider = true)
        SectionHeader(title = "Saved places", overline = "Lisbon", leadingIcon = AppIcons.Bookmark, actionLabel = "See all")
    }
}