package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RulesTest {
    private enum class FieldError : Error { INVALID }

    private val ok = Result.Success(Unit)
    private val invalid = Result.Failure(FieldError.INVALID)

    @Test
    fun requireNotBlank_rejectsEmptyAndWhitespaceOnly_includingTabsAndNewlines() {
        listOf("", " ", "\t\n ").forEach { withClue("value=[$it]") { requireNotBlank(it, FieldError.INVALID) shouldBe invalid } }
        requireNotBlank(" a ", FieldError.INVALID) shouldBe ok
    }

    @Test
    fun requireMinLength_acceptsExactlyMin_andRejectsOneLess() {
        requireMinLength("abc", min = 3, error = FieldError.INVALID) shouldBe ok
        requireMinLength("ab", min = 3, error = FieldError.INVALID) shouldBe invalid
    }

    @Test
    fun requireMinLength_ignoresSurroundingSpaces() {
        requireMinLength("  ab  ", min = 3, error = FieldError.INVALID) shouldBe invalid
    }

    @Test
    fun requireMinLength_countsAnEmojiAsOneCharacter() {
        // Each emoji is two UTF-16 chars; counting chars would let two emoji pass a minimum of 3.
        requireMinLength("😀😀", min = 3, error = FieldError.INVALID) shouldBe invalid
        requireMinLength("😀😀😀", min = 3, error = FieldError.INVALID) shouldBe ok
        requireMinLength("åäö", min = 3, error = FieldError.INVALID) shouldBe ok
    }

    @Test
    fun requireMatches_matchesTheWholeTrimmedValue_notAPart() {
        val digits = Regex("[0-9]+")
        requireMatches(" 123 ", digits, FieldError.INVALID) shouldBe ok
        requireMatches("123a", digits, FieldError.INVALID) shouldBe invalid
    }

    @Test
    fun requireChecked_passesOnlyWhenChecked() {
        requireChecked(true, FieldError.INVALID) shouldBe ok
        requireChecked(false, FieldError.INVALID) shouldBe invalid
    }
}