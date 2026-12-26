package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlin.math.roundToInt

/** Where the legend goes: hidden, under the bar, or beside it. */
enum class LegendPosition { None, Below, Inline }

/**
 * One part of a UsageBar: its share of the whole (0..1) and its color.
 *
 * @property label The part's name, shown in the legend.
 * @property fraction Its share of the whole bar, 0..1.
 * @property color Its color in the bar and the legend.
 */
@Immutable
data class UsageSegment(
    val label: String,
    val fraction: Float,
    val color: Color,
)

/** Each segment's share, negatives and NaN as 0; scaled down to fit when they add up to more than the whole. */
internal fun segmentFractions(segments: List<UsageSegment>): List<Float> {
    val clean = segments.map { if (it.fraction.isNaN()) 0f else it.fraction.coerceAtLeast(0f) }
    val total = clean.sum()
    return if (total > 1f) clean.map { it / total } else clean
}

internal fun percentLabel(fraction: Float): String = "${(fraction * PERCENT).roundToInt()}%"

private const val PERCENT = 100
private val DefaultThickness = 12.dp
private val DefaultGap = 2.dp
private val DefaultShape = RoundedCornerShape(6.dp)
private val LegendDotSize = 8.dp
private val BarSpacing = 10.dp
private val LegendSpacing = 6.dp
private val LegendItemSpacing = 14.dp

/**
 * How a total splits into parts, like storage, a budget or a data plan: [segments] side by side on a track, what's
 * left shown as the track. Screen readers hear every part with its percentage.
 */
@Composable
fun UsageBar(
    segments: List<UsageSegment>,
    modifier: Modifier = Modifier,
    totalLabel: String? = null,
    legend: LegendPosition = LegendPosition.Below,
    showPercent: Boolean = false,
    thickness: Dp = Dp.Unspecified,
    gap: Dp = Dp.Unspecified,
    shape: Shape? = null,
    trackColor: Color = Color.Unspecified,
) {
    val fractions = segmentFractions(segments)
    val description = segments.zip(fractions).joinToString { (segment, fraction) -> "${segment.label} ${percentLabel(fraction)}" }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BarSpacing)) {
        totalLabel?.let { Text(it, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall) }
        val bar: @Composable (Modifier) -> Unit = { barModifier ->
            Row(
                barModifier.height(thickness.takeOrElse { DefaultThickness })
                    .clip(shape ?: DefaultShape)
                    .background(trackColor.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHighest })
                    .clearAndSetSemantics { contentDescription = description },
                horizontalArrangement = Arrangement.spacedBy(gap.takeOrElse { DefaultGap }),
            ) {
                segments.zip(fractions).forEach { (segment, fraction) ->
                    if (fraction > 0f) Box(Modifier.weight(fraction).fillMaxHeight().background(segment.color))
                }
                val rest = 1f - fractions.sum()
                if (rest > 0f) Spacer(Modifier.weight(rest))
            }
        }
        // The bar already speaks for every part, so the legend is hidden from screen readers.
        when (legend) {
            LegendPosition.Inline -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
                bar(Modifier.weight(1f))
                Column(Modifier.atMostHalf().clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(LegendSpacing)) { LegendItems(segments, fractions, showPercent) }
            }

            LegendPosition.Below -> {
                bar(Modifier.fillMaxWidth())
                FlowRow(
                    Modifier.clearAndSetSemantics {},
                    horizontalArrangement = Arrangement.spacedBy(LegendItemSpacing),
                    verticalArrangement = Arrangement.spacedBy(LegendSpacing),
                ) { LegendItems(segments, fractions, showPercent) }
            }

            LegendPosition.None -> bar(Modifier.fillMaxWidth())
        }
    }
}

/** Leaves the bar beside a legend with long labels at least half of the width. */
private fun Modifier.atMostHalf(): Modifier = layout { measurable, constraints ->
    val legend = measurable.measure(if (constraints.hasBoundedWidth) constraints.copy(maxWidth = constraints.maxWidth / 2) else constraints)
    layout(legend.width, legend.height) { legend.placeRelative(0, 0) }
}

@Composable
private fun LegendItems(
    segments: List<UsageSegment>,
    fractions: List<Float>,
    showPercent: Boolean,
) {
    segments.zip(fractions).forEach { (segment, fraction) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LegendSpacing)) {
            Box(Modifier.size(LegendDotSize).background(segment.color, CircleShape))
            Text(segment.label, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelMedium)
            if (showPercent) Text(percentLabel(fraction), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private val SampleSegments
    @Composable get() = with(MaterialTheme.colorScheme) {
        listOf(
            UsageSegment("Photos", 0.38f, primary),
            UsageSegment("Videos", 0.22f, tertiary),
            UsageSegment("Apps", 0.14f, secondary),
            UsageSegment("Music", 0.08f, AppTheme.extendedColors.info),
            UsageSegment("Other", 0.06f, outline),
        )
    }

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun UsageBarLegendsPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        UsageBar(segments = SampleSegments, totalLabel = "88 GB of 100 GB used", showPercent = true)
        UsageBar(segments = SampleSegments.take(3), legend = LegendPosition.Inline)
        UsageBar(segments = SampleSegments, legend = LegendPosition.None, thickness = 24.dp, gap = 0.dp)
    }
}