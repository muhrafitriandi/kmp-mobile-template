package com.yandey.kmplate.core.designsystem.component

import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Pure state rules of the kit components: step states. */
class ComponentStateTest {
    @Test
    fun steps_beforeTheCurrentOneAreDone_andAfterItUpcoming() {
        (0..2).map { stepState(it, current = 1) } shouldBe listOf(StepState.Done, StepState.Current, StepState.Upcoming)
    }
}