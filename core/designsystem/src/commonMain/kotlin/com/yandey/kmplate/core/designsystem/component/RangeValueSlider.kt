package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlin.math.roundToInt

/**
 * Color overrides for [RangeValueSlider]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property activeTrackColor The active track color.
 * @property inactiveTrackColor The inactive track color.
 * @property thumbColor The thumb color.
 */
@Immutable
public data class RangeValueSliderColors(
    val activeTrackColor: Color = Color.Unspecified,
    val inactiveTrackColor: Color = Color.Unspecified,
    val thumbColor: Color = Color.Unspecified,
)

/** Default values for [RangeValueSlider]. */
public object RangeValueSliderDefaults {
    /** [RangeValueSliderColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        activeTrackColor: Color = Color.Unspecified,
        inactiveTrackColor: Color = Color.Unspecified,
        thumbColor: Color = Color.Unspecified,
    ): RangeValueSliderColors = RangeValueSliderColors(activeTrackColor, inactiveTrackColor, thumbColor)
}

/** Picks a start and end value from [valueRange], like a price filter (M3 Expressive RangeSlider). Same options as ValueSlider. */
@Composable
public fun RangeValueSlider(
    value: IntRange,
    onValueChange: (IntRange) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    showValueLabel: Boolean = false,
    trackSize: ComponentSize = ComponentSize.ExtraSmall,
    enabled: Boolean = true,
    colors: RangeValueSliderColors = RangeValueSliderDefaults.colors(),
    valueRange: IntRange = 0..100,
) {
    val sliderColors = sliderColors(colors.activeTrackColor, colors.inactiveTrackColor, colors.thumbColor)
    val startInteraction = remember { MutableInteractionSource() }
    val endInteraction = remember { MutableInteractionSource() }
    RangeSlider(
        value = value.first.toFloat()..value.last.toFloat(),
        onValueChange = { onValueChange(it.start.roundToInt()..it.endInclusive.roundToInt()) },
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
        colors = sliderColors,
        startInteractionSource = startInteraction,
        endInteractionSource = endInteraction,
        steps = steps,
        startThumb = { SliderHandle(startInteraction, sliderColors, enabled, trackSize, value.first.takeIf { showValueLabel }) },
        endThumb = { SliderHandle(endInteraction, sliderColors, enabled, trackSize, value.last.takeIf { showValueLabel }) },
        track = { SliderDefaults.Track(rangeSliderState = it, modifier = Modifier.height(trackSize.sliderTrackHeight), enabled = enabled, colors = sliderColors) },
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun RangeValueSliderStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        RangeValueSlider(value = 20..80, onValueChange = {})
        RangeValueSlider(value = 20..60, onValueChange = {}, trackSize = ComponentSize.Medium, showValueLabel = true)
        RangeValueSlider(value = 30..70, onValueChange = {}, steps = 9)
        RangeValueSlider(value = 10..40, onValueChange = {}, enabled = false)
    }
}