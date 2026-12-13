package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors

/** The meaning of a status component's colors, shared by every status component (InlineBanner, StatusTag). */
enum class StatusTone { Neutral, Info, Success, Warning, Error, Brand }

/** `spec.tokens.tones`: the solid pair (color/on), the container pair and the accent used for icons and text actions. */
data class ToneColors(
    val color: Color,
    val on: Color,
    val container: Color,
    val onContainer: Color,
    val accent: Color,
)

/** The [ToneColors] of this tone in the current [scheme] and [extended] colors. */
fun StatusTone.colors(scheme: ColorScheme, extended: ExtendedColors): ToneColors = with(scheme) {
    when (this@colors) {
        StatusTone.Neutral -> ToneColors(inverseSurface, inverseOnSurface, surfaceContainerHighest, onSurfaceVariant, onSurfaceVariant)
        StatusTone.Info -> with(extended) { ToneColors(info, onInfo, infoContainer, onInfoContainer, info) }
        StatusTone.Success -> with(extended) { ToneColors(success, onSuccess, successContainer, onSuccessContainer, success) }
        StatusTone.Warning -> with(extended) { ToneColors(warning, onWarning, warningContainer, onWarningContainer, warning) }
        StatusTone.Error -> ToneColors(error, onError, errorContainer, onErrorContainer, error)
        StatusTone.Brand -> ToneColors(primary, onPrimary, primaryContainer, onPrimaryContainer, primary)
    }
}

/** `spec.tokens.tones.<tone>.icon`: the icon a status component shows when the caller gives none. */
internal val StatusTone.icon: Painter
    @Composable get() = when (this) {
        StatusTone.Neutral, StatusTone.Info -> AppIcons.Info
        StatusTone.Success -> AppIcons.CheckCircle
        StatusTone.Warning -> AppIcons.Warning
        StatusTone.Error -> AppIcons.Error
        StatusTone.Brand -> AppIcons.Star
    }