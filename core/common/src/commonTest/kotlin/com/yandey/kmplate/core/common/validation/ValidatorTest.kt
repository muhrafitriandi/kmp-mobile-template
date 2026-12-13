package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.ValidationError.NotANumber
import com.yandey.kmplate.core.common.validation.ValidationError.Required
import com.yandey.kmplate.core.common.validation.ValidationError.TooShort
import com.yandey.kmplate.core.common.validation.ValidationError.TooSmall
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ValidatorTest {
    private val age = Normalize.trim() then Rules.required() then Rules.int() then Rules.atLeast(18)

    @Test
    fun then_submitsTheParsedValue_andStopsAtTheFirstFailure() {
        age.validate(" 21 ") shouldBe Result.Success(21)
        age.validate("") shouldBe Result.Failure(Required)
        age.validate("abc") shouldBe Result.Failure(NotANumber)
        age.validate("17") shouldBe Result.Failure(TooSmall(18))
    }

    @Test
    fun then_neverRunsTheNextRuleAfterAFailure() {
        var ran = false
        val rule = Rules.required() then Validator<String, String, Nothing> {
            ran = true
            Result.Success(it)
        }
        rule.validate(" ")
        ran shouldBe false
    }

    @Test
    fun and_checksTheSameInput_keepsTheFirstOutput_andStopsAtTheFirstFailure() {
        val rule = Rules.length(min = 3) and Rules.matches(Regex("[a-z]+"))
        rule.validate("abc") shouldBe Result.Success("abc")
        rule.validate("ab") shouldBe Result.Failure(TooShort(3))
        rule.validate("ABC") shouldBe Result.Failure(ValidationError.InvalidFormat)
        rule.validate("AB") shouldBe Result.Failure(TooShort(3))
    }

    @Test
    fun all_collectsEveryFailure_inOrder_forAChecklist() {
        val password = all(Rules.length(min = 8), Rules.matches(Regex(".*[0-9].*")), Rules.matches(Regex(".*[A-Z].*")))
        password.validate("Secret123") shouldBe Result.Success("Secret123")
        password.validate("abc") shouldBe Result.Failure(AllFailed(listOf(TooShort(8), ValidationError.InvalidFormat, ValidationError.InvalidFormat)))
        password.validate("abcdefgh1") shouldBe Result.Failure(AllFailed(listOf(ValidationError.InvalidFormat)))
    }

    @Test
    fun optional_letsEmptyAndInvisibleInputPassAsNull_andChecksTheRest() {
        val rule = Rules.int().optional()
        rule.validate("") shouldBe Result.Success(null)
        rule.validate(" \u200B ") shouldBe Result.Success(null)
        rule.validate("5") shouldBe Result.Success(5)
        rule.validate("x") shouldBe Result.Failure(NotANumber)
    }

    @Test
    fun map_and_mapError_transformTheOutcome() {
        val doubled = Rules.int() map { it * 2 }
        doubled.validate("4") shouldBe Result.Success(8)
        val own = Rules.required() mapError { OwnError }
        own.validate("") shouldBe Result.Failure(OwnError)
        own.validate("a") shouldBe Result.Success("a")
    }

    private data object OwnError : com.yandey.kmplate.core.common.result.Error
}