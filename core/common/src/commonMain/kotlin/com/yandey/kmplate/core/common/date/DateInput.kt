package com.yandey.kmplate.core.common.date

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** Why a date couldn't be read. */
enum class DateParseError : Error {
    /** There was no text, or only spaces. */
    MISSING,

    /** No format fits, or the day doesn't exist (February 30). */
    UNREADABLE,
}

/**
 * Reads the dates of one backend: [formats] in order, and the first that fits wins. Declare one per backend and share it:
 *
 * ```
 * val ApiDates = DateInput(DateInputFormat.Iso, DateInputFormat.Pattern("dd/MM/yyyy HH:mm"), zone = TimeZone.of("Asia/Jakarta"))
 * ```
 *
 * A date that can't be read is a [DateParseError], never 1970 or today. DTO fields: `DateSerializer` in `core:network`.
 */
class DateInput(
    private vararg val formats: DateInputFormat,
    private val zone: TimeZone = TimeZone.UTC,
) {
    init {
        require(formats.isNotEmpty()) { "Name at least one format." }
        // Both read any number, so the second would never run and the first would be off by a factor of 1000.
        require(DateInputFormat.EpochSeconds !in formats || DateInputFormat.EpochMillis !in formats) {
            "A number can't be told apart as seconds or milliseconds: name one of them."
        }
    }

    /** The moment [text] names. Text without an offset is read in the input's zone (UTC unless given). */
    fun parse(text: String?): Result<Instant, DateParseError> {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return Result.Failure(DateParseError.MISSING)
        val instant = formats.firstNotNullOfOrNull { it.read(trimmed, zone) }
        return if (instant == null) Result.Failure(DateParseError.UNREADABLE) else Result.Success(instant)
    }
}