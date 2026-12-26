package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_countdown_days
import com.yandey.kmplate.core.designsystem.generated.resources.common_countdown_hours
import com.yandey.kmplate.core.designsystem.generated.resources.common_countdown_minutes
import com.yandey.kmplate.core.designsystem.generated.resources.common_countdown_seconds
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** The units shown; units left out fold into the largest one shown, so no time is lost. */
enum class CountdownUnits { DaysHoursMinutesSeconds, HoursMinutesSeconds, MinutesSeconds }

/** Boxes = each unit on a tile, Inline = plain digits, Ring = each unit in a progress ring. */
enum class CountdownStyle { Boxes, Inline, Ring }

/** What goes between the units: a colon, a space, or nothing. */
enum class CountdownSeparator { Colon, Space, None }

/**
 * Color overrides for [Countdown]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 * @property urgentColor The urgent color.
 */
@Immutable
data class CountdownColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val urgentColor: Color = Color.Unspecified,
)

/** Default values for [Countdown]. */
object CountdownDefaults {
    /** [CountdownColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        urgentColor: Color = Color.Unspecified,
    ): CountdownColors = CountdownColors(containerColor, contentColor, urgentColor)
}

/** A unit of a countdown; [ringMax] is a full ring in the Ring style. */
internal enum class CountdownUnit(val ringMax: Long) {
    Days(DAYS_PER_RING),
    Hours(HOURS_PER_DAY),
    Minutes(MINUTES_PER_HOUR),
    Seconds(SECONDS_PER_MINUTE),
}

private const val DAYS_PER_RING = 30L
private const val HOURS_PER_DAY = 24L
private const val MINUTES_PER_HOUR = 60L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_DAY = 86_400L

/** [remaining] split into [units]; negative time reads as zero. */
internal fun countdownParts(remaining: Duration, units: CountdownUnits): List<Pair<CountdownUnit, Long>> {
    val total = remaining.inWholeSeconds.coerceAtLeast(0)
    val seconds = CountdownUnit.Seconds to total % SECONDS_PER_MINUTE
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    return when (units) {
        CountdownUnits.DaysHoursMinutesSeconds -> listOf(
            CountdownUnit.Days to total / SECONDS_PER_DAY,
            CountdownUnit.Hours to total % SECONDS_PER_DAY / SECONDS_PER_HOUR,
            CountdownUnit.Minutes to minutes,
            seconds,
        )

        CountdownUnits.HoursMinutesSeconds -> listOf(CountdownUnit.Hours to total / SECONDS_PER_HOUR, CountdownUnit.Minutes to minutes, seconds)

        CountdownUnits.MinutesSeconds -> listOf(CountdownUnit.Minutes to total / SECONDS_PER_MINUTE, seconds)
    }
}

private val CountdownUnit.label: StringResource
    get() = when (this) {
        CountdownUnit.Days -> Res.string.common_countdown_days
        CountdownUnit.Hours -> Res.string.common_countdown_hours
        CountdownUnit.Minutes -> Res.string.common_countdown_minutes
        CountdownUnit.Seconds -> Res.string.common_countdown_seconds
    }

private val BoxMinWidth = 56.dp
private val RingSize = 60.dp

/** The middle of a value, without the label below it: the separators line up with it. */
private val ValueCenter = HorizontalAlignmentLine(::minOf)

private fun Modifier.marksValueCenter() = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height, mapOf(ValueCenter to placeable.height / 2)) { placeable.place(0, 0) }
}

private val UnitSpacing = 6.dp
private val BoxPadding = 10.dp
private val RingStroke = 4.dp
private const val FULL_CIRCLE = 360f
private const val RING_START = -90f

/**
 * Time left until something: a sale ends, a booking expires, a match starts. Stateless: the caller ticks [remaining]
 * (e.g. once a second). Below [urgentBelow] it turns to the urgent color. Large text is drawn as large as one line allows.
 * Screen readers hear the whole time at once.
 */
