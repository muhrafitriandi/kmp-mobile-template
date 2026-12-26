package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_step_current
import com.yandey.kmplate.core.designsystem.generated.resources.common_step_done
import com.yandey.kmplate.core.designsystem.generated.resources.common_step_upcoming
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Numbered markers, plain dots, or each step's icon. Done steps show a check in every style but Dots. */
enum class StepIndicatorStyle { Numbered, Dots, Icons }

/**
 * One step of a StepIndicator; [icon] shows with [StepIndicatorStyle.Icons].
 *
 * @property label The step's name, shown under its marker.
 * @property icon The step's icon in the `Icons` style, or null for its number.
 */
@Immutable
data class StepItem(
    val label: String,
    val icon: Painter? = null,
)

/**
 * Color overrides for [StepIndicator]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property activeColor The active color.
 * @property completedColor The completed color.
 * @property inactiveColor The inactive color.
 */
@Immutable
data class StepIndicatorColors(
    val activeColor: Color = Color.Unspecified,
    val completedColor: Color = Color.Unspecified,
    val inactiveColor: Color = Color.Unspecified,
)

/** Default values for [StepIndicator]. */
object StepIndicatorDefaults {
    /** [StepIndicatorColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        activeColor: Color = Color.Unspecified,
        completedColor: Color = Color.Unspecified,
        inactiveColor: Color = Color.Unspecified,
    ): StepIndicatorColors = StepIndicatorColors(activeColor, completedColor, inactiveColor)
}

/** Where a step or event is relative to the current one. Shared by StepIndicator and Timeline. */
internal enum class StepState { Done, Current, Upcoming }

internal fun stepState(index: Int, current: Int): StepState = when {
    index < current -> StepState.Done
    index == current -> StepState.Current
    else -> StepState.Upcoming
}

@Composable
internal fun StepState.label(): String = stringResource(
    when (this) {
        StepState.Done -> Res.string.common_step_done
        StepState.Current -> Res.string.common_step_current
        StepState.Upcoming -> Res.string.common_step_upcoming
    },
)

/** A round marker: filled in [color], or a ring of it when not [filled]. */
@Composable
internal fun StepCircle(
    size: Dp,
    color: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val fill = if (filled) Modifier.background(color, CircleShape) else Modifier.border(MarkerRingWidth, color, CircleShape)
    Box(modifier.size(size).then(fill), contentAlignment = Alignment.Center) { content() }
}

internal val MarkerRingWidth = 2.dp
private val DefaultMarkerSize = 28.dp
private val DefaultConnectorThickness = 2.dp
private val DotMinSize = 8.dp
private val VerticalConnectorLength = 24.dp
private val MinStepGap = Spacing.L
private const val DOT_FRACTION = 0.4f
private const val GLYPH_FRACTION = 0.6f
private const val NUMBER_FRACTION = 0.45f

private data class StepLook(
    val style: StepIndicatorStyle,
    val marker: Dp,
    val line: Dp,
    val active: Color,
    val completed: Color,
    val inactive: Color,
) {
    /** The diameter of the circle that is drawn: a dot is smaller than a marker with a number or an icon. */
    val circle: Dp get() = if (style == StepIndicatorStyle.Dots) maxOf(DotMinSize, marker * DOT_FRACTION) else marker

    /** The line after step [index]: done up to the current step. */
    fun connector(index: Int, current: Int) = if (index < current) completed else inactive

    fun color(state: StepState) = when (state) {
        StepState.Done -> completed
        StepState.Current -> active
        StepState.Upcoming -> inactive
    }
}

/**
 * Where the person is in a multi-step flow, like checkout or onboarding: [steps] in order, [currentStep] the one in
 * progress (earlier ones are done). Each step announces its state to screen readers.
 */
@Composable
fun StepIndicator(
    steps: List<StepItem>,
    currentStep: Int,
    modifier: Modifier = Modifier,
    style: StepIndicatorStyle = StepIndicatorStyle.Numbered,
    orientation: Orientation = Orientation.Horizontal,
    showLabels: Boolean = true,
    colors: StepIndicatorColors = StepIndicatorDefaults.colors(),
    markerSize: Dp = Dp.Unspecified,
    connectorThickness: Dp = Dp.Unspecified,
) {
    if (steps.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val current = currentStep.coerceIn(0, steps.lastIndex)
    val look = StepLook(
        style = style,
        marker = markerSize.takeOrElse { DefaultMarkerSize },
        line = connectorThickness.takeOrElse { DefaultConnectorThickness },
        active = colors.activeColor.takeOrElse { scheme.primary },
        completed = colors.completedColor.takeOrElse { scheme.primary },
        inactive = colors.inactiveColor.takeOrElse { scheme.outlineVariant },
    )
    if (orientation == Orientation.Horizontal) {
        HorizontalSteps(steps, current, showLabels, look, modifier)
    } else {
        Column(modifier) {
            steps.forEachIndexed { index, step ->
                val state = stepState(index, current)
                val stateText = state.label()
                Row(Modifier.semantics(mergeDescendants = true) { stateDescription = stateText }, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    val style = state.labelStyle()
                    val labelLine = if (showLabels) lineHeight(style) else 0.dp
                    val markerRow = maxOf(look.circle, labelLine)
                    Column(Modifier.width(look.marker), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(markerRow), contentAlignment = Alignment.Center) { StepMarker(index, step, state, look) }
                        if (index < steps.lastIndex) {
                            Box(Modifier.padding(vertical = Spacing.Xs).width(look.line).height(VerticalConnectorLength).background(look.connector(index, current)))
                        }
                    }
                    if (showLabels) StepLabel(step.label, state, Modifier.centerFirstLine(markerRow, labelLine))
                }
            }
        }
    }
}

@Composable
private fun HorizontalSteps(
    steps: List<StepItem>,
    current: Int,
    showLabels: Boolean,
    look: StepLook,
    modifier: Modifier,
) {
    val content: @Composable () -> Unit = {
        steps.forEachIndexed { index, step ->
            val state = stepState(index, current)
            val stateText = state.label()
            Column(Modifier.semantics(mergeDescendants = true) { stateDescription = stateText }, horizontalAlignment = Alignment.CenterHorizontally) {
                StepMarker(index, step, state, look)
                if (showLabels) StepLabel(step.label, state, Modifier.padding(top = Spacing.S).shrinkTogether(listOf(step.label), state.labelStyle()))
            }
        }
    }
    val connectors: @Composable () -> Unit = {
        repeat(steps.lastIndex) { index -> Box(Modifier.background(look.connector(index, current))) }
    }
    Layout(listOf(content, connectors), modifier.fillMaxWidth(), remember(look) { HorizontalStepsLayout(look) })
}

/**
 * Markers at even distances with a connector from each to the next, and the labels below. Large labels share the line: each
 * gives up the same part of its width.
 */
private class HorizontalStepsLayout(private val look: StepLook) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val (steps, connectors) = measurables
        val widths = steps.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val gap = MinStepGap.roundToPx()
        val total = if (constraints.hasBoundedWidth) constraints.maxWidth else widths.sum() + gap * connectors.size
        val part = ((total - gap * connectors.size) / widths.sum().toFloat()).coerceIn(0f, 1f)
        val placedSteps = steps.mapIndexed { index, step -> step.measure(Constraints(maxWidth = (widths[index] * part).toInt())) }
        val centers = stepCenters(placedSteps.map { it.width }, total, gap)
        val connectorStart = (look.circle / 2 + Spacing.Xs).roundToPx()
        val placedConnectors = connectors.mapIndexed { index, connector ->
            val length = centers[index + 1] - centers[index] - connectorStart * 2
            connector.measure(Constraints.fixed(length.coerceAtLeast(0), look.line.roundToPx()))
        }
        return layout(total, placedSteps.maxOf { it.height }) {
            placedSteps.forEachIndexed { index, step -> step.placeRelative(centers[index] - step.width / 2, 0) }
            placedConnectors.forEachIndexed { index, line -> line.placeRelative(centers[index] + connectorStart, ((look.circle - look.line) / 2).roundToPx()) }
        }
    }
}

