package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Dates, times and numbers in the user's language and region, from the platform (java.time, ICU and java.text on Android,
 * Foundation on iOS), because kotlinx-datetime has no localized month names. Every function takes a BCP 47
 * [localeTag] ("id-ID", "en-US") that defaults to the device's, so tests can pin one.
 *
 * A [date] in a [DateDisplay.Style] and a [decimal] are written in the mapper: a locale change shows up with the next
 * emission, not at once. Everything else is written where it is drawn: a time needs the user's clock ([deviceHourCycle]),
 * [relative] needs the current time, and a skeleton or a [range] needs Android's ICU, which JVM tests don't have.
 */
object LocaleFormat {
    /** [date] as [display] says; by default the locale's medium date: "Dec 3, 2026" in en-US, "3 Des 2026" in id-ID. */
    fun date(
        date: LocalDate,
        display: DateDisplay = DateDisplay.Style.MEDIUM,
        localeTag: String = currentLocaleTag(),
    ): String {
        val pattern = when (display) {
            is DateDisplay.Style -> stylePattern(display, withTime = false, localeTag)
            is DateDisplay.Skeleton -> skeletonPattern(display.fields, localeTag)
            is DateDisplay.Pattern -> display.pattern
        }
        return formatPattern(date.atTime(0, 0), pattern, localeTag)
    }

    /**
     * [instant] in [timeZone]: the date as [display] says, then hours and minutes in [hourCycle], joined the locale's way:
     * "Dec 3, 2026, 2:05 PM". A [DateDisplay.Pattern] is written as it is, so its hours don't follow [hourCycle].
     */
    fun dateTime(
        instant: Instant,
        hourCycle: HourCycle,
        display: DateDisplay = DateDisplay.Style.MEDIUM,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        localeTag: String = currentLocaleTag(),
    ): String {
        val hours = if (hourCycle == HourCycle.H24) "Hm" else "hm"
        val pattern = when (display) {
            is DateDisplay.Style -> stylePattern(display, withTime = true, localeTag).withHourCycle(hourCycle)
            is DateDisplay.Skeleton -> skeletonPattern(display.fields + hours, localeTag).withHourCycle(hourCycle)
            is DateDisplay.Pattern -> display.pattern
        }
        return formatPattern(instant.toLocalDateTime(timeZone), pattern, localeTag)
    }

    /**
     * How far [instant] is from [now], in one unit: "now", "5 minutes ago", "3 hours ago", "yesterday", "in 2 days".
     * Null when it is further away than [limit]; show the date then: `relative(at, now) ?: date(…)`.
     * [now] comes from the injected `Clock`. Days are calendar days in [timeZone].
     */
    fun relative(
        instant: Instant,
        now: Instant,
        limit: Duration = 7.days,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        localeTag: String = currentLocaleTag(),
    ): String? {
        if ((instant - now).absoluteValue > limit) return null
        return relativeText(RelativeTime.between(now, instant, timeZone), localeTag)
    }

    /** [start] to [end] without repeating what they share: "Dec 3 – 5, 2026" in en-US. The same day twice is one date. */
    fun range(
        start: LocalDate,
        end: LocalDate,
        display: DateDisplay.Skeleton = DateDisplay.Skeleton("yMMMd"),
        localeTag: String = currentLocaleTag(),
    ): String {
        require(start <= end) { "A range starts before it ends: $start, $end" }
        return rangeText(start, end, display.fields, localeTag)
    }

    /**
     * [time] with seconds, in [hourCycle] and the locale's separators: 14:05:09 is "2:05:09 PM" or "14:05:09" in en-US,
     * and "2.05.09 PM" or "14.05.09" in id-ID. Pass the user's choice from [deviceHourCycle], read where the time is drawn.
     */
    fun time(
        time: LocalTime,
        hourCycle: HourCycle,
        localeTag: String = currentLocaleTag(),
    ): String = formatPattern(EPOCH_DAY.atTime(time), timePattern(hourCycle, localeTag).withHourCycle(hourCycle), localeTag)

    /** [value] with exactly [fractionDigits] decimals, rounded half up: 3.5 is "3.5" in en-US, "3,5" in id-ID. */
    fun decimal(
        value: Double,
        fractionDigits: Int,
        localeTag: String = currentLocaleTag(),
    ): String {
        require(fractionDigits >= 0) { "fractionDigits must not be negative: $fractionDigits" }
        return platformDecimal(value, fractionDigits, localeTag)
    }

    // Any day: only the time of it is shown.
    private val EPOCH_DAY = LocalDate(1970, 1, 1)
}

/** The device's locale as a BCP 47 tag, the one Compose resources pick strings for. */
expect fun currentLocaleTag(): String

internal expect fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String