@Composable
fun Countdown(
    remaining: Duration,
    modifier: Modifier = Modifier,
    units: CountdownUnits = CountdownUnits.DaysHoursMinutesSeconds,
    style: CountdownStyle = CountdownStyle.Boxes,
    separator: CountdownSeparator = CountdownSeparator.Colon,
    showLabels: Boolean = true,
    urgentBelow: Duration = 1.hours,
    colors: CountdownColors = CountdownDefaults.colors(),
    textStyle: TextStyle? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val parts = countdownParts(remaining, units)
    val labels = parts.map { stringResource(it.first.label) }
    val urgent = remaining < urgentBelow
    val accent = if (urgent) colors.urgentColor.takeOrElse { scheme.error } else colors.contentColor.takeOrElse { scheme.onSurface }
    val digits = (textStyle ?: if (style == CountdownStyle.Inline) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium)
        .copy(fontFeatureSettings = "tnum")
    val separatorText = when (separator) {
        CountdownSeparator.Colon -> ":"
        CountdownSeparator.Space -> " "
        CountdownSeparator.None -> null
    }
    val description = parts.zip(labels).joinToString(" ") { (part, label) -> "${part.second} $label" }
    Row(modifier.clearAndSetSemantics { contentDescription = description }.shrinkToFit(), horizontalArrangement = Arrangement.spacedBy(UnitSpacing)) {
        parts.forEachIndexed { index, (unit, value) ->
            if (index > 0 && separatorText != null) Text(separatorText, Modifier.alignBy(ValueCenter).marksValueCenter(), color = accent, style = digits)
            Column(Modifier.alignBy(ValueCenter), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Box(Modifier.marksValueCenter()) {
                    CountdownValue(value.toString().padStart(2, '0'), value.toFloat() / unit.ringMax, style, urgent, accent, colors.containerColor, digits)
                }
                if (showLabels) Text(labels[index], color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** One unit's digits in [style]: on a tile, plain, or inside a ring filled to [fraction]. */
@Composable
private fun CountdownValue(
    text: String,
    fraction: Float,
    style: CountdownStyle,
    urgent: Boolean,
    accent: Color,
    containerColor: Color,
    digits: TextStyle,
) {
    val scheme = MaterialTheme.colorScheme
    when (style) {
        CountdownStyle.Boxes -> Surface(shape = ShapeTokens.Medium, color = containerColor.takeOrElse { if (urgent) scheme.errorContainer else scheme.surfaceContainerHighest }) {
            Text(
                text,
                Modifier.widthIn(min = BoxMinWidth).padding(horizontal = BoxPadding, vertical = Spacing.S),
                color = if (urgent) scheme.onErrorContainer else accent,
                style = digits,
                textAlign = TextAlign.Center,
            )
        }

        CountdownStyle.Inline -> Text(text, color = accent, style = digits)

        CountdownStyle.Ring -> UnitRing(text, fraction, if (urgent) accent else scheme.primary, accent)
    }
}

@Composable
private fun UnitRing(
    text: String,
    fraction: Float,
    arcColor: Color,
    textColor: Color,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(Modifier.size(RingSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(RingStroke / 2)) {
            val stroke = Stroke(RingStroke.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, FULL_CIRCLE, useCenter = false, style = stroke)
            drawArc(arcColor, RING_START, FULL_CIRCLE * fraction.coerceIn(0f, 1f), useCenter = false, style = stroke)
        }
        Text(text, color = textColor, style = MaterialTheme.typography.titleMedium)
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CountdownStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CountdownStyle.entries.forEach { Countdown(remaining = 93_784.seconds, style = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CountdownUnitsAndUrgentPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Countdown(remaining = 93_784.seconds, units = CountdownUnits.HoursMinutesSeconds, separator = CountdownSeparator.Space)
        Countdown(remaining = 1_500.seconds, units = CountdownUnits.MinutesSeconds, showLabels = false)
        Countdown(remaining = 1_500.seconds, units = CountdownUnits.MinutesSeconds, style = CountdownStyle.Inline, separator = CountdownSeparator.None)
    }
}