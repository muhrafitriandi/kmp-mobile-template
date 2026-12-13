package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Indicator and track colors of a ProgressBar.
 *
 * @property color The main color.
 * @property trackColor The track color.
 */
@Immutable
public data class ProgressBarColors(
    val color: Color = Color.Unspecified,
    val trackColor: Color = Color.Unspecified,
)

/** Default values for [ProgressBar]. */
public object ProgressBarDefaults {
    /** [ProgressBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(color: Color = Color.Unspecified, trackColor: Color = Color.Unspecified): ProgressBarColors = ProgressBarColors(color, trackColor)
}

/**
 * The progress of a task along a line (M3 LinearProgressIndicator / LinearWavyProgressIndicator). [progress] runs
 * from 0 to 1; with [determinate] = false the bar loops because the amount isn't known. [wavy] is the Expressive wave.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ProgressBar(
    modifier: Modifier = Modifier,
    determinate: Boolean = true,
    progress: Float = 0f,
    wavy: Boolean = false,
    colors: ProgressBarColors = ProgressBarDefaults.colors(),
    thickness: Dp = Dp.Unspecified,
    gapSize: Dp = Dp.Unspecified,
) {
    val value = { progress.coerceIn(0f, 1f) }
    if (wavy) {
        val color = colors.color.takeOrElse { WavyProgressIndicatorDefaults.indicatorColor }
        val track = colors.trackColor.takeOrElse { WavyProgressIndicatorDefaults.trackColor }
        val gap = gapSize.takeOrElse { WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize }
        val stroke = if (thickness.isSpecified) {
            Stroke(width = with(LocalDensity.current) { thickness.toPx() }, cap = StrokeCap.Round)
        } else {
            WavyProgressIndicatorDefaults.linearIndicatorStroke
        }
        if (determinate) {
            LinearWavyProgressIndicator(value, modifier, color, track, stroke, stroke, gap)
        } else {
            LinearWavyProgressIndicator(modifier, color, track, stroke, stroke, gap)
        }
    } else {
        val color = colors.color.takeOrElse { ProgressIndicatorDefaults.linearColor }
        val track = colors.trackColor.takeOrElse { ProgressIndicatorDefaults.linearTrackColor }
        val gap = gapSize.takeOrElse { ProgressIndicatorDefaults.LinearIndicatorTrackGapSize }
        val sized = if (thickness.isSpecified) modifier.height(thickness) else modifier
        if (determinate) {
            LinearProgressIndicator(value, sized, color, track, ProgressIndicatorDefaults.LinearStrokeCap, gap)
        } else {
            LinearProgressIndicator(sized, color, track, ProgressIndicatorDefaults.LinearStrokeCap, gap)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ProgressBarStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        ProgressBar(Modifier.fillMaxWidth(), progress = 0f)
        ProgressBar(Modifier.fillMaxWidth(), progress = 0.6f)
        ProgressBar(Modifier.fillMaxWidth(), progress = 1f)
        ProgressBar(Modifier.fillMaxWidth(), determinate = false)
        ProgressBar(Modifier.fillMaxWidth(), progress = 0.6f, wavy = true)
        ProgressBar(Modifier.fillMaxWidth(), determinate = false, wavy = true)
        ProgressBar(Modifier.fillMaxWidth(), progress = 0.4f, thickness = Spacing.S, gapSize = Spacing.Xs)
    }
}