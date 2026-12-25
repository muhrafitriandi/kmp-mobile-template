package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.ValidationError.DigitsOnly
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidEmail
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidFormat
import com.yandey.kmplate.core.common.validation.ValidationError.MustMatch
import com.yandey.kmplate.core.common.validation.ValidationError.NotADate
import com.yandey.kmplate.core.common.validation.ValidationError.NotANumber
import com.yandey.kmplate.core.common.validation.ValidationError.NotAfter
import com.yandey.kmplate.core.common.validation.ValidationError.NotAnOption
import com.yandey.kmplate.core.common.validation.ValidationError.NotBefore
import com.yandey.kmplate.core.common.validation.ValidationError.NotChecked
import com.yandey.kmplate.core.common.validation.ValidationError.Required
import com.yandey.kmplate.core.common.validation.ValidationError.TooLarge
import com.yandey.kmplate.core.common.validation.ValidationError.TooLong
import com.yandey.kmplate.core.common.validation.ValidationError.TooShort
import com.yandey.kmplate.core.common.validation.ValidationError.TooSmall
import com.yandey.kmplate.core.common.validation.ValidationError.TooYoung
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Instant

/** Table-driven: each row is an input and what the rule must return for it. */
class RulesTest {
    private fun <I, O> Validator<I, O, *>.accepts(vararg rows: Pair<I, O>) = rows.forEach { (input, output) ->
        withClue("input=[$input]") { validate(input) shouldBe Result.Success(output) }
    }

    private fun <I> Validator<I, *, *>.rejects(vararg rows: Pair<I, Error>) = rows.forEach { (input, error) ->
        withClue("input=[$input]") { validate(input) shouldBe Result.Failure(error) }
    }

    private fun <I> Validator<I, I, *>.acceptsUnchanged(vararg inputs: I) = accepts(*inputs.map { it to it }.toTypedArray())

    @Test
    fun required_rejectsTextAUserWouldSeeAsEmpty() {
        Rules.required().rejects(
            "" to Required,
            " " to Required,
            "\t\n " to Required,
            "\u00A0" to Required, // no-break space
            "\u200B" to Required, // zero-width space: isBlank() alone lets it through
            "\u200E\u200F\uFEFF" to Required, // direction marks and a BOM
        )
        Rules.required().acceptsUnchanged(" a ", "😀", "مرحبا")
    }

    @Test
    fun present_rejectsNoChoice() {
        Rules.present<String>().rejects(null to Required)
        Rules.present<String>().accepts("id" to "id")
    }

    @Test
    fun length_countsTrimmedCharacters_atBothEnds() {
        val rule = Rules.length(min = 3, max = 5)
        rule.acceptsUnchanged("abc", "abcde", "  abc  ", "😀😀😀", "åäö", "שלום")
        rule.rejects(
            "ab" to TooShort(3),
            "  ab  " to TooShort(3), // surrounding spaces never satisfy a minimum
            "😀😀" to TooShort(3), // four UTF-16 chars, two characters
            "abcdef" to TooLong(5),
            "😀😀😀😀😀😀" to TooLong(5),
        )
        // Broken UTF-16 (a lone low surrogate, here first) is counted, never dropped or paired with its neighbour.
        rule.acceptsUnchanged("\uDC00ab", "a\uDC00b")
    }

    @Test
    fun length_countsWhatAUserSees_asOne() {
        val one = Rules.length(min = 1, max = 1)
        val two = Rules.length(min = 2, max = 2)

        one.acceptsUnchanged(
            "😀", "👍🏽", "🇮🇩", "👨\u200D👩\u200D👧", "👩🏽\u200D🚀", "❤\uFE0F\u200D🔥", "1\uFE0F\u20E3",
            "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC73\uDB40\uDC63\uDB40\uDC74\uDB40\uDC7F", // Scotland
            "e\u0301", "a\u0308\u0301", "กำ", "नि", "\u1112\u1161\u11AB", "한", "\u1112\uC560",
        )
        two.acceptsUnchanged("🇮🇩🇯🇵", "😀😀", "👨👩", "각하", "กก", "a\u200Db", "ae\u0301")
        // Three halves: a flag and one left over.
        two.acceptsUnchanged("🇮🇩🇯", "🇮x")
    }

