package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.theme.StateOpacity

/** The M3 Expressive size scale shared by buttons and icon buttons. */
public enum class ComponentSize { ExtraSmall, Small, Medium, Large, ExtraLarge }

/** The M3 button emphasis, from most to least: Filled, Tonal, Outlined, Elevated, Text. */
public enum class ButtonStyle { Filled, Tonal, Outlined, Elevated, Text }

/** The M3 icon button emphasis: Standard (no container), Filled, Tonal, Outlined. */
public enum class IconButtonStyle { Standard, Filled, Tonal, Outlined }

/** Icon buttons come in three widths per size (narrow, square, wide). */
public enum class IconButtonWidth { Narrow, Default, Wide }

/**
 * Container and content color overrides. [Color.Unspecified] keeps the style's color.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
public data class ComponentColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** `spec.tokens.sizes` of PillButton / BoxButton. */
internal data class ButtonSizeTokens(
    val height: Dp,
    val iconSize: Dp,
    val padding: Dp,
    val gap: Dp,
    val textStyle: (Typography) -> TextStyle,
    val boxRadius: Dp,
    val pressedRadius: Dp,
)

internal val ButtonMinWidth = 48.dp
internal val DefaultBorderWidth = 1.dp
internal val ElevatedStyleElevation = 1.dp

internal val ComponentSize.buttonTokens: ButtonSizeTokens
    get() = when (this) {
        ComponentSize.ExtraSmall -> ButtonSizeTokens(32.dp, 20.dp, 12.dp, 4.dp, Typography::labelLarge, 12.dp, 8.dp)
        ComponentSize.Small -> ButtonSizeTokens(40.dp, 20.dp, 16.dp, 8.dp, Typography::labelLarge, 12.dp, 8.dp)
        ComponentSize.Medium -> ButtonSizeTokens(56.dp, 24.dp, 24.dp, 8.dp, Typography::titleMedium, 16.dp, 12.dp)
        ComponentSize.Large -> ButtonSizeTokens(96.dp, 32.dp, 48.dp, 12.dp, Typography::headlineSmall, 28.dp, 16.dp)
        ComponentSize.ExtraLarge -> ButtonSizeTokens(136.dp, 40.dp, 64.dp, 16.dp, Typography::headlineLarge, 28.dp, 16.dp)
    }

/** `spec.tokens.sizes` of CircleIconButton / SquareIconButton. */
internal data class IconButtonSizeTokens(
    val height: Dp,
    val iconSize: Dp,
    val narrow: Dp,
    val default: Dp,
    val wide: Dp,
    val boxRadius: Dp,
) {
    fun width(width: IconButtonWidth): Dp = when (width) {
        IconButtonWidth.Narrow -> narrow
        IconButtonWidth.Default -> default
        IconButtonWidth.Wide -> wide
    }

    /** The spec's pressed corner: 60% of the box radius, at least 8 dp. */
    val pressedRadius: Dp get() = maxOf(8.dp, boxRadius * PRESSED_RADIUS_FRACTION)

    private companion object {
        const val PRESSED_RADIUS_FRACTION = 0.6f
    }
}

internal val ComponentSize.iconButtonTokens: IconButtonSizeTokens
    get() = when (this) {
        ComponentSize.ExtraSmall -> IconButtonSizeTokens(32.dp, 20.dp, 28.dp, 32.dp, 40.dp, 12.dp)
        ComponentSize.Small -> IconButtonSizeTokens(40.dp, 24.dp, 32.dp, 40.dp, 52.dp, 12.dp)
        ComponentSize.Medium -> IconButtonSizeTokens(56.dp, 24.dp, 48.dp, 56.dp, 72.dp, 16.dp)
        ComponentSize.Large -> IconButtonSizeTokens(96.dp, 32.dp, 64.dp, 96.dp, 128.dp, 28.dp)
        ComponentSize.ExtraLarge -> IconButtonSizeTokens(136.dp, 40.dp, 104.dp, 136.dp, 184.dp, 28.dp)
    }

/** A container/content pair of a style in one toggle state (`spec.tokens.styles`). */
internal data class StyleColors(
    val container: Color,
    val content: Color,
) {
    fun override(colors: ComponentColors) = StyleColors(colors.containerColor.takeOrElse { container }, colors.contentColor.takeOrElse { content })
}

/** [checked] null = a plain button; true/false = a toggle button in that state. */
internal fun ButtonStyle.colors(scheme: ColorScheme, checked: Boolean?): StyleColors = with(scheme) {
    when (this@colors) {
        ButtonStyle.Filled -> if (checked == false) StyleColors(surfaceContainer, onSurfaceVariant) else StyleColors(primary, onPrimary)
        ButtonStyle.Tonal -> if (checked == true) StyleColors(secondary, onSecondary) else StyleColors(secondaryContainer, onSecondaryContainer)
        ButtonStyle.Outlined -> if (checked == true) StyleColors(inverseSurface, inverseOnSurface) else StyleColors(Color.Transparent, onSurfaceVariant)
        ButtonStyle.Elevated -> if (checked == true) StyleColors(primary, onPrimary) else StyleColors(surfaceContainerLow, primary)
        ButtonStyle.Text -> if (checked == true) StyleColors(primary, onPrimary) else StyleColors(Color.Transparent, primary)
    }
}

internal fun IconButtonStyle.colors(scheme: ColorScheme, checked: Boolean?): StyleColors = with(scheme) {
    when (this@colors) {
        IconButtonStyle.Standard -> StyleColors(Color.Transparent, if (checked == true) primary else onSurfaceVariant)
        IconButtonStyle.Filled -> if (checked == false) StyleColors(surfaceContainer, onSurfaceVariant) else StyleColors(primary, onPrimary)
        IconButtonStyle.Tonal -> if (checked == true) StyleColors(secondary, onSecondary) else StyleColors(secondaryContainer, onSecondaryContainer)
        IconButtonStyle.Outlined -> if (checked == true) StyleColors(inverseSurface, inverseOnSurface) else StyleColors(Color.Transparent, onSurfaceVariant)
    }
}

/** M3 disabled colors: a transparent container stays transparent. */
internal fun ColorScheme.disabledContainer(container: Color): Color =
    if (container == Color.Transparent) Color.Transparent else onSurface.copy(alpha = StateOpacity.DISABLED_CONTAINER)

internal fun ColorScheme.disabledContent(): Color = onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT)

/** The outlined styles' 1 dp outlineVariant border (spec `border: true`); other styles have none. */
internal fun ColorScheme.styleBorder(outlined: Boolean, enabled: Boolean): BorderStroke? =
    if (outlined) BorderStroke(DefaultBorderWidth, if (enabled) outlineVariant else onSurface.copy(alpha = StateOpacity.DISABLED_CONTAINER)) else null