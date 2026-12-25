package com.yandey.kmplate.core.common.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.toInstant
import kotlin.time.Instant

/** One way a backend writes a date. A [DateInput] tries several. */
sealed interface DateInputFormat {
    /** ISO 8601: `2026-12-03T10:15:00Z`, with an offset (`+07:00`), without one, or only the day (`2026-12-03`). */
    data object Iso : DateInputFormat

    /** HTTP's format, always in English: `Thu, 3 Dec 2026 10:15:00 GMT`. */
    data object Rfc1123 : DateInputFormat

    /** Whole seconds since 1970: `1796292900`. */
    data object EpochSeconds : DateInputFormat

    /** Milliseconds since 1970: `1796292900000`. */
    data object EpochMillis : DateInputFormat

    /**
     * Numbers in a fixed order, e.g. `dd/MM/yyyy HH:mm`. Month names need [Custom]. A pattern that can't be read fails when it is
     * created, not when a date arrives.
     *
     * @property pattern Unicode pattern letters (`yyyy`, `MM`, `dd`, `HH`, `mm`, `ss`, `SSS`, `XXX` for an offset).
     */
    data class Pattern(val pattern: String) : DateInputFormat {
        @OptIn(FormatStringsInDatetimeFormats::class)
        internal val format = DateTimeComponents.Format { byUnicodePattern(pattern) }
    }

    /**
     * Anything else, written with kotlinx-datetime's builder: `DateTimeComponents.Format { monthName(…) … }`.
     *
     * @property format The format to read.
     */
    data class Custom(val format: DateTimeFormat<DateTimeComponents>) : DateInputFormat
}

/** The moment [text] names in this format, or null. A text without an offset is in [zone]; one without a time starts its day. */
internal fun DateInputFormat.read(text: String, zone: TimeZone): Instant? = when (this) {
    DateInputFormat.Iso -> readIso(text, zone)
    DateInputFormat.Rfc1123 -> DateTimeComponents.Formats.RFC_1123.read(text, zone)
    DateInputFormat.EpochSeconds -> text.toLongOrNull()?.let(Instant::fromEpochSeconds)
    DateInputFormat.EpochMillis -> text.toLongOrNull()?.let(Instant::fromEpochMilliseconds)
    is DateInputFormat.Pattern -> format.read(text, zone)
    is DateInputFormat.Custom -> format.read(text, zone)
}

private fun readIso(text: String, zone: TimeZone): Instant? = Instant.parseOrNull(text)
    ?: LocalDateTime.Formats.ISO.parseOrNull(text)?.toInstant(zone)
    ?: LocalDate.Formats.ISO.parseOrNull(text)?.atStartOfDayIn(zone)

private fun DateTimeFormat<DateTimeComponents>.read(text: String, zone: TimeZone): Instant? {
    val parts = parseOrNull(text) ?: return null
    return try {
        when {
            parts.offsetHours != null -> parts.toInstantUsingOffset()
            parts.hour == null && parts.hourOfAmPm == null -> parts.toLocalDate().atStartOfDayIn(zone)
            else -> parts.toLocalDateTime().toInstant(zone)
        }
    } catch (_: IllegalArgumentException) {
        // Each number is possible, the date isn't: February 30, or a format without a year.
        null
    }
}