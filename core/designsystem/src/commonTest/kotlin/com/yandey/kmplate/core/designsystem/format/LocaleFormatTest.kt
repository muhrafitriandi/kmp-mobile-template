package com.yandey.kmplate.core.designsystem.format

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertFailsWith

// Runs on the host JVM (the Android actual) and the iOS simulator: both platforms use CLDR data, so the strings match.
class LocaleFormatTest {
    private val date = LocalDate(2026, 12, 3)

    @Test
    fun mediumDate_followsTheLocale() {
        LocaleFormat.mediumDate(date, "en-US") shouldBe "Dec 3, 2026"
        LocaleFormat.mediumDate(date, "id-ID") shouldBe "3 Des 2026"
    }

    @Test
    fun mediumDate_keepsTheCalendarDay_atTheEdgesOfTheYear() {
        LocaleFormat.mediumDate(LocalDate(2026, 1, 1), "id-ID") shouldBe "1 Jan 2026"
        LocaleFormat.mediumDate(LocalDate(2026, 12, 31), "en-US") shouldBe "Dec 31, 2026"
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
}