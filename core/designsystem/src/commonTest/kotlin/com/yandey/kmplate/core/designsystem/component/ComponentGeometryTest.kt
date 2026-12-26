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

/** Shapes and positions the 8d components compute: sparkline points, the shimmer band, chat bubble corners, where a swipe settles. */
class ComponentGeometryTest {
    @Test
    fun sparkline_spansTheWidth_withTheHighestValueAtTheTop() {
        sparklinePoints(listOf(1f, 3f, 2f), Size(100f, 30f)) shouldContainExactly listOf(Offset(0f, 30f), Offset(50f, 0f), Offset(100f, 15f))
    }

    @Test
    fun sparkline_ofAFlatSeries_sitsInTheMiddle_andNeedsTwoPoints() {
        sparklinePoints(listOf(5f, 5f), Size(100f, 30f)).map { it.y } shouldContainExactly listOf(15f, 15f)
        sparklinePoints(listOf(5f), Size(100f, 30f)).shouldBeEmpty()
    }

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

    @Test
    fun steps_areAtEvenDistances_whenTheirLabelsFit() {
        stepCenters(listOf(20, 40, 20), total = 220, gap = 16) shouldContainExactly listOf(10, 110, 210)
    }

    @Test
    fun steps_withALongLabel_keepTheSameSpaceBetweenTheLabels() {
        // At even distances the wide label would cover its neighbours: 220 - 20 - 160 - 20 leaves 10 on each side of it.
        stepCenters(listOf(20, 160, 20), total = 220, gap = 16) shouldContainExactly listOf(10, 110, 210)
        stepCenters(listOf(100, 20, 20), total = 180, gap = 16) shouldContainExactly listOf(50, 130, 170)
    }

    @Test
    fun aSingleStep_isAtTheStart() {
        stepCenters(listOf(30), total = 200, gap = 16) shouldContainExactly listOf(15)
    }

    @Test
    fun bubbleCorners_followTheGroup_andTheTail() {
        bubbleShape(MessageSender.Me, BubbleGroupPosition.Single, showTail = true) shouldBe RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        bubbleShape(MessageSender.Me, BubbleGroupPosition.Single, showTail = false) shouldBe RoundedCornerShape(18.dp)
        bubbleShape(MessageSender.Me, BubbleGroupPosition.Middle, showTail = true) shouldBe RoundedCornerShape(18.dp, 4.dp, 4.dp, 18.dp)
        bubbleShape(MessageSender.Other, BubbleGroupPosition.Last, showTail = true) shouldBe RoundedCornerShape(4.dp, 18.dp, 18.dp, 4.dp)
        bubbleShape(MessageSender.Other, BubbleGroupPosition.First, showTail = true) shouldBe RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
    }

    @Test
    fun swipe_settlesFullOpenOrClosed_byDistance_inEitherDirection() {
        swipeTarget(-300f, rowWidth = 360f, actionsWidth = 160f, fullThreshold = 0.8f) shouldBe SwipeTarget.Full
        swipeTarget(-100f, rowWidth = 360f, actionsWidth = 160f, fullThreshold = 0.8f) shouldBe SwipeTarget.Open
        swipeTarget(100f, rowWidth = 360f, actionsWidth = 160f, fullThreshold = 0.8f) shouldBe SwipeTarget.Open
        swipeTarget(-50f, rowWidth = 360f, actionsWidth = 160f, fullThreshold = 0.8f) shouldBe SwipeTarget.Closed
    }

    @Test
    fun swipe_beforeTheRowIsMeasured_orWithoutActions_neverRunsAnAction() {
        swipeTarget(-300f, rowWidth = 0f, actionsWidth = 160f, fullThreshold = 0.8f) shouldBe SwipeTarget.Open
        swipeTarget(-10f, rowWidth = 360f, actionsWidth = 0f, fullThreshold = 0.8f) shouldBe SwipeTarget.Closed
    }

    private fun look(direction: ShimmerDirection = ShimmerDirection.LeftToRight, delayMillis: Int = 0) =
        ShimmerEffect.Sweep(durationMillis = 1_000, delayMillis = delayMillis, direction = direction, angle = 0f)
}