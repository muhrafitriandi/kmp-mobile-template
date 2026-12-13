package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.validation.ValidationError.NotADate
import com.yandey.kmplate.core.common.validation.ValidationError.NotAfter
import com.yandey.kmplate.core.common.validation.ValidationError.NotBefore
import com.yandey.kmplate.core.common.validation.ValidationError.TooYoung
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Parses an ISO date (`2008-02-29`), rejecting impossible ones (`2007-02-29`). */
public fun Rules.date(): Validator<String, LocalDate, NotADate> = Validator { input ->
    val date = LocalDate.Formats.ISO.parseOrNull(input.trim())
    if (date != null) ok(date) else fail(NotADate)
}

/** Strictly before [date]. */
public fun Rules.before(date: LocalDate): Validator<LocalDate, LocalDate, NotBefore> = Validator { input -> if (input < date) ok(input) else fail(NotBefore(date)) }

/** Strictly after [date]. */
public fun Rules.after(date: LocalDate): Validator<LocalDate, LocalDate, NotAfter> = Validator { input -> if (input > date) ok(input) else fail(NotAfter(date)) }

/**
 * Born at least [years] years before today in [timeZone], read from [clock] (inject it; tests pass a `TestClock`). Someone
 * born on 29 February turns a year older on 28 February in other years, as `LocalDate.plus` clamps it; check this against the
 * law that applies if your app needs another convention. A birth date in the future is [TooYoung].
 */
public fun Rules.minAge(
    years: Int,
    clock: Clock,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): Validator<LocalDate, LocalDate, TooYoung> {
    require(years >= 0) { "minAge needs years >= 0, was $years" }
    return Validator { birthDate ->
        val today = clock.now().toLocalDateTime(timeZone).date
        if (birthDate.plus(years, DateTimeUnit.YEAR) <= today) ok(birthDate) else fail(TooYoung(years))
    }
}