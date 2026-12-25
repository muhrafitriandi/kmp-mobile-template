package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Stacked = one full-width button per row, primary first; SideBySide = secondary and primary share a row. */
enum class SheetActionLayout { Stacked, SideBySide }

/**
 * A button of a [MessageSheet].
 *
 * @property text The label.
 * @property style The emphasis.
 * @property destructive Paints it in the error color: it deletes or discards something.
 * @property enabled Whether it can be tapped.
 * @property loading Shows a spinner in it and ignores taps, while its work runs.
 */
@Immutable
data class SheetAction(
    val text: String,
    val style: ButtonStyle = ButtonStyle.Filled,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val loading: Boolean = false,
)

/**
 * Color overrides for [MessageSheet]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The sheet's color.
 * @property iconColor The icon color.
 * @property iconContainerColor The color of the circle behind the icon.
 */
@Immutable
data class MessageSheetColors(
    val containerColor: Color = Color.Unspecified,
    val iconColor: Color = Color.Unspecified,
    val iconContainerColor: Color = Color.Unspecified,
)

/** Default values for [MessageSheet]. */
object MessageSheetDefaults {
    /** [MessageSheetColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        iconColor: Color = Color.Unspecified,
        iconContainerColor: Color = Color.Unspecified,
    ): MessageSheetColors = MessageSheetColors(containerColor, iconColor, iconContainerColor)
}

private val IconCircleSize = 72.dp
private val IconSize = 32.dp
private val ImageHeight = 160.dp
private val SpinnerSize = 20.dp
private val SpinnerStroke = 2.dp

/**
 * A message or a decision in a [BottomSheet]: an [image] or an [icon] in a circle, a [title], a [description], any other
 * [content], and one or two buttons. Like BottomSheet it is open while it is in the composition. The buttons don't close it:
 * the caller does, in [onPrimaryClick], [onSecondaryClick] and [onDismissRequest] (a swipe, a tap outside or back, unless
 * [dismissible] is false). The image has a fixed height, so the sheet doesn't jump when it loads, and the text scrolls
 * while the buttons stay in place.
 */
@Composable
fun MessageSheet(
    title: String,
    primaryAction: SheetAction,
    onPrimaryClick: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: Painter? = null,
    image: Painter? = null,
    secondaryAction: SheetAction? = null,
    onSecondaryClick: () -> Unit = {},
    actionLayout: SheetActionLayout = SheetActionLayout.Stacked,
    dismissible: Boolean = true,
    colors: MessageSheetColors = MessageSheetDefaults.colors(),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    BottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        dismissible = dismissible,
        skipPartiallyExpanded = true,
        colors = BottomSheetDefaults.colors(containerColor = colors.containerColor),
    ) {
        // Without a drag handle the content needs its own space at the top.
        Column(Modifier.padding(start = Spacing.L, end = Spacing.L, top = if (dismissible) Spacing.Xs else Spacing.L, bottom = Spacing.L)) {
            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                SheetVisual(icon, image, colors)
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                description?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                content?.invoke(this)
            }
            SheetActions(actionLayout, primaryAction, onPrimaryClick, secondaryAction, onSecondaryClick)
        }
    }
}

/** Decorative, so it has no content description: the title says the same. */
@Composable
private fun SheetVisual(
    icon: Painter?,
    image: Painter?,
    colors: MessageSheetColors,
) {
    val scheme = MaterialTheme.colorScheme
    when {
        image != null -> Image(
            painter = image,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(ImageHeight).clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Fit,
        )

        icon != null -> Surface(Modifier.size(IconCircleSize), shape = CircleShape, color = colors.iconContainerColor.takeOrElse { scheme.secondaryContainer }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.iconColor.takeOrElse { scheme.onSecondaryContainer }, modifier = Modifier.size(IconSize))
            }
        }
    }
}

@Composable
private fun SheetActions(
    layout: SheetActionLayout,
    primary: SheetAction,
    onPrimaryClick: () -> Unit,
    secondary: SheetAction?,
    onSecondaryClick: () -> Unit,
) {
    when (layout) {
        SheetActionLayout.Stacked -> Column(Modifier.padding(top = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            SheetButton(primary, onPrimaryClick, Modifier.fillMaxWidth())
            secondary?.let { SheetButton(it, onSecondaryClick, Modifier.fillMaxWidth()) }
        }

        SheetActionLayout.SideBySide -> Row(Modifier.padding(top = Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            secondary?.let { SheetButton(it, onSecondaryClick, Modifier.weight(1f)) }
            SheetButton(primary, onPrimaryClick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SheetButton(
    action: SheetAction,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        PillButton(
            text = action.text,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            style = action.style,
            enabled = action.enabled && !action.loading,
            colors = if (action.destructive) MaterialTheme.colorScheme.destructiveColors(action.style) else PillButtonDefaults.colors(),
        )
        if (action.loading) {
            CircularProgressIndicator(
                modifier = Modifier.padding(start = Spacing.M).size(SpinnerSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                strokeWidth = SpinnerStroke,
            )
        }
    }
}

private fun ColorScheme.destructiveColors(style: ButtonStyle): ComponentColors = when (style) {
    ButtonStyle.Filled -> PillButtonDefaults.colors(containerColor = error, contentColor = onError)
    ButtonStyle.Tonal -> PillButtonDefaults.colors(containerColor = errorContainer, contentColor = onErrorContainer)
    ButtonStyle.Outlined, ButtonStyle.Elevated, ButtonStyle.Text -> PillButtonDefaults.colors(contentColor = error)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun MessageSheetPreview() {
    MessageSheet(
        icon = AppIcons.Inbox,
        title = "We couldn't load your trips",
        description = "Our servers are busy. Your bookings are safe.",
        primaryAction = SheetAction("Try again"),
        secondaryAction = SheetAction("Not now", style = ButtonStyle.Text),
        onPrimaryClick = {},
        onDismissRequest = {},
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun MessageSheetDestructivePreview() {
    MessageSheet(
        icon = AppIcons.Delete,
        title = "Delete this trip?",
        primaryAction = SheetAction("Delete", destructive = true, loading = true),
        secondaryAction = SheetAction("Keep", style = ButtonStyle.Outlined),
        actionLayout = SheetActionLayout.SideBySide,
        dismissible = false,
        onPrimaryClick = {},
        onDismissRequest = {},
    )
}