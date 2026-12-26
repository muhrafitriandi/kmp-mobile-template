package com.yandey.kmplate.core.designsystem.component

import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Same scoring as the spec's `passwordScore` (components.js): 4 rules + a length bonus, out of 5. */
class PasswordStrengthTest {
    private fun ratio(password: String, minLength: Int = 8) = PasswordStrength.of(password, minLength).ratio

    @Test
    fun an_empty_password_scores_zero_even_though_no_rule_is_met() {
        ratio("") shouldBe 0f
        PasswordStrength.of("", 8).level shouldBe PasswordStrength.Level.Weak
    }

    @Test
    fun the_length_rule_starts_exactly_at_minLength_and_the_bonus_at_minLength_plus_4() {
        PasswordStrength.of("aaaaaaa", 8).longEnough shouldBe false
        PasswordStrength.of("aaaaaaaa", 8).longEnough shouldBe true
        ratio("aaaaaaaaaaa") shouldBe 1 / 5f
        ratio("aaaaaaaaaaaa") shouldBe 2 / 5f
    }

    @Test
    fun levels_split_at_0_4_and_0_8() {
        PasswordStrength.of("abc", 8).level shouldBe PasswordStrength.Level.Weak
        PasswordStrength.of("glacier26", 8).level shouldBe PasswordStrength.Level.Fair
        PasswordStrength.of("Glacier26!", 8).level shouldBe PasswordStrength.Level.Strong
        ratio("Glacier-2026!") shouldBe 1f
    }

    @Test
    fun letters_and_digits_are_ASCII_only_so_accented_letters_and_emoji_count_as_symbols() {
        PasswordStrength.of("é", 8).hasSymbol shouldBe true
        PasswordStrength.of("é", 8).mixedCase shouldBe false
        PasswordStrength.of("😀", 8).hasSymbol shouldBe true
        PasswordStrength.of("٣", 8).hasNumber shouldBe false
    }

    @Test
    fun length_counts_UTF_16_units_like_the_spec_so_one_emoji_is_two_characters() {
        PasswordStrength.of("😀😀😀😀", 8).longEnough shouldBe true
    }

    @Test
    fun mixed_case_needs_both_cases() {
        PasswordStrength.of("abc", 8).mixedCase shouldBe false
        PasswordStrength.of("ABC", 8).mixedCase shouldBe false
        PasswordStrength.of("aB", 8).mixedCase shouldBe true
    }

    @Test
    fun a_typed_password_fills_at_least_one_segment_and_a_strong_one_all() {
        PasswordStrength.of("abc", 8).filledSegments(4) shouldBe 1
        PasswordStrength.of("Glacier-2026!", 8).filledSegments(4) shouldBe 4
    }
}