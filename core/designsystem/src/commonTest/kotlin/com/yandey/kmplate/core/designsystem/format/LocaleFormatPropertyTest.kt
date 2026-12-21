package com.yandey.kmplate.core.designsystem.format

import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.math.pow
import kotlin.test.Test

/**
 * Random dates, times, numbers and locales (ADR 0028). Runs on the host JVM (java.time) and the iOS simulator
 * (Foundation), so both platforms keep the same guarantees. The locales write digits 0–9.
 */
class LocaleFormatPropertyTest {
    private val locales = Arb.element(
        "en-US", "en-GB", "id-ID", "de-DE", "fr-FR", "es-ES", "it-IT", "nl-NL", "pt-BR", "sv-SE", "pl-PL", "ru-RU",
        "tr-TR", "ja-JP", "ko-KR", "zh-CN", "zh-TW", "vi-VN", "fi-FI", "de-CH",
    )
    private val times = Arb.bind(Arb.int(0..23), Arb.int(0..59), Arb.int(0..59)) { h, m, s -> LocalTime(h, m, s) }
    private val dates = Arb.bind(Arb.int(1900..2100), Arb.int(1..12), Arb.int(1..28)) { y, m, d -> LocalDate(y, m, d) }

    // Patterns like a localized time pattern: one hour field among minutes, seconds, a day period and quoted text.
    private val patterns = Arb.bind(
        Arb.element("h", "hh", "H", "HH", "k", "K"),
        Arb.list(Arb.element("mm", "ss", "a", "B", ":", ".", " ", "'h'", "'o''clock'"), 0..9),
        Arb.int(0..9),
    ) { hour, rest, at -> rest.toMutableList().apply { add(at.coerceAtMost(size), hour) }.joinToString("") }

    @Test
    fun aTime_showsItsHourMinuteAndSecond_inTheChosenCycle() = runTest {
        checkAll(times, Arb.enum<HourCycle>(), locales) { time, cycle, locale ->
            val hour = if (cycle == HourCycle.H24) time.hour else (time.hour % 12).let { if (it == 0) 12 else it }

            numbersIn(LocaleFormat.time(time, cycle, locale)) shouldBe listOf(hour, time.minute, time.second)
        }
    }

    @Test
    fun twoDifferentTimes_neverLookTheSame_morningAndAfternoonIncluded() = runTest {
        checkAll(times, Arb.enum<HourCycle>(), locales) { time, cycle, locale ->
            val twelveHoursLater = LocalTime((time.hour + 12) % 24, time.minute, time.second)

            LocaleFormat.time(time, cycle, locale) shouldNotBe LocaleFormat.time(twelveHoursLater, cycle, locale)
        }
    }

    @Test
    fun twoDifferentDates_neverLookTheSame_andShowTheYear() = runTest {
        checkAll(dates, dates, locales) { first, second, locale ->
            val shown = LocaleFormat.mediumDate(first, locale)

            shown shouldContain first.year.toString()
            if (first != second) shown shouldNotBe LocaleFormat.mediumDate(second, locale)
        }
    }

    @Test
    fun aDecimal_hasExactlyItsDigits_andReadsBackWithinHalfTheLastOne() = runTest {
        checkAll(Arb.numericDouble(-1e9, 1e9), Arb.int(0..6), locales) { value, digits, locale ->
            val decimalSeparator = LocaleFormat.decimal(1.5, 1, locale).single { !it.isDigit() }
            val shown = LocaleFormat.decimal(value, digits, locale)
            // Keep the digits, the decimal separator and a minus sign (some locales write U+2212).
            val plain = shown.filter { it.isDigit() || it == decimalSeparator || it == '-' || it == '\u2212' }
            val fraction = plain.substringAfter(decimalSeparator, missingDelimiterValue = "")

            fraction.length shouldBe digits
            val read = plain.replace('\u2212', '-').replace(decimalSeparator, '.').toDouble()
            read shouldBe (value plusOrMinus HALF * 10.0.pow(-digits) + TOLERANCE * kotlin.math.abs(value))
        }
    }

    @Test
    fun changingTheHourCycle_twice_changesNothingMore_andKeepsQuotedText() = runTest {
        checkAll(patterns, Arb.enum<HourCycle>()) { pattern, cycle ->
            val changed = pattern.withHourCycle(cycle)

            changed.withHourCycle(cycle) shouldBe changed
            QUOTED.findAll(pattern).forEach { changed shouldContain it.value }
        }
    }

    private fun numbersIn(text: String): List<Int> = Regex("[0-9]+").findAll(text).map { it.value.toInt() }.toList()

    private companion object {
        const val HALF = 0.5
        const val TOLERANCE = 1e-12
        val QUOTED = Regex("'[^']+'")
    }
}