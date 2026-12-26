package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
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
private val MinConnectorLength = 20.dp + Spacing.Xs * 2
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
    val timeWidth = maxOf(TimeColumnWidth, textWidths(events.map { it.time.orEmpty() }, MaterialTheme.typography.labelMedium).max())
    val besideMarker = events.mapIndexed { index, event -> besideMarkerHeight(event, stepState(index, current), marker, timePosition) }
    val markerHeight = marker.circle(size) + CurrentHaloWidth * 2
    val markerRows = besideMarker.map { maxOf(it, markerHeight) }
    val timeLine = lineHeight(MaterialTheme.typography.labelMedium)
    Column(modifier) {
        events.forEachIndexed { index, event ->
            val state = stepState(index, current)
            val color = when (state) {
                StepState.Done -> completed
                StepState.Current -> currentColor
                StepState.Upcoming -> upcoming
            }
            val stateText = state.label()
            val markerRow = markerRows[index]
            Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { stateDescription = stateText }, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (timePosition == TimePosition.Start) EventTime(event.time.orEmpty(), Modifier.width(timeWidth).centerFirstLine(markerRow, timeLine))
                Column(Modifier.fillMaxHeight().width(size + CurrentHaloWidth * 2), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(markerRow), contentAlignment = Alignment.Center) { EventMarker(index, event, state, marker, size, color) }
                    if (index < events.lastIndex) {
                        // From marker to marker: with large text there is room above and below a marker.
                        val before = (markerRow - markerHeight) / 2
                        val after = (markerRows[index + 1] - markerHeight) / 2
                        Connector(
                            if (state == StepState.Done) completed else upcoming,
                            connector == ConnectorStyle.Dashed,
                            Modifier.weight(1f).heightIn(min = MinConnectorLength).reach(before - Spacing.Xs, after - Spacing.Xs),
                        )
                    }
                }
                Column(Modifier.weight(1f).centerFirstLine(markerRow, besideMarker[index]).padding(bottom = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(
                        event.title,
                        color = if (state == StepState.Upcoming) scheme.onSurfaceVariant else scheme.onSurface,
                        style = state.titleStyle(),
                    )
                    if (timePosition == TimePosition.Below) event.time?.let { EventTime(it) }
                    if (showDescriptions) {
                        event.description?.takeIf {
                            it.isNotEmpty()
                        }?.let { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepState.titleStyle(): TextStyle = if (this == StepState.Current) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium

/**
 * The height of the text that an event's marker is beside: the first line of the title, and with it the time below. A dot is
 * as small as one line, so it is beside the title alone.
 */
@Composable
private fun besideMarkerHeight(
    event: TimelineEvent,
    state: StepState,
    marker: TimelineMarker,
    timePosition: TimePosition,
): Dp {
    val title = lineHeight(state.titleStyle())
    val timeBelow = marker != TimelineMarker.Dot && timePosition == TimePosition.Below && event.time != null
    return if (timeBelow) title + Spacing.Xxs + lineHeight(MaterialTheme.typography.labelMedium) else title
}

/** Makes a line [above] and [below] longer than its place, or shorter where they are negative. */
private fun Modifier.reach(above: Dp, below: Dp): Modifier = layout { measurable, constraints ->
    val line = measurable.measure(constraints.offset(vertical = (above + below).roundToPx()))
    layout(line.width, line.height - (above + below).roundToPx()) { line.place(0, -above.roundToPx()) }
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
private fun Connector(
    color: Color,
    dashed: Boolean,
    modifier: Modifier,
) {
    Canvas(modifier.width(ConnectorWidth)) {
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
        TimelineMarker.entries.forEach { Timeline(events = SampleEvents.drop(1).take(3), currentIndex = 1, marker = it, showDescriptions = false) }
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