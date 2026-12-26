package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Dot = a small dot, Icon = each event's icon (a check once done), Number = the event's position. */
enum class TimelineMarker { Dot, Icon, Number }

/** The line between two markers: solid, or dashed (often for events still to come). */
enum class ConnectorStyle { Solid, Dashed }

/** Start = the time in a column before the marker, Below = under the title. */
enum class TimePosition { Start, Below }

/**
 * One event of a Timeline; [icon] shows with [TimelineMarker.Icon].
 *
 * @property title What happened.
 * @property time When it happened, already formatted, or null.
 * @property description More detail under the title, or null.
 * @property icon The marker icon when the timeline uses icon markers, or null.
 */
@Immutable
data class TimelineEvent(
    val title: String,
    val time: String? = null,
    val description: String? = null,
    val icon: Painter? = null,
)

/**
 * Color overrides for [Timeline]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property completedColor The completed color.
 * @property currentColor The current color.
 * @property upcomingColor The upcoming color.
 */
@Immutable
data class TimelineColors(
    val completedColor: Color = Color.Unspecified,
    val currentColor: Color = Color.Unspecified,
    val upcomingColor: Color = Color.Unspecified,
)

/** Default values for [Timeline]. */
object TimelineDefaults {
    /** [TimelineColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        completedColor: Color = Color.Unspecified,
        currentColor: Color = Color.Unspecified,
        upcomingColor: Color = Color.Unspecified,
    ): TimelineColors = TimelineColors(completedColor, currentColor, upcomingColor)
}

private val DefaultMarkerSize = 24.dp
private val TimeColumnWidth = 56.dp
private val ConnectorWidth = 2.dp
private val MinConnectorLength = 20.dp
private val DashLength = 6.dp
private val DashGap = 4.dp
private val CurrentHaloWidth = 4.dp
private const val CURRENT_HALO_ALPHA = 0.25f
private const val DOT_FRACTION = 0.5f
private const val GLYPH_FRACTION = 0.6f
private const val NUMBER_FRACTION = 0.45f

/** The diameter of the circle that is drawn: a dot is smaller than a marker of [size] with a number or an icon. */
private fun TimelineMarker.circle(size: Dp): Dp = if (this == TimelineMarker.Dot) size * DOT_FRACTION else size

/**
 * The steps of something happening over time, like an order or a trip: [events] in order, [currentIndex] the one
 * happening now (earlier ones are done). Each event announces its state to screen readers.
 */
@Composable
fun Timeline(
    events: List<TimelineEvent>,
    currentIndex: Int,
    modifier: Modifier = Modifier,
    marker: TimelineMarker = TimelineMarker.Dot,
    connector: ConnectorStyle = ConnectorStyle.Solid,
    timePosition: TimePosition = TimePosition.Below,
    showDescriptions: Boolean = true,
    colors: TimelineColors = TimelineDefaults.colors(),
    markerSize: Dp = Dp.Unspecified,
) {
    if (events.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val current = currentIndex.coerceIn(0, events.lastIndex)
    val size = markerSize.takeOrElse { DefaultMarkerSize }
    val completed = colors.completedColor.takeOrElse { scheme.primary }
    val upcoming = colors.upcomingColor.takeOrElse { scheme.outlineVariant }
    val currentColor = colors.currentColor.takeOrElse { scheme.tertiary }
    val timeWidth = if (timePosition == TimePosition.Start) maxOf(TimeColumnWidth, textWidths(events.map { it.time.orEmpty() }, MaterialTheme.typography.labelMedium).max()) else null
    val rows = @Composable {
        events.forEachIndexed { index, event ->
            val state = stepState(index, current)
            val color = when (state) {
                StepState.Done -> completed
                StepState.Current -> currentColor
                StepState.Upcoming -> upcoming
            }
            EventRow(event, state, marker, timeWidth, showDescriptions) {
                Box(Modifier.width(size + CurrentHaloWidth * 2), contentAlignment = Alignment.Center) { EventMarker(index, event, state, marker, size, color) }
            }
        }
    }
    val connectors = @Composable {
        repeat(events.lastIndex) { Connector(if (it < current) completed else upcoming, connector == ConnectorStyle.Dashed) }
    }
    val markerRadius = marker.circle(size) / 2 + CurrentHaloWidth
    Layout(contents = listOf(rows, connectors), modifier = modifier, measurePolicy = remember(markerRadius) { MarkerToMarker(markerRadius + Spacing.Xs) })
}

/** The middle of an event's marker, for the lines between the markers. */
private val MarkerCenterX = VerticalAlignmentLine(::minOf)
private val MarkerCenterY = HorizontalAlignmentLine(::minOf)

/** The height in an event's text that its marker is beside. */
private val BesideMarker = HorizontalAlignmentLine(::minOf)

/**
 * The rows below each other, and between two markers a line that ends [gap] from the middle of both. Where a marker is in
 * its row depends on its text, so the line can't be a part of one row.
 */
private class MarkerToMarker(private val gap: Dp) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val (rowMeasurables, connectorMeasurables) = measurables
        val rows = rowMeasurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)) }
        val centers = rows.map { it[MarkerCenterY] }
        val lineX = rows.map { it[MarkerCenterX] }
        val gapPx = gap.roundToPx()
        val shortest = gapPx * 2 + MinConnectorLength.roundToPx()
        val tops = rows.indices.drop(1).runningFold(0) { top, index -> top + maxOf(rows[index - 1].height, shortest + centers[index - 1] - centers[index]) }
        val connectors = connectorMeasurables.mapIndexed { index, line ->
            val length = tops[index + 1] + centers[index + 1] - tops[index] - centers[index] - gapPx * 2
            line.measure(Constraints.fixed(ConnectorWidth.roundToPx(), length))
        }
        return layout(constraints.constrainWidth(rows.maxOf { it.width }), constraints.constrainHeight(tops.last() + rows.last().height)) {
            rows.forEachIndexed { index, row -> row.place(0, tops[index]) }
            connectors.forEachIndexed { index, line -> line.place(lineX[index] - line.width / 2, tops[index] + centers[index] + gapPx) }
        }
    }
}

