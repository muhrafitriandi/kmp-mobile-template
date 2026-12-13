package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_presence_away
import com.yandey.kmplate.core.designsystem.generated.resources.common_presence_busy
import com.yandey.kmplate.core.designsystem.generated.resources.common_presence_offline
import com.yandey.kmplate.core.designsystem.generated.resources.common_presence_online
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** What the avatar shows: the person's initials, their photo ([image]), or a generic person icon. */
public enum class AvatarContent { Initials, Image, Icon }

/** The avatar's outline: a circle, a rounded square or a square. */
public enum class AvatarShape { Circle, Rounded, Square }

/** The presence dot at the bottom end; None hides it. */
public enum class PresenceStatus { None, Online, Away, Busy, Offline }

/**
 * Color overrides for [Avatar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
public data class AvatarColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [Avatar]. */
public object AvatarDefaults {
    /** [AvatarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): AvatarColors = AvatarColors(containerColor, contentColor)
}

/** `spec.tokens.sizes` of Avatar: the side of the avatar. */
internal val ComponentSize.avatarSize: Dp
    get() = when (this) {
        ComponentSize.ExtraSmall -> 24.dp
        ComponentSize.Small -> 32.dp
        ComponentSize.Medium -> 40.dp
        ComponentSize.Large -> 56.dp
        ComponentSize.ExtraLarge -> 72.dp
    }

/** `spec.tokens.status` of Avatar: the presence dot color, null for [PresenceStatus.None]. */
internal fun PresenceStatus.color(scheme: ColorScheme, extended: ExtendedColors): Color? = when (this) {
    PresenceStatus.None -> null
    PresenceStatus.Online -> extended.success
    PresenceStatus.Away -> extended.warning
    PresenceStatus.Busy -> scheme.error
    PresenceStatus.Offline -> scheme.outline
}

// Proportions of the avatar side, as in the spec's playground.
private const val INITIALS_FRACTION = 0.4f
private const val ICON_FRACTION = 0.6f
private const val ROUNDED_FRACTION = 0.28f
private const val SQUARE_FRACTION = 0.1f
private const val PRESENCE_FRACTION = 0.28f
private val SquareMinRadius = 4.dp
private val PresenceMinSize = 8.dp
private val PresenceRingWidth = 2.dp

private fun AvatarShape.shape(side: Dp): Shape = when (this) {
    AvatarShape.Circle -> CircleShape
    AvatarShape.Rounded -> RoundedCornerShape(side * ROUNDED_FRACTION)
    AvatarShape.Square -> RoundedCornerShape(maxOf(SquareMinRadius, side * SQUARE_FRACTION))
}

/** A text size tied to the avatar's fixed side, so initials don't grow past it with the font scale. */
@Composable
internal fun Dp.fixedSp(): TextUnit = with(LocalDensity.current) { toSp() }

/**
 * A person or account: [initials], a photo ([image]) or a generic icon ([icon], else a person), picked by [content].
 * [status] adds a presence dot that screen readers announce. Give [contentDescription] when the avatar isn't next to
 * the person's name; otherwise it's decorative.
 */
@Composable
public fun Avatar(
    initials: String,
    modifier: Modifier = Modifier,
    content: AvatarContent = AvatarContent.Initials,
    image: Painter? = null,
    icon: Painter? = null,
    contentDescription: String? = null,
    size: ComponentSize = ComponentSize.Medium,
    shape: AvatarShape = AvatarShape.Circle,
    status: PresenceStatus = PresenceStatus.None,
    colors: AvatarColors = AvatarDefaults.colors(),
    border: BorderStroke? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val side = size.avatarSize
    val presence = status.color(scheme, AppTheme.extendedColors)
    val statusText = status.label()
    Box(
        modifier.semantics {
            contentDescription?.let { this.contentDescription = it }
            statusText?.let { stateDescription = it }
        },
    ) {
        Surface(
            Modifier.size(side),
            shape = shape.shape(side),
            color = colors.containerColor.takeOrElse { scheme.primaryContainer },
            contentColor = colors.contentColor.takeOrElse { scheme.onPrimaryContainer },
            border = border,
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    content == AvatarContent.Image && image != null -> Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)

                    content == AvatarContent.Initials -> Text(
                        initials.take(2).uppercase(),
                        fontSize = (side * INITIALS_FRACTION).fixedSp(),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )

                    else -> Icon(icon ?: AppIcons.Person, contentDescription = null, modifier = Modifier.size(side * ICON_FRACTION))
                }
            }
        }
        presence?.let {
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .size(maxOf(PresenceMinSize, side * PRESENCE_FRACTION))
                    .background(it, CircleShape)
                    .border(PresenceRingWidth, scheme.surface, CircleShape),
            )
        }
    }
}

@Composable
private fun PresenceStatus.label(): String? = when (this) {
    PresenceStatus.None -> null
    PresenceStatus.Online -> stringResource(Res.string.common_presence_online)
    PresenceStatus.Away -> stringResource(Res.string.common_presence_away)
    PresenceStatus.Busy -> stringResource(Res.string.common_presence_busy)
    PresenceStatus.Offline -> stringResource(Res.string.common_presence_offline)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun AvatarSizesPreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        ComponentSize.entries.forEach { Avatar(initials = "AL", size = it, status = PresenceStatus.Online) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun AvatarContentAndShapesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            AvatarContent.entries.forEach { Avatar(initials = "GH", content = it, size = ComponentSize.Large) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            AvatarShape.entries.forEach { Avatar(initials = "KJ", shape = it, size = ComponentSize.Large) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PresenceStatus.entries.forEach { Avatar(initials = "MT", status = it, border = BorderStroke(PresenceRingWidth, MaterialTheme.colorScheme.primary)) }
        }
    }
}