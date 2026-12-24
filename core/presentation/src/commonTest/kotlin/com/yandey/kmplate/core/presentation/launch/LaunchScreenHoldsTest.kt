package com.yandey.kmplate.core.presentation.launch

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class LaunchScreenHoldsTest {
    private val holds = LaunchScreenHolds()

    @Test
    fun withNoScreenWaiting_theLaunchScreenIsFreeToGo() = runTest {
        holds.awaitReleased()
    }

    @Test
    fun theLaunchScreenStays_untilTheLastScreenHasSomethingToDraw() = runTest {
        holds.add()
        holds.add()
        val released = launch { holds.awaitReleased() }

        holds.remove()
        runCurrent()
        released.isCompleted shouldBe false

        holds.remove()
        runCurrent()
        released.isCompleted shouldBe true
    }
}