    @Test
    fun length_refusesACharacterBuiltFromAbsurdlyManyParts() {
        Rules.length(max = 20).rejects("a" + "\u0301".repeat(400) to TooLong(20))
        Rules.length(max = 20).acceptsUnchanged("e\u0301".repeat(20))
        Rules.length().acceptsUnchanged("a".repeat(1000)) // no limit: no overflow
    }

    @Test
    fun length_refusesImpossibleLimits() {
        shouldThrow<IllegalArgumentException> { Rules.length(min = 5, max = 4) }
        shouldThrow<IllegalArgumentException> { Rules.length(min = -1) }
    }

    @Test
    fun matches_needsTheWholeTrimmedInput_notAPart() {
        val rule = Rules.matches(Regex("[a-z]+"))
        rule.acceptsUnchanged(" abc ")
        rule.rejects("abc1" to InvalidFormat, "" to InvalidFormat)
    }

    @Test
    fun email_isPragmatic() {
        Rules.email().acceptsUnchanged("a@b.co", " name.surname+tag@mail.example.id ", "ü@例え.jp")
        Rules.email().rejects(
            "" to InvalidEmail,
            "a@b" to InvalidEmail,
            "@b.co" to InvalidEmail,
            "a@@b.co" to InvalidEmail,
            "a b@c.co" to InvalidEmail,
            "a@b.co\nx@y.z" to InvalidEmail,
        )
    }

    @Test
    fun digitsOnly_acceptsAsciiDigitsOnly() {
        Rules.digitsOnly().acceptsUnchanged("0123", " 42 ")
        Rules.digitsOnly().rejects("" to DigitsOnly, "-1" to DigitsOnly, "1 2" to DigitsOnly, "١٢" to DigitsOnly, "12a" to DigitsOnly)
    }

    @Test
    fun int_parses_andNeverWrapsAround() {
        Rules.int().accepts("18" to 18, " -5 " to -5, "+7" to 7, "007" to 7, "2147483647" to Int.MAX_VALUE, "-2147483648" to Int.MIN_VALUE)
        Rules.int().rejects(
            "" to NotANumber,
            "1.5" to NotANumber,
            "1e3" to NotANumber,
            "١٨" to NotANumber, // Arabic-Indic digits
            "18 years" to NotANumber,
            "2147483648" to TooLarge(Int.MAX_VALUE),
            "99999999999999999999" to TooLarge(Int.MAX_VALUE),
            "-2147483649" to TooSmall(Int.MIN_VALUE),
        )
    }

    @Test
    fun decimal_parsesDotNotation_only() {
        Rules.decimal().accepts("1.5" to 1.5, " 2 " to 2.0, "-0.25" to -0.25, ".5" to 0.5, "3." to 3.0)
        Rules.decimal().rejects(
            "" to NotANumber,
            "1,5" to NotANumber, // run Normalize.number first
            "NaN" to NotANumber,
            "Infinity" to NotANumber,
            "1e5" to NotANumber,
            "." to NotANumber,
            "1".repeat(400) to TooLarge(Double.MAX_VALUE),
            "-" + "1".repeat(400) to TooSmall(-Double.MAX_VALUE),
        )
    }

    @Test
    fun atLeast_atMost_between_areInclusive() {
        Rules.atLeast(18).acceptsUnchanged(18, Int.MAX_VALUE)
        Rules.atLeast(18).rejects(17 to TooSmall(18), Int.MIN_VALUE to TooSmall(18))
        Rules.atMost(1.5).acceptsUnchanged(1.5, -1.0)
        Rules.atMost(1.5).rejects(1.51 to TooLarge(1.5))
        Rules.between(1, 3).acceptsUnchanged(1, 3)
        Rules.between(2, 2).acceptsUnchanged(2) // one allowed value is a valid range
        Rules.between(1, 3).rejects(0 to TooSmall(1), 4 to TooLarge(3))
        shouldThrow<IllegalArgumentException> { Rules.between(3, 1) }
    }

