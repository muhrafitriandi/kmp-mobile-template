package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_dismiss
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Tonal = the tone's container, Outlined = surface with a border in the tone's accent, Filled = the tone's solid color. */
enum class BannerStyle { Tonal, Outlined, Filled }

/**
 * Color overrides for [InlineBanner]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class InlineBannerColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [InlineBanner]. */
object InlineBannerDefaults {
    /** [InlineBannerColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): InlineBannerColors = InlineBannerColors(containerColor, contentColor)
}

/** Container, content, accent (icon and text actions) and border color of a banner style in a tone. */
private data class BannerColors(
    val container: Color,
    val content: Color,
    val accent: Color,
    val border: Color,
)

private fun BannerStyle.colors(
    tone: StatusTone,
    scheme: ColorScheme,
    extended: ExtendedColors,
): BannerColors {
    val toneColors = tone.colors(scheme, extended)
    val neutral = tone == StatusTone.Neutral
    val border = if (neutral) scheme.outline else toneColors.accent
    return when (this) {
        BannerStyle.Tonal -> BannerColors(toneColors.container, toneColors.onContainer, if (neutral) scheme.onSurfaceVariant else toneColors.accent, border)
        BannerStyle.Outlined -> BannerColors(scheme.surface, scheme.onSurface, toneColors.accent, border)
        BannerStyle.Filled -> BannerColors(toneColors.color, toneColors.on, toneColors.on, border)
    }
}

private val IconSize = 24.dp
private val CloseIconSize = 20.dp
private val TouchTarget = 48.dp
private const val CLOSE_ALPHA = 0.8f

/**
 * A message that stays in the layout until dealt with: an offline notice, a failed sync, a trial ending. [tone] picks
 * the colors (StatusTone), [style] how strong they are. Actions show as text buttons; [dismissible] adds a close
 * button that calls [onDismiss]. Screen readers announce it when it appears.
 */
@Composable
fun InlineBanner(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    tone: StatusTone = StatusTone.Neutral,
    style: BannerStyle = BannerStyle.Tonal,
    icon: Painter? = null,
    primaryActionLabel: String? = null,
    onPrimaryActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null,
    dismissible: Boolean = false,
    onDismiss: () -> Unit = {},
    colors: InlineBannerColors = InlineBannerDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
    border: BorderStroke? = null,
) {
    val resolved = style.colors(tone, MaterialTheme.colorScheme, AppTheme.extendedColors)
    val content = colors.contentColor.takeOrElse { resolved.content }
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = shape ?: ShapeTokens.Medium,
        color = colors.containerColor.takeOrElse { resolved.container },
        contentColor = content,
        border = border ?: if (style == BannerStyle.Outlined) BorderStroke(DefaultBorderWidth, resolved.border) else null,
    ) {
        val titleStyle = MaterialTheme.typography.titleSmall
        val messageStyle = textStyle ?: MaterialTheme.typography.bodyMedium
        val firstLine = lineHeight(if (title != null) titleStyle else messageStyle)
        val hasActions = primaryActionLabel != null || secondaryActionLabel != null
        Box {
            // The touch target of an action is a little higher than the button, so there is less space to add around it.
            Column(Modifier.padding(start = Spacing.L, top = Spacing.L, end = Spacing.L, bottom = if (hasActions) Spacing.M else Spacing.L)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    icon?.let { Icon(it, contentDescription = null, tint = resolved.accent, modifier = Modifier.centerBeside(firstLine, IconSize).size(IconSize)) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        title?.let { Text(it, style = titleStyle) }
                        Text(message, style = messageStyle)
                    }
                    if (dismissible) Spacer(Modifier.width(CloseIconSize))
                }
                if (hasActions) {
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.End)) {
                        BannerAction(secondaryActionLabel, onSecondaryActionClick, resolved.accent)
                        BannerAction(primaryActionLabel, onPrimaryActionClick, resolved.accent)
                    }
                }
            }
            if (dismissible) CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).centerBeside(firstLine, CloseIconSize))
        }
    }
}

/** The icon is in the corner of the text; the touch target around it reaches into the padding of the banner. */
@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier) {
    IconButton(onClick = onClick, modifier = modifier.padding(Spacing.L - (TouchTarget - CloseIconSize) / 2).size(TouchTarget)) {
        Icon(
            AppIcons.Close,
            contentDescription = stringResource(Res.string.cd_dismiss),
            modifier = Modifier.size(CloseIconSize),
            tint = LocalContentColor.current.copy(alpha = CLOSE_ALPHA),
        )
    }
}

@Composable
private fun BannerAction(
    label: String?,
    onClick: (() -> Unit)?,
    color: Color,
) {
    if (label != null) BoxButton(text = label, onClick = onClick ?: {}, style = ButtonStyle.Text, colors = BoxButtonDefaults.colors(contentColor = color))
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun InlineBannerTonesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        StatusTone.entries.forEach { InlineBanner(message = "$it: changes sync when you're back online.", tone = it, icon = AppIcons.Info) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun InlineBannerStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        BannerStyle.entries.forEach { style ->
            InlineBanner(
                title = "You're offline",
                message = "Changes sync when you're back online.",
                tone = StatusTone.Warning,
                style = style,
                icon = AppIcons.CloudOff,
                primaryActionLabel = "Retry",
                secondaryActionLabel = "Details",
                dismissible = true,
            )
        }
    }
}