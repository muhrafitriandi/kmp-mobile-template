package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_next_week
import com.yandey.kmplate.core.designsystem.generated.resources.cd_previous_week
import com.yandey.kmplate.core.designsystem.generated.resources.common_month_year
import com.yandey.kmplate.core.designsystem.generated.resources.common_months
import com.yandey.kmplate.core.designsystem.generated.resources.common_weekdays_short
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** The day a week starts on. */
enum class FirstDayOfWeek { Monday, Sunday }

/** The shape of a day cell. Pill cells are taller than wide. */
enum class CellShape { Circle, Rounded, Pill }

/**
 * Color overrides for [CalendarStrip]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property selectedContainerColor The selected container color.
 * @property selectedContentColor The selected content color.
 * @property todayColor The today color.
 * @property eventColor The event color.
 */
@Immutable
data class CalendarStripColors(
    val selectedContainerColor: Color = Color.Unspecified,
    val selectedContentColor: Color = Color.Unspecified,
    val todayColor: Color = Color.Unspecified,
    val eventColor: Color = Color.Unspecified,
)

/** Default values for [CalendarStrip]. */
object CalendarStripDefaults {
    /** [CalendarStripColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        selectedContainerColor: Color = Color.Unspecified,
        selectedContentColor: Color = Color.Unspecified,
        todayColor: Color = Color.Unspecified,
        eventColor: Color = Color.Unspecified,
    ): CalendarStripColors = CalendarStripColors(selectedContainerColor, selectedContentColor, todayColor, eventColor)
}

/**
 * Picks a day from the week that holds [selectedDate], with [today] outlined and the days in [eventDates] marked by a
 * dot. Common in booking and habit apps. The arrows beside the month select the same day of another week. A window too narrow for
 * seven days scrolls sideways and starts at the selected day.
 */
@Composable
fun CalendarStrip(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate? = null,
    firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.Monday,
    showEvents: Boolean = true,
    showMonthHeader: Boolean = true,
    showWeekdayLabels: Boolean = true,
    cellShape: CellShape = CellShape.Pill,
    colors: CalendarStripColors = CalendarStripDefaults.colors(),
    cellSize: Dp = Dp.Unspecified,
    eventDates: Set<LocalDate> = emptySet(),
) {
    val weekdays = stringArrayResource(Res.array.common_weekdays_short)
    val months = stringArrayResource(Res.array.common_months)
    Column(modifier) {
        if (showMonthHeader) {
            MonthHeader(
                month = stringResource(Res.string.common_month_year, months.getOrElse(selectedDate.month.number - 1) { "" }, selectedDate.year),
                onPreviousWeek = { onDateSelected(selectedDate.minus(1, DateTimeUnit.WEEK)) },
                onNextWeek = { onDateSelected(selectedDate.plus(1, DateTimeUnit.WEEK)) },
            )
        }
        val week = weekOf(selectedDate, firstDayOfWeek)
        val size = cellSize.takeOrElse { DefaultCellSize }
        val weekdaySize = textSizeThatFits(weekdays, MaterialTheme.typography.labelSmall) { widths -> widths.all { it <= size - WeekdayMargin * 2 } }
        // Seven 48 dp touch targets need 336 dp; with that much room there is nothing to scroll.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollStateAt(week.indexOf(selectedDate))), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { date ->
                DayCell(
                    date = date,
                    weekday = if (showWeekdayLabels) weekdays.getOrElse(date.dayOfWeek.isoDayNumber - 1) { "" } else null,
                    selected = date == selectedDate,
                    isToday = date == today,
                    hasEvent = showEvents && date in eventDates,
                    onClick = { onDateSelected(date) },
                    cellShape = cellShape,
                    size = size,
                    weekdaySize = weekdaySize,
                    colors = colors,
                )
            }
        }
    }
}

/** The month and the arrows that select the same day of the week before and after. */
@Composable
private fun MonthHeader(
    month: String,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(month, Modifier.weight(1f).padding(start = Spacing.Xs), color = scheme.onSurface, style = MaterialTheme.typography.titleSmall)
        IconButton(onClick = onPreviousWeek) { Icon(AppIcons.ChevronLeft, contentDescription = stringResource(Res.string.cd_previous_week), tint = scheme.onSurfaceVariant) }
        IconButton(onClick = onNextWeek) { Icon(AppIcons.ChevronRight, contentDescription = stringResource(Res.string.cd_next_week), tint = scheme.onSurfaceVariant) }
    }
}