private fun Modifier.markerCenter(): Modifier = layout { measurable, constraints ->
    val marker = measurable.measure(constraints)
    layout(marker.width, marker.height, mapOf(MarkerCenterX to marker.width / 2, MarkerCenterY to marker.height / 2)) { marker.place(0, 0) }
}

/** The marker goes beside the middle of the first line of a text in [firstLine], or else beside the middle of everything here. */
private fun Modifier.besideMarker(firstLine: TextStyle? = null): Modifier = layout { measurable, constraints ->
    val text = measurable.measure(constraints)
    val height = firstLine?.lineHeight?.takeIf { it.isSp }?.roundToPx() ?: text.height
    layout(text.width, text.height, mapOf(BesideMarker to height / 2)) { text.place(0, 0) }
}

/**
 * One event. A dot is beside the first line of the title. A marker with an icon or a number is as high as the title with the
 * time below it, so it is beside the middle of both.
 */
@Composable
private fun EventRow(
    event: TimelineEvent,
    state: StepState,
    marker: TimelineMarker,
    timeWidth: Dp?,
    showDescription: Boolean,
    eventMarker: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val stateText = state.label()
    val titleStyle = if (state == StepState.Current) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    val firstLine = Modifier.takeIf { marker == TimelineMarker.Dot }
    Row(Modifier.semantics(mergeDescendants = true) { stateDescription = stateText }, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        timeWidth?.let { EventTime(event.time.orEmpty(), Modifier.width(it).alignBy(BesideMarker).besideMarker(MaterialTheme.typography.labelMedium)) }
        Box(Modifier.alignBy(MarkerCenterY).markerCenter()) { eventMarker() }
        Column(Modifier.weight(1f).alignBy(BesideMarker).padding(bottom = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Column(if (firstLine == null) Modifier.besideMarker() else Modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    event.title,
                    modifier = firstLine?.besideMarker(titleStyle) ?: Modifier,
                    color = if (state == StepState.Upcoming) scheme.onSurfaceVariant else scheme.onSurface,
                    style = titleStyle,
                )
                if (timeWidth == null) event.time?.let { EventTime(it) }
            }
            event.description?.takeIf { showDescription && it.isNotEmpty() }?.let { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun EventTime(time: String, modifier: Modifier = Modifier) {
    Text(time, modifier = modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun EventMarker(
    index: Int,
    event: TimelineEvent,
    state: StepState,
    marker: TimelineMarker,
    size: Dp,
    color: Color,
) {
    val filled = state != StepState.Upcoming
    val onMarker = if (filled) MaterialTheme.colorScheme.surface else color
    val halo = if (state == StepState.Current) Modifier.background(color.copy(alpha = CURRENT_HALO_ALPHA), CircleShape) else Modifier
    val circle = marker.circle(size)
    Box(Modifier.size(circle + CurrentHaloWidth * 2).then(halo), contentAlignment = Alignment.Center) {
        StepCircle(circle, color, filled) {
            when (marker) {
                TimelineMarker.Dot -> Unit

                TimelineMarker.Icon -> (if (state == StepState.Done) AppIcons.Check else event.icon)?.let {
                    Icon(it, contentDescription = null, modifier = Modifier.size(size * GLYPH_FRACTION), tint = onMarker)
                }

                TimelineMarker.Number -> MarkText("${index + 1}", size * NUMBER_FRACTION, color = onMarker, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Connector(color: Color, dashed: Boolean) {
    Canvas(Modifier) {
        val x = size.width / 2
        val dash = if (dashed) PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashGap.toPx())) else null
        drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = size.width, pathEffect = dash)
    }
}

private val SampleEvents
    @Composable get() = listOf(
        TimelineEvent("Order placed", "09:12", "Payment confirmed", AppIcons.ReceiptLong),
        TimelineEvent("Packed", "11:40", "At the Jakarta warehouse", AppIcons.Inventory2),
        TimelineEvent("Shipped", "14:05", "Courier: JNE · JX2026", AppIcons.LocalShipping),
        TimelineEvent("Out for delivery", "—", "Expected 16:00–18:00", AppIcons.LocalShipping),
        TimelineEvent("Delivered", "—", icon = AppIcons.CheckCircle),
    )

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun TimelineMarkersPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        TimelineMarker.entries.forEach { Timeline(events = SampleEvents, currentIndex = 2, marker = it, showDescriptions = false) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun TimelineTimeStartDashedPreview() {
    Timeline(
        events = SampleEvents,
        currentIndex = 3,
        modifier = Modifier.padding(Spacing.L),
        marker = TimelineMarker.Icon,
        connector = ConnectorStyle.Dashed,
        timePosition = TimePosition.Start,
    )
}