package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals

class RulesTest {
    private enum class FieldError : Error { INVALID }

    private val ok = Result.Success(Unit)
    private val invalid = Result.Failure(FieldError.INVALID)

    @Test
    fun requireNotBlank_rejectsEmptyAndWhitespaceOnly_includingTabsAndNewlines() {
        listOf("", " ", "\t\n ").forEach { assertEquals(invalid, requireNotBlank(it, FieldError.INVALID), "value=[$it]") }
        assertEquals(ok, requireNotBlank(" a ", FieldError.INVALID))
    }

    @Test
    fun requireMinLength_acceptsExactlyMin_andRejectsOneLess() {
        assertEquals(ok, requireMinLength("abc", min = 3, error = FieldError.INVALID))
        assertEquals(invalid, requireMinLength("ab", min = 3, error = FieldError.INVALID))
    }

    @Test
    fun requireMinLength_ignoresSurroundingSpaces() {
        assertEquals(invalid, requireMinLength("  ab  ", min = 3, error = FieldError.INVALID))
    }

    @Test
    fun requireMinLength_countsAnEmojiAsOneCharacter() {
        // Each emoji is two UTF-16 chars; counting chars would let two emoji pass a minimum of 3.
        assertEquals(invalid, requireMinLength("😀😀", min = 3, error = FieldError.INVALID))
        assertEquals(ok, requireMinLength("😀😀😀", min = 3, error = FieldError.INVALID))
        assertEquals(ok, requireMinLength("åäö", min = 3, error = FieldError.INVALID))
    }

    @Test
    fun requireMatches_matchesTheWholeTrimmedValue_notAPart() {
        val digits = Regex("[0-9]+")
        assertEquals(ok, requireMatches(" 123 ", digits, FieldError.INVALID))
        assertEquals(invalid, requireMatches("123a", digits, FieldError.INVALID))
    }

    @Test
    fun requireChecked_passesOnlyWhenChecked() {
        assertEquals(ok, requireChecked(true, FieldError.INVALID))
        assertEquals(invalid, requireChecked(false, FieldError.INVALID))
    }
}