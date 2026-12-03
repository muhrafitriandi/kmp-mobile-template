package com.yandey.kmplate.core.designsystem.component

import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** What CountBadge shows for a count: the spec caps it at 999+. */
class CountBadgeTest {
    @Test
    fun counts_up_to_999_show_as_is() {
        badgeText(0) shouldBe "0"
        badgeText(7) shouldBe "7"
        badgeText(BADGE_MAX_COUNT) shouldBe "999"
    }

    @Test
    fun counts_past_999_show_999_plus() {
        badgeText(BADGE_MAX_COUNT + 1) shouldBe "999+"
        badgeText(Int.MAX_VALUE) shouldBe "999+"
    }

    @Test
    fun a_negative_count_shows_zero_instead_of_a_minus_sign() {
        badgeText(-1) shouldBe "0"
        badgeText(Int.MIN_VALUE) shouldBe "0"
    }
}