package com.yandey.kmplate.core.designsystem.component

import androidx.compose.ui.text.AnnotatedString
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PhoneMaskTest {
    private val us = PhoneMask(PhoneCountry.US.mask)

    @Test
    fun separators_appear_only_once_the_digits_reach_them() {
        us.format("") shouldBe ""
        us.format("4") shouldBe "(4"
        us.format("415") shouldBe "(415"
        us.format("4155") shouldBe "(415) 5"
        us.format("4155550123") shouldBe "(415) 555-0123"
    }

    @Test
    fun digits_past_the_mask_are_appended_like_the_spec() {
        us.format("415555012399") shouldBe "(415) 555-012399"
    }

    @Test
    fun every_countrys_mask_holds_its_digit_count() {
        PhoneCountry.entries.associateWith { PhoneMask(it.mask).digitCount } shouldBe
            mapOf(PhoneCountry.ID to 11, PhoneCountry.US to 10, PhoneCountry.GB to 10, PhoneCountry.SG to 8, PhoneCountry.JP to 10, PhoneCountry.IN to 10)
    }

    @Test
    fun offsets_round_trip_for_every_cursor_position_and_stay_in_bounds() {
        listOf("", "4", "4155", "4155550123", "415555012399").forEach { digits ->
            val transformed = us.filter(AnnotatedString(digits))
            val mapping = transformed.offsetMapping
            (0..digits.length).forEach { offset ->
                val shown = mapping.originalToTransformed(offset)
                withClue("'$digits' offset $offset → $shown") {
                    (shown in 0..transformed.text.length) shouldBe true
                    mapping.transformedToOriginal(shown) shouldBe offset
                }
            }
            (0..transformed.text.length).forEach { shown ->
                withClue("'$digits' shown $shown") { (mapping.transformedToOriginal(shown) in 0..digits.length) shouldBe true }
            }
        }
    }
}