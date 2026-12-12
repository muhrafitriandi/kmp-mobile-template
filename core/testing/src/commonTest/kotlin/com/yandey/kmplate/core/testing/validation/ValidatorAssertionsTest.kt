package com.yandey.kmplate.core.testing.validation

import com.yandey.kmplate.core.common.validation.Normalize
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.common.validation.atLeast
import com.yandey.kmplate.core.common.validation.date
import com.yandey.kmplate.core.common.validation.int
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.common.validation.required
import com.yandey.kmplate.core.common.validation.then
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class ValidatorAssertionsTest {
    private val age = Normalize.trim() then Rules.required() then Rules.int() then Rules.atLeast(18)

    @Test
    fun assertValid_returnsTheParsedValue_andFailsNamingTheError() {
        age.assertValid(" 21 ") shouldBe 21
        shouldThrow<AssertionError> { age.assertValid("17") }.message shouldContain "TooSmall"
    }

    @Test
    fun assertInvalid_returnsTheError_andFailsNamingTheParsedValue() {
        age.assertInvalid("abc") shouldBe ValidationError.NotANumber
        shouldThrow<AssertionError> { age.assertInvalid("30") }.message shouldContain "30"
    }

    @Test
    fun tables_nameTheFailingRow() {
        age.shouldAccept("18" to 18, "+19" to 19)
        age.shouldReject("" to ValidationError.Required, "17" to ValidationError.TooSmall(18))
        shouldThrow<AssertionError> { age.shouldAccept("18" to 18, "x" to 0) }.message shouldContain "input=[x]"
        shouldThrow<AssertionError> { age.shouldReject("20" to ValidationError.Required) }.message shouldContain "input=[20]"
    }

    @Test
    fun theAdversarialGroups_breakTheRulesTheyTarget() {
        Rules.required().shouldRejectAll(AdversarialInputs.blank)
        Rules.int().shouldRejectAll(AdversarialInputs.numbersThatOverflowOrLookLikeNumbers)
        Rules.date().assertInvalid(AdversarialInputs.IMPOSSIBLE_LEAP_DAY) shouldBe ValidationError.NotADate
        Rules.date().assertValid(AdversarialInputs.REAL_LEAP_DAY) shouldBe AdversarialInputs.leapDays[1]
        // The emoji count as one character each only when a grapheme is one code point.
        Rules.length(max = 1).assertValid(AdversarialInputs.emoji.first()) shouldBe "😀"
        Rules.required().shouldAccept(*AdversarialInputs.rightToLeft.map { it to it }.toTypedArray())
        shouldThrow<AssertionError> { Rules.required().shouldRejectAll(listOf("a")) }
    }
}