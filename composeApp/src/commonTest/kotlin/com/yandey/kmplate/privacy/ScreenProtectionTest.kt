package com.yandey.kmplate.privacy

import androidx.compose.runtime.BroadcastFrameClock
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ScreenProtectionTest {
    private val clock = BroadcastFrameClock()
    private var isProtected = false
    private val window = object : ProtectedWindow {
        override fun protect() {
            isProtected = true
        }

        override fun unprotect() {
            isProtected = false
        }
    }

    @Test
    fun theWindow_staysProtected_twoFramesAfterTheScreen() = runTest {
        val protection = protection()

        protection.onShown()
        isProtected shouldBe true

        protection.onGone()
        drawFrame()
        isProtected shouldBe true
        drawFrame()
        isProtected shouldBe false
    }

    @Test
    fun oneSensitiveScreenAfterAnother_leavesNoGap() = runTest {
        val protection = protection()

        protection.onShown()
        protection.onShown()
        protection.onGone()
        repeat(3) { drawFrame() }
        isProtected shouldBe true

        protection.onGone()
        protection.onShown() // back again before the window was released
        repeat(3) { drawFrame() }
        isProtected shouldBe true
    }

    private fun TestScope.protection() = ScreenProtection(window, CoroutineScope(backgroundScope.coroutineContext + clock))

    private fun TestScope.drawFrame() {
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
    }
}