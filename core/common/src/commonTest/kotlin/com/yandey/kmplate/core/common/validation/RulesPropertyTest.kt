package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.ValidationError.DigitsOnly
import com.yandey.kmplate.core.common.validation.ValidationError.TooLarge
import com.yandey.kmplate.core.common.validation.ValidationError.TooLong
import com.yandey.kmplate.core.common.validation.ValidationError.TooShort
import com.yandey.kmplate.core.common.validation.ValidationError.TooSmall
import com.yandey.kmplate.core.common.validation.ValidationError.TooYoung
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.codepoints
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Instant

/** Random input for the validation rules and normalizers (ADR 0028): round trips, limits, and text no rule may throw on. */
class RulesPropertyTest {
    private val spaces = Arb.element("", " ", "  ", "\t", "\n ")
    private val digits = Arb.string(1..30, "0123456789")
    private val dates = Arb.bind(Arb.int(1..9999), Arb.int(1..12), Arb.int(1..28)) { y, m, d -> LocalDate(y, m, d) }

    @Test
    fun anyInt_typedWithSpacesAndASign_readsBackAsItself() = runTest {
        checkAll(Arb.int(), spaces, spaces) { value, before, after ->
            val sign = if (value >= 0) "+" else ""

            Rules.int().validate("$before$value$after") shouldBe Result.Success(value)
            Rules.int().validate("$sign$value") shouldBe Result.Success(value)
        }
    }

    @Test
    fun aWholeNumberOutsideTheIntRange_isTooLargeOrTooSmall_neverWrapsAround() = runTest {
        // Int.MIN_VALUE is one further from zero than Int.MAX_VALUE, so the negative side starts at -(Int.MAX_VALUE + 2).
        checkAll(Arb.long(Int.MAX_VALUE + 1L..Long.MAX_VALUE - 1), digits) { value, more ->
            Rules.int().validate("$value") shouldBe Result.Failure(TooLarge(Int.MAX_VALUE))
            Rules.int().validate("-${value + 1}") shouldBe Result.Failure(TooSmall(Int.MIN_VALUE))
            Rules.int().validate("$value$more") shouldBe Result.Failure(TooLarge(Int.MAX_VALUE))
        }
    }

    @Test
    fun aNumberWithGroupingAndADecimalSeparator_normalizesToTheSameDecimal() = runTest {
        val separators = Arb.element(',' to '.', ',' to ' ', ',' to '\u00A0', ',' to '\u202F', '.' to ',', '.' to '\'', '.' to ' ')
        checkAll(Arb.long(0..Long.MAX_VALUE), Arb.string(0..6, "0123456789"), separators) { whole, fraction, (decimal, group) ->
            val grouped = whole.toString().reversed().chunked(3).joinToString("$group").reversed()
            val typed = if (fraction.isEmpty()) grouped else "$grouped$decimal$fraction"
            val expected = if (fraction.isEmpty()) "$whole" else "$whole.$fraction"

            val normalized = Normalize.number(decimal, group).validate(" $typed ")

            normalized shouldBe Result.Success(expected)
            Rules.decimal().validate(expected) shouldBe Result.Success(expected.toDouble())
        }
    }

    @Test
    fun theLength_countsWhatTheUserSees_oneEmojiIsOne_surroundingSpacesAreNone() = runTest {
        val letters = Arb.list(Arb.element("a", "é", "中", "ß", "😀", "𝄞", "🇮🇩", "👨\u200D👩\u200D👧", "e\u0301", "한"), 0..20)
        checkAll(letters, spaces, Arb.int(0..20), Arb.int(0..20)) { typed, padding, a, b ->
            val (min, max) = minOf(a, b) to maxOf(a, b)
            val input = "$padding${typed.joinToString("")}$padding"
            val expected = when {
                typed.size < min -> Result.Failure(TooShort(min))
                typed.size > max -> Result.Failure(TooLong(max))
                else -> Result.Success(input)
            }

            Rules.length(min, max).validate(input) shouldBe expected
        }
    }

    @Test
    fun digitsOnly_acceptsTheDigits0To9_andNothingElseAnywhere() = runTest {
        // Other scripts' digits look like digits but aren't 0–9: Arabic-Indic, full-width, Devanagari.
        val notADigit = Arb.element("-", "+", ".", ",", " ", "a", "\u0663", "\uFF11", "\u0967", "\u200B")
        checkAll(digits, notADigit, Arb.int(0..30)) { number, other, at ->
            val position = at.coerceAtMost(number.length)
            val inside = number.substring(0, position) + other + number.substring(position)

            Rules.digitsOnly().validate(number) shouldBe Result.Success(number)
            if (inside.trim() != number) Rules.digitsOnly().validate(inside) shouldBe Result.Failure(DigitsOnly)
        }
    }

    @Test
    fun anyIsoDate_readsBackAsItself() = runTest {
        checkAll(dates) { date ->
            Rules.date().validate(date.toString()) shouldBe Result.Success(date)
        }
    }

    @Test
    fun theMinimumAge_letsInEveryoneOlder_andNoOneYounger() = runTest {
        checkAll(dates, Arb.int(0..120), dates) { today, years, birthDate ->
            val rule = Rules.minAge(years, clockAt(today), TimeZone.UTC)
            val youngestAllowed = today.minus(years, DateTimeUnit.YEAR)

            rule.validate(youngestAllowed) shouldBe Result.Success(youngestAllowed)
            // A day younger is too young, except someone born on 29 February, who turns older on the 28th (minAge's KDoc).
            val dayYounger = youngestAllowed.plus(1, DateTimeUnit.DAY)
            if (dayYounger.day != 29) rule.validate(dayYounger) shouldBe Result.Failure(TooYoung(years))
            if (birthDate <= youngestAllowed) rule.validate(birthDate) shouldBe Result.Success(birthDate)
            if (birthDate > today) rule.validate(birthDate) shouldBe Result.Failure(TooYoung(years))
        }
    }

    @Test
    fun noRule_throwsOnAnyText() = runTest {
        val rules = listOf(Rules.int(), Rules.decimal(), Rules.length(1, 5), Rules.email(), Rules.digitsOnly(), Rules.date())
        checkAll(Arb.string(0..40, Arb.codepoints())) { text ->
            rules.forEach { it.validate(text) }
            Normalize.number(',', '.').validate(text)
        }
    }

    private fun clockAt(date: LocalDate): Clock = object : Clock {
        override fun now(): Instant = date.atStartOfDayIn(TimeZone.UTC)
    }
}