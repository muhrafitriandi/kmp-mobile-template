package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Indicator and track colors of a ProgressRing.
 *
 * @property color The main color.
 * @property trackColor The track color.
 */
@Immutable
public data class ProgressRingColors(
    val color: Color = Color.Unspecified,
    val trackColor: Color = Color.Unspecified,
)

/** Default values for [ProgressRing]. */
public object ProgressRingDefaults {
    /** [ProgressRingColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(color: Color = Color.Unspecified, trackColor: Color = Color.Unspecified): ProgressRingColors = ProgressRingColors(color, trackColor)
}

/**
 * The progress of a task around a circle (M3 CircularProgressIndicator / CircularWavyProgressIndicator). [progress]
 * runs from 0 to 1; with [determinate] = false it spins because the amount isn't known. Size it with
 * `Modifier.size(...)` (40 dp by default).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ProgressRing(
    modifier: Modifier = Modifier,
    determinate: Boolean = true,
    progress: Float = 0f,
    wavy: Boolean = false,
    colors: ProgressRingColors = ProgressRingDefaults.colors(),
    thickness: Dp = Dp.Unspecified,
) {
    val value = { progress.coerceIn(0f, 1f) }
    if (wavy) {
        val color = colors.color.takeOrElse { WavyProgressIndicatorDefaults.indicatorColor }
        val track = colors.trackColor.takeOrElse { WavyProgressIndicatorDefaults.trackColor }
        val stroke = if (thickness.isSpecified) {
            Stroke(width = with(LocalDensity.current) { thickness.toPx() }, cap = StrokeCap.Round)
        } else {
            WavyProgressIndicatorDefaults.circularIndicatorStroke
        }
        if (determinate) {
            CircularWavyProgressIndicator(value, modifier, color, track, stroke, stroke)
        } else {
            CircularWavyProgressIndicator(modifier, color, track, stroke, stroke)
        }
    } else {
        val color = colors.color.takeOrElse { ProgressIndicatorDefaults.circularColor }
        val strokeWidth = thickness.takeOrElse { ProgressIndicatorDefaults.CircularStrokeWidth }
        if (determinate) {
            val track = colors.trackColor.takeOrElse { ProgressIndicatorDefaults.circularDeterminateTrackColor }
            CircularProgressIndicator(value, modifier, color, strokeWidth, track, ProgressIndicatorDefaults.CircularDeterminateStrokeCap)
        } else {
            val track = colors.trackColor.takeOrElse { ProgressIndicatorDefaults.circularIndeterminateTrackColor }
            CircularProgressIndicator(modifier, color, strokeWidth, track, ProgressIndicatorDefaults.CircularIndeterminateStrokeCap)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ProgressRingStatesPreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
        ProgressRing(progress = 0.6f)
        ProgressRing(determinate = false)
        ProgressRing(progress = 0.6f, wavy = true)
        ProgressRing(determinate = false, wavy = true)
        ProgressRing(Modifier.size(72.dp), progress = 0.3f, thickness = Spacing.S)
    }
}