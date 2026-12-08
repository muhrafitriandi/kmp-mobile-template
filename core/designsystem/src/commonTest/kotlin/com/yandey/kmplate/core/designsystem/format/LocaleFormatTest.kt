package com.yandey.kmplate.core.designsystem.format

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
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
}