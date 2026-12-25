package com.yandey.kmplate.core.designsystem.format

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

// Runs on the host JVM (the Android actual) and the iOS simulator: both platforms use CLDR data, so the strings match.
class LocaleFormatTest {
    private val date = LocalDate(2026, 12, 3)

    @Test
    fun date_followsTheLocale() {
        LocaleFormat.date(date, localeTag = "en-US") shouldBe "Dec 3, 2026"
        LocaleFormat.date(date, localeTag = "id-ID") shouldBe "3 Des 2026"
    }

    @Test
    fun date_keepsTheCalendarDay_atTheEdgesOfTheYear() {
        LocaleFormat.date(LocalDate(2026, 1, 1), localeTag = "id-ID") shouldBe "1 Jan 2026"
        LocaleFormat.date(LocalDate(2026, 12, 31), localeTag = "en-US") shouldBe "Dec 31, 2026"
    }

    @Test
    fun date_inEachStyle() {
        LocaleFormat.date(date, DateDisplay.Style.SHORT, "en-US") shouldBe "12/3/26"
        LocaleFormat.date(date, DateDisplay.Style.LONG, "en-US") shouldBe "December 3, 2026"
        LocaleFormat.date(date, DateDisplay.Style.FULL, "en-US") shouldBe "Thursday, December 3, 2026"
        LocaleFormat.date(date, DateDisplay.Style.LONG, "id-ID") shouldBe "3 Desember 2026"
    }

    @Test
    fun date_inAnExactPattern_translatesOnlyTheNames() {
        LocaleFormat.date(date, DateDisplay.Pattern("dd MMM yyyy"), "en-US") shouldBe "03 Dec 2026"
        LocaleFormat.date(date, DateDisplay.Pattern("dd MMM yyyy"), "id-ID") shouldBe "03 Des 2026"
        LocaleFormat.date(LocalDate(2026, 12, 31), DateDisplay.Pattern("yyyy"), "en-US") shouldBe "2026"
    }

    @Test
    fun theDateOfAnInstant_isTheDayInTheReadersZone() {
        val lateEvening = Instant.parse("2026-12-03T18:30:00Z")

        LocaleFormat.date(lateEvening, timeZone = TimeZone.UTC, localeTag = "en-US") shouldBe "Dec 3, 2026"
        LocaleFormat.date(lateEvening, DateDisplay.Pattern("dd/MM/yyyy"), TimeZone.of("Asia/Jakarta"), "en-US") shouldBe "04/12/2026"
    }

    @Test
    fun dateTime_isInTheZone_soTheDayCanDiffer() {
        val lateEvening = Instant.parse("2026-12-03T18:30:00Z")
        val pattern = DateDisplay.Pattern("yyyy-MM-dd HH:mm")

        LocaleFormat.dateTime(lateEvening, HourCycle.H12, pattern, TimeZone.UTC, "id-ID") shouldBe "2026-12-03 18:30"
        LocaleFormat.dateTime(lateEvening, HourCycle.H12, pattern, TimeZone.of("Asia/Jakarta"), "id-ID") shouldBe "2026-12-04 01:30"
    }

    @Test
    fun relative_isNull_pastItsLimit() {
        val now = Instant.parse("2026-12-03T10:00:00Z")

        LocaleFormat.relative(now - 8.days, now) shouldBe null
        LocaleFormat.relative(now + 2.hours, now, limit = 1.hours) shouldBe null
    }

    @Test
    fun aRange_thatEndsBeforeItStarts_isRefused() {
        assertFailsWith<IllegalArgumentException> { LocaleFormat.range(date, LocalDate(2026, 12, 2)) }
    }

    @Test
    fun time_followsTheHourCycle_andTheLocaleSeparators() {
        val afternoon = LocalTime(14, 5, 9)

        LocaleFormat.time(afternoon, HourCycle.H12, "en-US").spaced() shouldBe "2:05:09 PM"
        LocaleFormat.time(afternoon, HourCycle.H24, "en-US") shouldBe "14:05:09"
        LocaleFormat.time(afternoon, HourCycle.H12, "id-ID").spaced() shouldBe "2.05.09 PM"
        LocaleFormat.time(afternoon, HourCycle.H24, "id-ID") shouldBe "14.05.09"
    }

    @Test
    fun time_atMidnightAndNoon() {
        LocaleFormat.time(LocalTime(0, 0, 0), HourCycle.H12, "en-US").spaced() shouldBe "12:00:00 AM"
        LocaleFormat.time(LocalTime(0, 0, 0), HourCycle.H24, "en-US") shouldBe "00:00:00"
        LocaleFormat.time(LocalTime(12, 0, 0), HourCycle.H12, "en-US").spaced() shouldBe "12:00:00 PM"
        LocaleFormat.time(LocalTime(23, 59, 59), HourCycle.H24, "id-ID") shouldBe "23.59.59"
    }

    @Test
    fun theTwelveHourClock_countsFrom1To12_inEveryLocale() {
        // Found by LocaleFormatPropertyTest: iOS gave Japanese its own 0–11 hour (午前0:00:00), Android 午前12:00:00.
        LocaleFormat.time(LocalTime(0, 0, 0), HourCycle.H12, "ja-JP").filter { it.isDigit() } shouldBe "120000"
        LocaleFormat.time(LocalTime(12, 30, 0), HourCycle.H12, "ja-JP").filter { it.isDigit() } shouldBe "123000"
    }

    @Test
    fun decimal_usesTheLocaleSeparators() {
        LocaleFormat.decimal(3.5, 1, "en-US") shouldBe "3.5"
        LocaleFormat.decimal(3.5, 1, "id-ID") shouldBe "3,5"
        LocaleFormat.decimal(1234.5, 2, "id-ID") shouldBe "1.234,50"
        LocaleFormat.decimal(10.0, 1, "en-US") shouldBe "10.0"
    }

    @Test
    fun decimal_roundsHalfUp() {
        LocaleFormat.decimal(0.25, 1, "en-US") shouldBe "0.3"
        LocaleFormat.decimal(2.5, 0, "en-US") shouldBe "3"
    }

    @Test
    fun decimal_rejectsNegativeFractionDigits() {
        assertFailsWith<IllegalArgumentException> { LocaleFormat.decimal(1.0, -1) }
    }

    @Test
    fun currentLocaleTag_isAWellFormedTag() {
        val tag = currentLocaleTag()
        tag.isNotBlank() shouldBe true
        tag.contains('_') shouldBe false
    }

    // CLDR puts a narrow no-break space before AM/PM on both platforms; compare the words, not the space.
    private fun String.spaced() = replace('\u202F', ' ').replace('\u00A0', ' ')

    @Test
    fun number_isGrouped_withTheDecimalsItHas() {
        LocaleFormat.number(1_500_000, "en-US") shouldBe "1,500,000"
        LocaleFormat.number(1_500_000, "id-ID") shouldBe "1.500.000"
        LocaleFormat.number(18.0, "en-US") shouldBe "18"
        LocaleFormat.number(0.5, "id-ID") shouldBe "0,5"
        LocaleFormat.number(0.1f, "en-US") shouldBe "0.1"
        LocaleFormat.number(-7, "en-US") shouldBe "-7"
        LocaleFormat.number(Long.MAX_VALUE, "en-US") shouldBe "9,223,372,036,854,775,807"
    }

    @Test
    fun number_tooLongToRead_staysShort() {
        (LocaleFormat.number(Double.MAX_VALUE, "en-US").length < 30) shouldBe true
        (LocaleFormat.number(Float.MAX_VALUE, "en-US").length < 30) shouldBe true
    }
}