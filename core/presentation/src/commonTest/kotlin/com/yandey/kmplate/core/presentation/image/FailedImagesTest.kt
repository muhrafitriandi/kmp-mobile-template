package com.yandey.kmplate.core.presentation.image

import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

class FailedImagesTest {
    @AfterTest
    fun tearDown() = FailedImages.clear()

    @Test
    fun aFailedPicture_isKnown_untilItLoads() {
        FailedImages += "a"
        ("a" in FailedImages) shouldBe true

        FailedImages -= "a"
        ("a" in FailedImages) shouldBe false
    }

    @Test
    fun aFullList_forgetsTheOldestOnly() {
        repeat(FailedImages.LIMIT + 1) { FailedImages += "$it" }

        ("0" in FailedImages) shouldBe false
        ("1" in FailedImages) shouldBe true
        ("${FailedImages.LIMIT}" in FailedImages) shouldBe true
    }

    @Test
    fun aPictureThatFailsAgain_takesNoSecondPlace() {
        repeat(FailedImages.LIMIT) { FailedImages += "$it" }
        FailedImages += "5"

        ("0" in FailedImages) shouldBe true
    }
}