package com.yandey.kmplate.core.presentation.image

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PreloadWindowTest {
    private val urls = List(20) { "$it" }

    private fun window(urls: List<String?>, visible: IntRange) = PreloadWindow.of(visible, urls::getOrNull)

    @Test
    fun theNextRows_followTheLastVisibleOne() {
        window(urls, 2..4) shouldBe PreloadWindow(visible = setOf("2", "3", "4"), next = setOf("5", "6", "7", "8", "9"))
    }

    @Test
    fun theEndOfTheList_andItsFooter_leaveFewerOrNone() {
        window(urls, 15..17).next shouldBe setOf("18", "19")
        // The footer is a row of its own after the last item.
        window(urls, 17..20) shouldBe PreloadWindow(visible = setOf("17", "18", "19"), next = emptySet())
    }

    @Test
    fun nothingLaidOutYet_loadsNothing() {
        window(urls, IntRange.EMPTY) shouldBe PreloadWindow(emptySet(), emptySet())
        window(emptyList(), 0..0) shouldBe PreloadWindow(emptySet(), emptySet())
    }

    @Test
    fun rowsWithoutAPicture_orWithOneOnTheScreen_areLeftOut() {
        window(listOf("a", null, " ", "a", "b", "b"), 0..0) shouldBe PreloadWindow(visible = setOf("a"), next = setOf("b"))
    }
}