package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlin.math.roundToInt
import androidx.compose.material3.Slider as M3Slider

/**
 * Color overrides for [ValueSlider]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property activeTrackColor The active track color.
 * @property inactiveTrackColor The inactive track color.
 * @property thumbColor The thumb color.
 */
@Immutable
public data class ValueSliderColors(
    val activeTrackColor: Color = Color.Unspecified,
    val inactiveTrackColor: Color = Color.Unspecified,
    val thumbColor: Color = Color.Unspecified,
)

/** Default values for [ValueSlider]. */
public object ValueSliderDefaults {
    /** [ValueSliderColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        activeTrackColor: Color = Color.Unspecified,
        inactiveTrackColor: Color = Color.Unspecified,
        thumbColor: Color = Color.Unspecified,
    ): ValueSliderColors = ValueSliderColors(activeTrackColor, inactiveTrackColor, thumbColor)
}

/**
 * Picks one whole value from [valueRange], like volume or brightness (M3 Expressive Slider). [steps] > 0 snaps to that
 * many stops between the ends; [trackSize] picks the track thickness; [showValueLabel] shows the value above the handle.
 */
@Composable
public fun ValueSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    showValueLabel: Boolean = false,
    trackSize: ComponentSize = ComponentSize.ExtraSmall,
    enabled: Boolean = true,
    colors: ValueSliderColors = ValueSliderDefaults.colors(),
    valueRange: IntRange = 0..100,
) {
    val sliderColors = sliderColors(colors.activeTrackColor, colors.inactiveTrackColor, colors.thumbColor)
    val interactionSource = remember { MutableInteractionSource() }
    M3Slider(
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        modifier = modifier,
        enabled = enabled,
        colors = sliderColors,
        interactionSource = interactionSource,
        steps = steps,
        valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
        thumb = { SliderHandle(interactionSource, sliderColors, enabled, trackSize, value.takeIf { showValueLabel }) },
        track = { SliderDefaults.Track(sliderState = it, modifier = Modifier.height(trackSize.sliderTrackHeight), enabled = enabled, colors = sliderColors) },
    )
}

@Composable
internal fun sliderColors(
    active: Color,
    inactive: Color,
    thumb: Color,
): SliderColors = SliderDefaults.colors(thumbColor = thumb, activeTrackColor = active, inactiveTrackColor = inactive)

/** The Expressive vertical handle, `max(44, track + 16)` dp tall, with an optional value label floating above it. */
@Composable
internal fun SliderHandle(
    interactionSource: MutableInteractionSource,
    colors: SliderColors,
    enabled: Boolean,
    trackSize: ComponentSize,
    label: Int?,
) {
    val handleHeight = maxOf(MinHandleHeight, trackSize.sliderTrackHeight + HandleOverhang)
    Box(contentAlignment = Alignment.Center) {
        SliderDefaults.Thumb(interactionSource = interactionSource, colors = colors, enabled = enabled, thumbSize = DpSize(HandleWidth, handleHeight))
        if (label != null) {
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = ShapeTokens.Full,
                modifier = Modifier.floatAbove(handleHeight / 2 + Spacing.Xs),
            ) {
                Text(label.toString(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs))
            }
        }
    }
}

/** Takes no space in the layout and draws the content centred, [gap] above the parent's centre. */
private fun Modifier.floatAbove(gap: Dp) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(-placeable.width / 2, -gap.roundToPx() - placeable.height) }
}

/** `spec.tokens.trackHeights` of ValueSlider / RangeValueSlider. */
internal val ComponentSize.sliderTrackHeight: Dp
    get() = when (this) {
        ComponentSize.ExtraSmall -> 16.dp
        ComponentSize.Small -> 24.dp
        ComponentSize.Medium -> 40.dp
        ComponentSize.Large -> 56.dp
        ComponentSize.ExtraLarge -> 96.dp
    }

private val MinHandleHeight = 44.dp
private val HandleOverhang = 16.dp
private val HandleWidth = 4.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ValueSliderStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        ComponentSize.entries.forEach { ValueSlider(value = 40, onValueChange = {}, trackSize = it) }
        ValueSlider(value = 60, onValueChange = {}, steps = 4, showValueLabel = true)
        ValueSlider(value = 30, onValueChange = {}, enabled = false)
    }
}