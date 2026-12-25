package com.yandey.kmplate.core.designsystem.format

import android.icu.text.DateIntervalFormat
import android.icu.text.DateTimePatternGenerator
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.GregorianCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import kotlinx.datetime.toJavaLocalDateTime
import java.text.FieldPosition
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.absoluteValue

internal actual fun stylePattern(
    style: DateDisplay.Style,
    withTime: Boolean,
    localeTag: String,
): String {
    val dateStyle = when (style) {
        DateDisplay.Style.SHORT -> FormatStyle.SHORT
        DateDisplay.Style.MEDIUM -> FormatStyle.MEDIUM
        DateDisplay.Style.LONG -> FormatStyle.LONG
        DateDisplay.Style.FULL -> FormatStyle.FULL
    }
    return localizedPattern(dateStyle, if (withTime) FormatStyle.SHORT else null, localeTag)
}

internal actual fun skeletonPattern(fields: String, localeTag: String): String = DateTimePatternGenerator.getInstance(Locale.forLanguageTag(localeTag)).getBestPattern(fields)

// The locale's medium time ("h:mm:ss a", "HH.mm.ss"); the caller changes its hours to the user's cycle.
internal actual fun timePattern(hourCycle: HourCycle, localeTag: String): String = localizedPattern(null, FormatStyle.MEDIUM, localeTag)

internal actual fun formatPattern(
    dateTime: LocalDateTime,
    pattern: String,
    localeTag: String,
): String = DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(localeTag)).format(dateTime.toJavaLocalDateTime())

internal actual fun relativeText(time: RelativeTime, localeTag: String): String {
    val formatter = RelativeDateTimeFormatter.getInstance(Locale.forLanguageTag(localeTag))
    val unit = when (time.unit) {
        RelativeTime.Unit.NOW -> return formatter.format(Direction.PLAIN, AbsoluteUnit.NOW)
        RelativeTime.Unit.MINUTES -> RelativeUnit.MINUTES
        RelativeTime.Unit.HOURS -> RelativeUnit.HOURS
        RelativeTime.Unit.DAYS -> RelativeUnit.DAYS
    }
    val past = time.amount < 0
    return if (unit == RelativeUnit.DAYS && time.amount.absoluteValue == 1) {
        formatter.format(if (past) Direction.LAST else Direction.NEXT, AbsoluteUnit.DAY)
    } else {
        formatter.format(time.amount.absoluteValue.toDouble(), if (past) Direction.LAST else Direction.NEXT, unit)
    }
}

internal actual fun rangeText(
    start: LocalDate,
    end: LocalDate,
    fields: String,
    localeTag: String,
): String {
    val locale = ULocale.forLanguageTag(localeTag)
    return DateIntervalFormat.getInstance(fields, locale)
        .format(start.toUtcCalendar(locale), end.toUtcCalendar(locale), StringBuffer(), FieldPosition(0))
        .toString()
}

private fun localizedPattern(
    date: FormatStyle?,
    time: FormatStyle?,
    localeTag: String,
): String = DateTimeFormatterBuilder.getLocalizedDateTimePattern(date, time, IsoChronology.INSTANCE, Locale.forLanguageTag(localeTag))

// A calendar day, not an instant: built and written in UTC, so no zone shifts it.
private fun LocalDate.toUtcCalendar(locale: ULocale) = GregorianCalendar(TimeZone.GMT_ZONE, locale).apply {
    clear()
    set(year, month.number - 1, day)
}