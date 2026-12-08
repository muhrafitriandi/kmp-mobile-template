package com.yandey.kmplate.core.designsystem.component

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The pure parts of CalendarStrip (which week to show) and RatingBar (rounding and the shown number). */
class SelectionMathTest {
    @Test
    fun the_week_starts_on_the_chosen_first_day() {
        val thursday = LocalDate(2026, 6, 18)
        weekOf(thursday, FirstDayOfWeek.Monday).first() shouldBe LocalDate(2026, 6, 15)
        weekOf(thursday, FirstDayOfWeek.Sunday).first() shouldBe LocalDate(2026, 6, 14)
    }

    @Test
    fun a_Sunday_is_the_last_day_of_a_Monday_week_and_the_first_of_a_Sunday_week() {
        val sunday = LocalDate(2026, 6, 21)
        weekOf(sunday, FirstDayOfWeek.Monday).last() shouldBe sunday
        weekOf(sunday, FirstDayOfWeek.Sunday).first() shouldBe sunday
    }

    @Test
    fun a_week_can_cross_the_end_of_a_year() {
        weekOf(LocalDate(2027, 1, 1), FirstDayOfWeek.Monday) shouldBe
            (28..31).map { LocalDate(2026, 12, it) } + (1..3).map { LocalDate(2027, 1, it) }
    }

    @Test
    fun ratings_round_to_the_nearest_half_or_whole_step() {
        RatingMath.round(3.24f, allowHalf = true) shouldBe 3f
        RatingMath.round(3.3f, allowHalf = true) shouldBe 3.5f
        RatingMath.round(3.74f, allowHalf = true) shouldBe 3.5f
        RatingMath.round(3.5f, allowHalf = false) shouldBe 4f
        RatingMath.round(0f, allowHalf = true) shouldBe 0f
    }

    @Test
    fun the_shown_rating_has_one_decimal() {
        RatingMath.format(3.5f, "en-US") shouldBe "3.5"
        RatingMath.format(10f, "en-US") shouldBe "10.0"
        RatingMath.format(0f, "en-US") shouldBe "0.0"
        RatingMath.format(3.5f, "id-ID") shouldBe "3,5"
    }

    @Test
    fun ratingFill_startsAtTheStartEdge_inBothDirections() {
        RatingMath.fillSpan(width = 24f, fill = 0.5f, rtl = false) shouldBe 0f..12f
        RatingMath.fillSpan(width = 24f, fill = 0.5f, rtl = true) shouldBe 12f..24f
        RatingMath.fillSpan(width = 24f, fill = 1f, rtl = true) shouldBe 0f..24f
        RatingMath.fillSpan(width = 24f, fill = 0f, rtl = false) shouldBe 0f..0f
    }

    @Test
    fun ratingTap_theStartHalfPicksTheHalfStep_inBothDirections() {
        RatingMath.pick(index = 2, x = 5f, width = 24f, allowHalf = true, rtl = false) shouldBe 2.5f
        RatingMath.pick(index = 2, x = 20f, width = 24f, allowHalf = true, rtl = false) shouldBe 3f
        RatingMath.pick(index = 2, x = 20f, width = 24f, allowHalf = true, rtl = true) shouldBe 2.5f
        RatingMath.pick(index = 2, x = 12f, width = 24f, allowHalf = true, rtl = false) shouldBe 3f
        RatingMath.pick(index = 0, x = -10f, width = 24f, allowHalf = true, rtl = false) shouldBe 0.5f
        RatingMath.pick(index = 2, x = 5f, width = 24f, allowHalf = false, rtl = false) shouldBe 3f
    }
}