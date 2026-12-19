package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Dates, times and numbers in the user's language and region, from the platform (java.time / java.text on Android,
 * Foundation on iOS), because kotlinx-datetime has no localized month names. Every function takes a BCP 47
 * [localeTag] ("id-ID", "en-US") that defaults to the device's, so tests can pin one.
 *
 * The label is built when the UI model is mapped: a locale change shows up with the next emission, not at once.
 */
object LocaleFormat {
    /** The platform's medium date: "Dec 3, 2026" in en-US, "3 Des 2026" in id-ID. */
    fun mediumDate(date: LocalDate, localeTag: String = currentLocaleTag()): String = platformMediumDate(date, localeTag)

    /**
     * [time] with seconds, in [hourCycle] and the locale's separators: 14:05:09 is "2:05:09 PM" or "14:05:09" in en-US,
     * and "2.05.09 PM" or "14.05.09" in id-ID. Pass the user's choice from [deviceHourCycle], read where the time is drawn.
     */
    fun time(
        time: LocalTime,
        hourCycle: HourCycle,
        localeTag: String = currentLocaleTag(),
    ): String = platformTime(time, hourCycle, localeTag)

    /** [value] with exactly [fractionDigits] decimals, rounded half up: 3.5 is "3.5" in en-US, "3,5" in id-ID. */
    fun decimal(
        value: Double,
        fractionDigits: Int,
        localeTag: String = currentLocaleTag(),
    ): String {
        require(fractionDigits >= 0) { "fractionDigits must not be negative: $fractionDigits" }
        return platformDecimal(value, fractionDigits, localeTag)
    }
}

/** The device's locale as a BCP 47 tag, the one Compose resources pick strings for. */
expect fun currentLocaleTag(): String

internal expect fun platformMediumDate(date: LocalDate, localeTag: String): String

internal expect fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String
internal expect fun platformTime(
    time: LocalTime,
    hourCycle: HourCycle,
    localeTag: String,
): String