/**
 * The center of each step on a line of [total] pixels, the first and last step at its ends: at even distances, or, when a long
 * label would come closer than [gap] to the next one, with the same space between the labels.
 */
internal fun stepCenters(
    widths: List<Int>,
    total: Int,
    gap: Int,
): List<Int> {
    val first = widths.first() / 2
    val last = total - widths.last() + widths.last() / 2
    val even = widths.indices.map { first + (last - first) * it / widths.lastIndex.coerceAtLeast(1) }
    val fits = (1..widths.lastIndex).all { even[it] - even[it - 1] >= (widths[it - 1] + widths[it] + 1) / 2 + gap }
    val free = (total - widths.sum()).coerceAtLeast(0)
    return if (fits) even else widths.indices.map { widths.take(it).sum() + free * it / widths.lastIndex + widths[it] / 2 }
}

/** The step in progress has the larger label. */
@Composable
private fun StepState.labelStyle(): TextStyle = if (this == StepState.Current) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium

@Composable
private fun StepMarker(
    index: Int,
    step: StepItem,
    state: StepState,
    look: StepLook,
) {
    val scheme = MaterialTheme.colorScheme
    val dotOnly = look.style == StepIndicatorStyle.Dots
    val filled = state != StepState.Upcoming
    val onMarker = if (filled) scheme.onPrimary else scheme.onSurfaceVariant
    val glyph = look.marker * GLYPH_FRACTION
    StepCircle(look.circle, look.color(state), filled) {
        when {
            dotOnly -> Unit
            state == StepState.Done -> Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(glyph), tint = scheme.onPrimary)
            look.style == StepIndicatorStyle.Icons && step.icon != null -> Icon(step.icon, contentDescription = null, modifier = Modifier.size(glyph), tint = onMarker)
            else -> MarkText("${index + 1}", look.marker * NUMBER_FRACTION, color = onMarker)
        }
    }
}

@Composable
private fun StepLabel(
    label: String,
    state: StepState,
    modifier: Modifier = Modifier,
) {
    Text(
        label,
        modifier = modifier,
        color = if (state == StepState.Current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        style = state.labelStyle(),
    )
}

private val SampleSteps
    @Composable get() = listOf(
        StepItem("Cart", AppIcons.ShoppingCart),
        StepItem("Address", AppIcons.Home),
        StepItem("Payment", AppIcons.Lock),
        StepItem("Review", AppIcons.Visibility),
    )

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StepIndicatorStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        StepIndicatorStyle.entries.forEach { StepIndicator(steps = SampleSteps, currentStep = 2, style = it) }
        StepIndicator(steps = SampleSteps, currentStep = 1, showLabels = false)
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StepIndicatorVerticalPreview() {
    StepIndicator(steps = SampleSteps, currentStep = 1, modifier = Modifier.padding(Spacing.L), orientation = Orientation.Vertical, style = StepIndicatorStyle.Icons)
}