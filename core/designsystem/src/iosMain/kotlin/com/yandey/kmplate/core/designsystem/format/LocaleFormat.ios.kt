package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfUp
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.Foundation.timeZoneWithName

// NSLocale.currentLocale takes its language from the app's localizations (Info.plist CFBundleLocalizations).
/** The current locale as a BCP 47 tag, e.g. "en-US". */
actual fun currentLocaleTag(): String = NSLocale.currentLocale.localeIdentifier.replace('_', '-')

internal actual fun platformMediumDate(date: LocalDate, localeTag: String): String {
    // The date is a calendar day, not an instant: build it at midnight UTC and format it in UTC, so no zone shifts the day.
    val utc = utcTimeZone()
    val gregorian = utcGregorian()
    val components = NSDateComponents().apply {
        year = date.year.toLong()
        month = date.month.number.toLong()
        day = date.day.toLong()
    }
    val nsDate = checkNotNull(gregorian.dateFromComponents(components)) { "No NSDate for $date" }
    return NSDateFormatter().apply {
        dateStyle = NSDateFormatterMediumStyle
        timeStyle = NSDateFormatterNoStyle
        locale = nsLocale(localeTag)
        calendar = gregorian
        timeZone = utc
    }.stringFromDate(nsDate)
}

internal actual fun platformTime(
    time: LocalTime,
    hourCycle: HourCycle,
    localeTag: String,
): String {
    // A wall-clock time, not an instant: build it on a fixed day in UTC and format it in UTC, so no zone shifts the hour.
    val gregorian = utcGregorian()
    val components = NSDateComponents().apply {
        year = 2000
        month = 1
        day = 1
        hour = time.hour.toLong()
        minute = time.minute.toLong()
        second = time.second.toLong()
    }
    val nsDate = checkNotNull(gregorian.dateFromComponents(components)) { "No NSDate for $time" }
    val locale = nsLocale(localeTag)
    // The skeleton names the cycle (H: 0–23, h: 1–12); the locale adds its separators and day period. ICU may still pick the
    // locale's own hour letter (Japanese `K`, 0–11, shows midnight as 午前0:00): withHourCycle makes it h or HH, as on Android.
    val template = if (hourCycle == HourCycle.H24) "HHmmss" else "hmmss"
    val pattern = checkNotNull(NSDateFormatter.dateFormatFromTemplate(template, 0u, locale)) { "No pattern for $template" }
    return NSDateFormatter().apply {
        dateFormat = pattern.withHourCycle(hourCycle)
        this.locale = locale
        calendar = gregorian
        timeZone = utcTimeZone()
    }.stringFromDate(nsDate)
}

internal actual fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String {
    val formatter = NSNumberFormatter().apply {
        numberStyle = NSNumberFormatterDecimalStyle
        locale = nsLocale(localeTag)
        minimumFractionDigits = fractionDigits.toULong()
        maximumFractionDigits = fractionDigits.toULong()
        roundingMode = NSNumberFormatterRoundHalfUp
    }
    return checkNotNull(formatter.stringFromNumber(NSNumber(double = value))) { "Could not format $value" }
}

private fun nsLocale(localeTag: String) = NSLocale(localeIdentifier = localeTag.replace('-', '_'))
private fun utcTimeZone() = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))

private fun utcGregorian() = checkNotNull(NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)).apply { timeZone = utcTimeZone() }