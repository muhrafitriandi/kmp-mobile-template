package com.yandey.kmplate.privacy

import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIView
import kotlin.test.Test

@OptIn(ExperimentalForeignApi::class)
class ScreenCoverTest {
    @Test
    fun theCover_isPutOnOnce_andLeavesNothingBehind() {
        val window = UIView(frame = CGRectMake(0.0, 0.0, 100.0, 200.0))
        val cover = ScreenCover()

        cover.putOn(window)
        cover.putOn(window)
        window.subviews.size shouldBe 1

        cover.remove()
        window.subviews.size shouldBe 0
    }
}