/** A scroll position that shows the day at [index] of the week, and follows it when it changes. */
@Composable
private fun rememberScrollStateAt(index: Int): ScrollState {
    val state = rememberScrollState()
    val end = state.maxValue
    LaunchedEffect(state, index, end) {
        // MAX_VALUE: not measured yet.
        if (end != Int.MAX_VALUE) state.animateScrollTo(end * index / (DAYS_IN_WEEK - 1))
    }
    return state
}

@Composable
private fun DayCell(
    date: LocalDate,
    weekday: String?,
    selected: Boolean,
    isToday: Boolean,
    hasEvent: Boolean,
    onClick: () -> Unit,
    cellShape: CellShape,
    size: Dp,
    weekdaySize: Float,
    colors: CalendarStripColors,
) {
    val scheme = MaterialTheme.colorScheme
    val shape: Shape = if (cellShape == CellShape.Rounded) RoundedCornerShape(ROUNDED_PERCENT) else CircleShape
    val content = when {
        selected -> colors.selectedContentColor.takeOrElse { scheme.onPrimary }
        isToday -> colors.todayColor.takeOrElse { scheme.primary }
        else -> scheme.onSurface
    }
    val dot = when {
        !hasEvent -> Color.Transparent
        selected -> content
        else -> colors.eventColor.takeOrElse { scheme.tertiary }
    }
    // The 48 dp touch target is the selectable box; the cell inside keeps its size, and the ripple stays in its shape.
    val interactions = remember { MutableInteractionSource() }
    Column(
        Modifier
            .minimumInteractiveComponentSize()
            .selectable(selected = selected, interactionSource = interactions, indication = null, onClick = onClick, role = Role.Tab)
            .width(size)
            .heightIn(min = if (cellShape == CellShape.Pill) size * PILL_HEIGHT_RATIO else size)
            .clip(shape)
            .background(if (selected) colors.selectedContainerColor.takeOrElse { scheme.primary } else Color.Transparent)
            .then(if (isToday && !selected) Modifier.border(TodayBorderWidth, content, shape) else Modifier)
            .indication(interactions, ripple())
            .padding(vertical = Spacing.Xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs, Alignment.CenterVertically),
    ) {
        if (weekday != null) {
            LimitedTextSize(weekdaySize) {
                Text(weekday, style = MaterialTheme.typography.labelSmall, color = content, modifier = Modifier.alpha(LABEL_ALPHA), maxLines = 1)
            }
        }
        Text(date.day.toString(), style = MaterialTheme.typography.titleMedium, color = content)
        Box(Modifier.size(EventDotSize).background(dot, CircleShape))
    }
}

/** The 7 days of the week that holds [date], starting on [firstDayOfWeek]. */
internal fun weekOf(date: LocalDate, firstDayOfWeek: FirstDayOfWeek): List<LocalDate> {
    val iso = date.dayOfWeek.isoDayNumber
    val offset = if (firstDayOfWeek == FirstDayOfWeek.Monday) iso - 1 else iso % DAYS_IN_WEEK
    val start = date.minus(offset, DateTimeUnit.DAY)
    return List(DAYS_IN_WEEK) { start.plus(it, DateTimeUnit.DAY) }
}

private const val DAYS_IN_WEEK = 7
private const val ROUNDED_PERCENT = 30
private const val PILL_HEIGHT_RATIO = 1.6f
private const val LABEL_ALPHA = 0.8f
private val DefaultCellSize = 48.dp
private val TodayBorderWidth = 1.dp
private val EventDotSize = 5.dp

/** Keeps the weekday inside the round top of a cell. */
private val WeekdayMargin = 6.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CalendarStripStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        val events = setOf(LocalDate(2026, 6, 16), LocalDate(2026, 6, 18), LocalDate(2026, 6, 19))
        CalendarStrip(selectedDate = LocalDate(2026, 6, 18), onDateSelected = {}, today = LocalDate(2026, 6, 15), eventDates = events)
        CalendarStrip(selectedDate = LocalDate(2026, 6, 18), onDateSelected = {}, firstDayOfWeek = FirstDayOfWeek.Sunday, cellShape = CellShape.Circle, showMonthHeader = false)
        CalendarStrip(selectedDate = LocalDate(2026, 6, 18), onDateSelected = {}, cellShape = CellShape.Rounded, showWeekdayLabels = false, eventDates = events)
    }
}