    @Test
    fun date_parsesIso_andRejectsImpossibleDays() {
        Rules.date().accepts("2008-02-29" to LocalDate(2008, 2, 29), " 2000-01-01 " to LocalDate(2000, 1, 1))
        Rules.date().rejects("2007-02-29" to NotADate, "2008-13-01" to NotADate, "29/02/2008" to NotADate, "" to NotADate)
    }

    @Test
    fun before_after_areStrict() {
        val day = LocalDate(2026, 1, 1)
        Rules.before(day).acceptsUnchanged(LocalDate(2025, 12, 31))
        Rules.before(day).rejects(day to NotBefore(day))
        Rules.after(day).acceptsUnchanged(LocalDate(2026, 1, 2))
        Rules.after(day).rejects(day to NotAfter(day))
    }

    @Test
    fun minAge_turnsTrueOnTheBirthday_andAFebruary29BirthdayOnFebruary28() {
        val onMarch1 = Rules.minAge(18, clockAt("2026-03-01T00:00:00Z"), TimeZone.UTC)
        val onFebruary28 = Rules.minAge(18, clockAt("2026-02-28T00:00:00Z"), TimeZone.UTC)
        val onFebruary27 = Rules.minAge(18, clockAt("2026-02-27T23:59:59Z"), TimeZone.UTC)

        onMarch1.acceptsUnchanged(LocalDate(2008, 3, 1), LocalDate(2008, 2, 29))
        onMarch1.rejects(LocalDate(2008, 3, 2) to TooYoung(18), LocalDate(2030, 1, 1) to TooYoung(18))
        onFebruary28.acceptsUnchanged(LocalDate(2008, 2, 29))
        onFebruary27.rejects(LocalDate(2008, 2, 29) to TooYoung(18))
        shouldThrow<IllegalArgumentException> { Rules.minAge(-1, Clock.System) }
        Rules.minAge(0, clockAt("2026-03-01T00:00:00Z"), TimeZone.UTC).acceptsUnchanged(LocalDate(2026, 3, 1)) // born today is age 0
    }

    @Test
    fun minAge_readsTodayInTheGivenTimeZone() {
        // 2026-03-01 in Jakarta (UTC+7) while it is still 2026-02-28 in UTC.
        val clock = clockAt("2026-02-28T20:00:00Z")
        Rules.minAge(18, clock, TimeZone.of("Asia/Jakarta")).acceptsUnchanged(LocalDate(2008, 3, 1))
        Rules.minAge(18, clock, TimeZone.UTC).rejects(LocalDate(2008, 3, 1) to TooYoung(18))
    }

    @Test
    fun choices() {
        Rules.checked().accepts(true to true)
        Rules.checked().rejects(false to NotChecked)
        Rules.oneOf(listOf("id", "en")).acceptsUnchanged("id")
        Rules.oneOf(listOf("id", "en")).rejects("ID" to NotAnOption)
        Rules.sameAs("secret1").acceptsUnchanged("secret1")
        Rules.sameAs("secret1").rejects("secret1 " to MustMatch, "" to MustMatch)
    }

    @Test
    fun rule_isTheEscapeHatch_withTheFormsOwnError() {
        val noSpaces = Rules.rule<String, SampleError>(SampleError.HAS_SPACES) { ' ' !in it }
        noSpaces.acceptsUnchanged("nospace")
        noSpaces.rejects("has space" to SampleError.HAS_SPACES)
    }

    private enum class SampleError : Error { HAS_SPACES }

    private fun clockAt(iso: String) = object : Clock {
        override fun now() = Instant.parse(iso)
    }
}