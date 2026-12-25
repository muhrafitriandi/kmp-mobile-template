package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterFullStyle
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSDateIntervalFormatter
import platform.Foundation.NSRelativeDateTimeFormatter
import platform.Foundation.NSRelativeDateTimeFormatterStyleNamed
import platform.Foundation.NSRelativeDateTimeFormatterStyleNumeric
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName
import kotlin.math.absoluteValue

internal actual fun stylePattern(
    style: DateDisplay.Style,
    withTime: Boolean,
    localeTag: String,
): String = NSDateFormatter().apply {
    locale = nsLocale(localeTag)
    calendar = utcGregorian()
    dateStyle = when (style) {
        DateDisplay.Style.SHORT -> NSDateFormatterShortStyle
        DateDisplay.Style.MEDIUM -> NSDateFormatterMediumStyle
        DateDisplay.Style.LONG -> NSDateFormatterLongStyle
        DateDisplay.Style.FULL -> NSDateFormatterFullStyle
    }
    timeStyle = if (withTime) NSDateFormatterShortStyle else NSDateFormatterNoStyle
}.dateFormat

internal actual fun skeletonPattern(fields: String, localeTag: String): String =
    checkNotNull(NSDateFormatter.dateFormatFromTemplate(fields, 0u, nsLocale(localeTag))) { "No pattern for $fields" }

// The skeleton names the cycle (H: 0–23, h: 1–12); the locale adds its separators and day period. ICU may still pick the
// locale's own hour letter (Japanese `K`, 0–11, shows midnight as 午前0:00): the caller's withHourCycle makes it h or HH.
internal actual fun timePattern(hourCycle: HourCycle, localeTag: String): String = skeletonPattern(if (hourCycle == HourCycle.H24) "HHmmss" else "hmmss", localeTag)

internal actual fun formatPattern(
    dateTime: LocalDateTime,
    pattern: String,
    localeTag: String,
): String = NSDateFormatter().apply {
    locale = nsLocale(localeTag)
    calendar = utcGregorian()
    timeZone = utcTimeZone()
    dateFormat = pattern
}.stringFromDate(dateTime.toUtcNSDate())

internal actual fun relativeText(time: RelativeTime, localeTag: String): String = NSRelativeDateTimeFormatter().apply {
    locale = nsLocale(localeTag)
    calendar = utcGregorian()
    // Named is "now" and "yesterday". Numeric for the rest, as on Android: German would name the day before yesterday too.
    val named = time.unit == RelativeTime.Unit.NOW || time.unit == RelativeTime.Unit.DAYS && time.amount.absoluteValue == 1
    dateTimeStyle = if (named) NSRelativeDateTimeFormatterStyleNamed else NSRelativeDateTimeFormatterStyleNumeric
}.localizedStringFromDateComponents(
    NSDateComponents().apply {
        val amount = time.amount.toLong()
        when (time.unit) {
            RelativeTime.Unit.NOW -> second = 0
            RelativeTime.Unit.MINUTES -> minute = amount
            RelativeTime.Unit.HOURS -> hour = amount
            RelativeTime.Unit.DAYS -> day = amount
        }
    },
)

internal actual fun rangeText(
    start: LocalDate,
    end: LocalDate,
    fields: String,
    localeTag: String,
): String = NSDateIntervalFormatter().apply {
    locale = nsLocale(localeTag)
    calendar = utcGregorian()
    timeZone = utcTimeZone()
    dateTemplate = fields
}.stringFromDate(start.atTime(0, 0).toUtcNSDate(), toDate = end.atTime(0, 0).toUtcNSDate())

// A wall-clock date and time, not an instant: built and written in UTC, so no zone shifts the day or the hour.
private fun LocalDateTime.toUtcNSDate(): NSDate {
    val components = NSDateComponents()
    components.year = year.toLong()
    components.month = month.number.toLong()
    components.day = day.toLong()
    components.hour = hour.toLong()
    components.minute = minute.toLong()
    components.second = second.toLong()
    return checkNotNull(utcGregorian().dateFromComponents(components)) { "No NSDate for $this" }
}

private fun utcTimeZone() = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))

private fun utcGregorian() = checkNotNull(NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)).apply { timeZone = utcTimeZone() }