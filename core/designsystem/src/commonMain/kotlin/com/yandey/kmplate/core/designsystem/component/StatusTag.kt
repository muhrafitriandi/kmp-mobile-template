package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Filled = the tone's solid color, Tonal = its container, Outlined = a border in the tone's accent and no fill. */
enum class TagStyle { Filled, Tonal, Outlined }

/** The tag's height and text size. */
enum class TagSize { Small, Medium }

/** What sits before the label: nothing, a dot in the accent color, or an icon (the tone's own when none is given). */
enum class TagLeading { None, Dot, Icon }

/**
 * Color overrides for [StatusTag]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class StatusTagColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [StatusTag]. */
object StatusTagDefaults {
    /** [StatusTagColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): StatusTagColors = StatusTagColors(containerColor, contentColor)
}

/** `spec.tokens.sizes` of StatusTag. */
internal data class TagSizeTokens(
    val height: Dp,
    val padding: Dp,
    val textStyle: (Typography) -> TextStyle,
    val iconSize: Dp,
)

internal val TagSize.tokens: TagSizeTokens
    get() = when (this) {
        TagSize.Small -> TagSizeTokens(20.dp, 6.dp, Typography::labelSmall, 14.dp)
        TagSize.Medium -> TagSizeTokens(28.dp, 10.dp, Typography::labelMedium, 16.dp)
    }

/** Container, content, accent (dot and icon) and border of a tag style in a tone (components.js `toneColors`). */
internal data class TagColors(
    val container: Color,
    val content: Color,
    val accent: Color,
    val border: Color,
)

internal fun TagStyle.colors(
    tone: StatusTone,
    scheme: ColorScheme,
    extended: ExtendedColors,
): TagColors {
    val toneColors = tone.colors(scheme, extended)
    val border = if (tone == StatusTone.Neutral) scheme.outline else toneColors.accent
    return when (this) {
        TagStyle.Filled -> TagColors(toneColors.color, toneColors.on, toneColors.on, border)
        TagStyle.Tonal -> TagColors(toneColors.container, toneColors.onContainer, toneColors.accent, border)
        TagStyle.Outlined -> TagColors(Color.Transparent, toneColors.accent, toneColors.accent, border)
    }
}

private val TagShape = RoundedCornerShape(6.dp)
private val TagDotSize = 6.dp
internal val TagSpacing = 6.dp

/**
 * A small read-only label for a state: Paid, Pending, Failed, Beta. [tone] carries the meaning, [style] the emphasis.
 * [leading] adds a dot or an icon ([icon], or the tone's own) before the text.
 */
@Composable
fun StatusTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.Neutral,
    style: TagStyle = TagStyle.Tonal,
    size: TagSize = TagSize.Medium,
    leading: TagLeading = TagLeading.None,
    icon: Painter? = null,
    colors: StatusTagColors = StatusTagDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
    border: BorderStroke? = null,
) {
    val resolved = style.colors(tone, MaterialTheme.colorScheme, AppTheme.extendedColors)
    val tokens = size.tokens
    Surface(
        modifier = modifier,
        shape = shape ?: TagShape,
        color = colors.containerColor.takeOrElse { resolved.container },
        contentColor = colors.contentColor.takeOrElse { resolved.content },
        border = border ?: if (style == TagStyle.Outlined) BorderStroke(DefaultBorderWidth, resolved.border) else null,
    ) {
        Row(
            Modifier.heightIn(min = tokens.height).padding(horizontal = tokens.padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TagSpacing),
        ) {
            when (leading) {
                TagLeading.Dot -> Box(Modifier.size(TagDotSize).background(resolved.accent, CircleShape))
                TagLeading.Icon -> Icon(icon ?: tone.icon, contentDescription = null, modifier = Modifier.size(tokens.iconSize), tint = resolved.accent)
                TagLeading.None -> Unit
            }
            Text(text, style = textStyle ?: tokens.textStyle(MaterialTheme.typography), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatusTagTonesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TagStyle.entries.forEach { style ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                StatusTone.entries.forEach { tone -> StatusTag(text = tone.name, tone = tone, style = style) }
            }
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatusTagLeadingAndSizesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TagSize.entries.forEach { size ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                StatusTag(text = "Paid", tone = StatusTone.Success, size = size, leading = TagLeading.Dot)
                StatusTag(text = "Failed", tone = StatusTone.Error, size = size, leading = TagLeading.Icon)
                StatusTag(text = "Sale", tone = StatusTone.Brand, size = size, leading = TagLeading.Icon, icon = AppIcons.LocalOffer)
            }
        }
    }
}