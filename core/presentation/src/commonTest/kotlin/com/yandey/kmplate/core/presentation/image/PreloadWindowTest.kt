package com.yandey.kmplate.core.presentation.image

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PreloadWindowTest {
    private val urls = List(20) { "$it" }

    private fun window(urls: List<String?>, visible: IntRange) = PreloadWindow.of(visible, urls::getOrNull)

    @Test
    fun theNextRows_followTheLastVisibleOne() {
        window(urls, 0..2) shouldBe PreloadWindow(visible = setOf("0", "1", "2"), near = setOf("3", "4", "5", "6", "7"))
    }

    @Test
    fun theLastRowsThatLeft_comeAfterTheNextOnes() {
        window(urls, 7..8).near.toList() shouldBe listOf("9", "10", "11", "12", "13", "2", "3", "4", "5", "6")
        window(urls, 2..3).near.toList() shouldBe listOf("4", "5", "6", "7", "8", "0", "1")
    }

    @Test
    fun theEndOfTheList_andItsFooter_leaveFewerOrNone() {
        window(urls, 15..17).near.take(3) shouldBe listOf("18", "19", "10")
        // The footer is a row of its own after the last item.
        window(urls, 17..20) shouldBe PreloadWindow(visible = setOf("17", "18", "19"), near = setOf("12", "13", "14", "15", "16"))
    }

    @Test
    fun nothingLaidOutYet_loadsNothing() {
        window(urls, IntRange.EMPTY) shouldBe PreloadWindow(emptySet(), emptySet())
        window(emptyList(), 0..0) shouldBe PreloadWindow(emptySet(), emptySet())
    }

    @Test
    fun rowsWithoutAPicture_orWithOneOnTheScreen_areLeftOut() {
        window(listOf("a", null, " ", "a", "b", "b"), 0..0) shouldBe PreloadWindow(visible = setOf("a"), near = setOf("b"))
    }
}