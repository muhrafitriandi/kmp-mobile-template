package com.yandey.kmplate.core.common.date

import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlin.test.Test
import kotlin.time.Instant

class DateInputTest {
    private val jakarta = TimeZone.of("Asia/Jakarta")
    private val moment = Instant.parse("2026-12-03T10:15:00Z")

    @Test
    fun iso_isReadInEveryForm() {
        val dates = DateInput(DateInputFormat.Iso, zone = jakarta)

        dates.parse("2026-12-03T10:15:00Z") shouldBe Result.Success(moment)
        dates.parse("2026-12-03T17:15:00+07:00") shouldBe Result.Success(moment)
        dates.parse("2026-12-03T17:15:00") shouldBe Result.Success(moment)
        dates.parse("2026-12-03T17:15") shouldBe Result.Success(moment)
        dates.parse("2026-12-03") shouldBe Result.Success(Instant.parse("2026-12-02T17:00:00Z"))
    }

    @Test
    fun aDay_isTheSameDay_whateverTheInputsZone() {
        listOf("Pacific/Kiritimati", "UTC", "Asia/Jakarta", "Pacific/Pago_Pago", "America/Sao_Paulo").forEach { zone ->
            withClue(zone) { DateInput(DateInputFormat.Iso, zone = TimeZone.of(zone)).parseDay("2027-01-25") shouldBe Result.Success(LocalDate(2027, 1, 25)) }
        }
    }

    @Test
    fun theDayOfAMoment_isInTheInputsZone() {
        DateInput(DateInputFormat.Iso, zone = jakarta).parseDay("2026-12-03T17:30:00Z") shouldBe Result.Success(LocalDate(2026, 12, 4))
        DateInput(DateInputFormat.Iso).parseDay("soon") shouldBe Result.Failure(DateParseError.UNREADABLE)
    }

    @Test
    fun aNumber_isSecondsOrMillis_asDeclared() {
        DateInput(DateInputFormat.EpochSeconds).parse("1796292900") shouldBe Result.Success(moment)
        DateInput(DateInputFormat.EpochMillis).parse("1796292900000") shouldBe Result.Success(moment)
        DateInput(DateInputFormat.EpochSeconds).parse("-1") shouldBe Result.Success(Instant.parse("1969-12-31T23:59:59Z"))
    }

    @Test
    fun secondsAndMillis_together_areRefused() {
        shouldThrow<IllegalArgumentException> { DateInput(DateInputFormat.EpochSeconds, DateInputFormat.Iso, DateInputFormat.EpochMillis) }
    }

    @Test
    fun noFormat_isRefused() {
        shouldThrow<IllegalArgumentException> { DateInput() }
    }

    @Test
    fun rfc1123_isRead() {
        DateInput(DateInputFormat.Rfc1123).parse("Thu, 3 Dec 2026 10:15:00 GMT") shouldBe Result.Success(moment)
    }

    @Test
    fun aPattern_isInTheZone_unlessItHasAnOffset() {
        DateInput(DateInputFormat.Pattern("dd/MM/yyyy HH:mm"), zone = jakarta).parse("03/12/2026 17:15") shouldBe Result.Success(moment)
        DateInput(DateInputFormat.Pattern("dd/MM/yyyy HH:mmXXX"), zone = jakarta).parse("03/12/2026 12:15+02:00") shouldBe Result.Success(moment)
        DateInput(DateInputFormat.Pattern("dd/MM/yyyy")).parse("03/12/2026") shouldBe Result.Success(Instant.parse("2026-12-03T00:00:00Z"))
    }

    @Test
    fun aPatternThatCantBeRead_failsWhenDeclared() {
        listOf("dd MMM yyyy", "dd/MM/YYYY", "hello").forEach { pattern ->
            withClue(pattern) { shouldThrowAny { DateInputFormat.Pattern(pattern) } }
        }
    }

    @Test
    fun aCustomFormat_readsMonthNames() {
        val format = DateTimeComponents.Format {
            day()
            char(' ')
            monthName(MonthNames.ENGLISH_ABBREVIATED)
            char(' ')
            year()
        }

        DateInput(DateInputFormat.Custom(format)).parse("03 Dec 2026") shouldBe Result.Success(Instant.parse("2026-12-03T00:00:00Z"))
    }

    @Test
    fun theFirstFormatThatFits_wins() {
        val dayFirst = DateInputFormat.Pattern("dd/MM/yyyy")
        val monthFirst = DateInputFormat.Pattern("MM/dd/yyyy")

        DateInput(dayFirst, monthFirst).parse("03/12/2026") shouldBe Result.Success(Instant.parse("2026-12-03T00:00:00Z"))
        DateInput(monthFirst, dayFirst).parse("03/12/2026") shouldBe Result.Success(Instant.parse("2026-03-12T00:00:00Z"))
        // Only one of them has a month 13.
        DateInput(monthFirst, dayFirst).parse("13/12/2026") shouldBe Result.Success(Instant.parse("2026-12-13T00:00:00Z"))
    }

    @Test
    fun whatCantBeRead_isAnError_neverADate() {
        val dates = DateInput(DateInputFormat.Iso, DateInputFormat.Pattern("dd/MM/yyyy"), DateInputFormat.EpochSeconds)

        listOf(null, "", " \n").forEach { withClue("$it") { dates.parse(it) shouldBe Result.Failure(DateParseError.MISSING) } }
        listOf("yesterday", "30/02/2026", "2026-02-30", "2026-13-01T00:00:00Z", "12.5", "99999999999999999999").forEach {
            withClue(it) { dates.parse(it) shouldBe Result.Failure(DateParseError.UNREADABLE) }
        }
        dates.parse(" 2026-12-03T10:15:00Z\n") shouldBe Result.Success(moment)
    }

    @Test
    fun aFormatWithoutAYear_isUnreadable() {
        DateInput(DateInputFormat.Pattern("dd/MM")).parse("03/12") shouldBe Result.Failure(DateParseError.UNREADABLE)
    }

    @Test
    fun aTimeTheClockSkipped_isStillAMoment() {
        // Clocks in Berlin went from 02:00 to 03:00 that night.
        DateInput(DateInputFormat.Iso, zone = TimeZone.of("Europe/Berlin")).parse("2026-03-29T02:30:00") shouldBe
            Result.Success(Instant.parse("2026-03-29T01:30:00Z"))
    }
}