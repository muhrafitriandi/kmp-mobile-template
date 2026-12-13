package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Where the shimmer band is: the geometry the kit computes outside composition. */
class ComponentGeometryTest {
    @Test
    fun shimmerBand_entersAndLeaves_fullyOutsideTheComponent() {
        val size = Size(200f, 50f)
        val (_, endAtStart) = shimmerBand(0f, size, look()).shouldNotBeNull()
        endAtStart.x shouldBeLessThanOrEqual 0f
        val (startAtEnd, _) = shimmerBand(1f, size, look()).shouldNotBeNull()
        startAtEnd.x shouldBeGreaterThanOrEqual size.width
    }

    @Test
    fun shimmerBand_runsTheOtherWay_andVertically() {
        val size = Size(200f, 50f)
        val (startReversed, _) = shimmerBand(0f, size, look(ShimmerDirection.RightToLeft)).shouldNotBeNull()
        startReversed.x shouldBeGreaterThanOrEqual size.width
        val (start, end) = shimmerBand(0.5f, size, look(ShimmerDirection.TopToBottom)).shouldNotBeNull()
        ((start + end) / 2f) shouldBe Offset(100f, 25f)
    }

    @Test
    fun shimmerBand_restsOffTheComponent_duringThePause() {
        // 1000 ms sweep + 1000 ms pause: three quarters through the cycle is inside the pause.
        shimmerBand(0.75f, Size(200f, 50f), look(delayMillis = 1_000)).shouldBeNull()
    }

    private fun look(direction: ShimmerDirection = ShimmerDirection.LeftToRight, delayMillis: Int = 0) =
        ShimmerLook(direction, angle = 0f, durationMillis = 1_000, delayMillis = delayMillis, highlightWidth = 40, animated = true, base = Color.Gray, highlight = Color.White)
}