package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Vertical = centered, for a whole screen; Compact = illustration beside the text, for a section or a card. */
enum class EmptyStateLayout { Vertical, Compact }

/**
 * Color overrides for [EmptyState]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property illustrationColor The illustration color.
 * @property illustrationContainerColor The illustration container color.
 * @property titleColor The title color.
 */
@Immutable
data class EmptyStateColors(
    val illustrationColor: Color = Color.Unspecified,
    val illustrationContainerColor: Color = Color.Unspecified,
    val titleColor: Color = Color.Unspecified,
)

/** Default values for [EmptyState]. */
object EmptyStateDefaults {
    /** [EmptyStateColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        illustrationColor: Color = Color.Unspecified,
        illustrationContainerColor: Color = Color.Unspecified,
        titleColor: Color = Color.Unspecified,
    ): EmptyStateColors = EmptyStateColors(illustrationColor, illustrationContainerColor, titleColor)
}

private val DefaultIllustrationSize = 96.dp
private val CompactIllustrationMax = 64.dp
private val IllustrationSpacing = 20.dp
private const val ICON_FRACTION = 0.45f

/**
 * What a screen shows when it has nothing yet: an [icon] in a circle, why it's empty ([title], [body]) and the one
 * action that fills it ([primaryActionLabel]; [secondaryActionLabel] is a quieter alternative).
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    body: String? = null,
    primaryActionLabel: String? = null,
    onPrimaryActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null,
    layout: EmptyStateLayout = EmptyStateLayout.Vertical,
    illustrationSize: Dp = Dp.Unspecified,
    colors: EmptyStateColors = EmptyStateDefaults.colors(),
    titleStyle: TextStyle? = null,
) {
    val compact = layout == EmptyStateLayout.Compact
    val size = illustrationSize.takeOrElse { DefaultIllustrationSize }.let { if (compact) minOf(it, CompactIllustrationMax) else it }
    val illustration: @Composable () -> Unit = { icon?.let { Illustration(it, size, colors) } }
    val text: @Composable () -> Unit = {
        Column(
            horizontalAlignment = if (compact) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            EmptyStateText(title, body, compact, colors.titleColor, titleStyle)
            if (primaryActionLabel != null || secondaryActionLabel != null) {
                // The second action goes below the first when a large text leaves no room beside it.
                val alignment = if (compact) Alignment.Start else Alignment.CenterHorizontally
                FlowRow(Modifier.padding(top = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S, alignment)) {
                    primaryActionLabel?.let { PillButton(text = it, onClick = onPrimaryActionClick ?: {}) }
                    secondaryActionLabel?.let { PillButton(text = it, onClick = onSecondaryActionClick ?: {}, style = ButtonStyle.Text) }
                }
            }
        }
    }
    if (compact) {
        Row(modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
            illustration()
            Box(Modifier.weight(1f)) { text() }
        }
    } else {
        Column(modifier.padding(Spacing.Xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(IllustrationSpacing)) {
            illustration()
            text()
        }
    }
}

@Composable
private fun Illustration(
    icon: Painter,
    size: Dp,
    colors: EmptyStateColors,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.size(size), shape = CircleShape, color = colors.illustrationContainerColor.takeOrElse { scheme.secondaryContainer }) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.illustrationColor.takeOrElse { scheme.onSecondaryContainer }, modifier = Modifier.size(size * ICON_FRACTION))
        }
    }
}

@Composable
private fun EmptyStateText(
    title: String,
    body: String?,
    compact: Boolean,
    titleColor: Color,
    titleStyle: TextStyle?,
) {
    val scheme = MaterialTheme.colorScheme
    val textAlign = if (compact) TextAlign.Start else TextAlign.Center
    Text(
        title,
        color = titleColor.takeOrElse { scheme.onSurface },
        style = titleStyle ?: if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
        textAlign = textAlign,
    )
    body?.let { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = textAlign) }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun EmptyStateVerticalPreview() {
    EmptyState(
        icon = AppIcons.Inbox,
        title = "No trips yet",
        body = "Plan your first trip and it shows up here.",
        primaryActionLabel = "Plan a trip",
        secondaryActionLabel = "Import bookings",
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun EmptyStateCompactPreview() {
    EmptyState(icon = AppIcons.Inbox, title = "No messages", body = "Hosts reply here.", layout = EmptyStateLayout.Compact)
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun EmptyStateTitleOnlyPreview() {
    EmptyState(title = "Nothing matches your filters")
}