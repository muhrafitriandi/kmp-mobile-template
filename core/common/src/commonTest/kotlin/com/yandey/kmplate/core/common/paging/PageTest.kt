package com.yandey.kmplate.core.common.paging

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PageTest {
    @Test
    fun mapItems_mapsEachItem_andKeepsTheNextKey() {
        Page(listOf(1, 2), nextKey = "next").mapItems { "item $it" } shouldBe Page(listOf("item 1", "item 2"), nextKey = "next")
        Page(emptyList<Int>(), nextKey = null).mapItems { it * 2 } shouldBe Page(emptyList(), nextKey = null)
    }
}