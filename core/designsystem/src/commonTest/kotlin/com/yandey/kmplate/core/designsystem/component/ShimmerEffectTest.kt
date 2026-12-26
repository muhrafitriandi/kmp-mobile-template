package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** What each preset draws, and how long its cycle runs: the shared animation starts only for an effect that moves. */
class ShimmerEffectTest {
    private val size = Size(200f, 50f)

    @Test
    fun none_isTheStillBaseColor_andRunsNoAnimation() {
        ShimmerEffect.None.cycleMillis shouldBe 0
        ShimmerEffect.None.brush(0.5f, size, BASE, HIGHLIGHT) shouldBe SolidColor(BASE)
    }

    @Test
    fun pulse_fadesToTheHighlight_atHalfACycle_andBack() {
        val pulse = ShimmerEffect.Pulse(durationMillis = 800)
        pulse.cycleMillis shouldBe 800
        // Compared through lerp: it mixes in another color space, so its ends may round.
        pulse.brush(0f, size, BASE, HIGHLIGHT) shouldBe SolidColor(lerp(BASE, HIGHLIGHT, 0f))
        pulse.brush(0.5f, size, BASE, HIGHLIGHT) shouldBe SolidColor(lerp(BASE, HIGHLIGHT, 1f))
        pulse.brush(1f, size, BASE, HIGHLIGHT) shouldBe SolidColor(lerp(BASE, HIGHLIGHT, 0f))
    }

    @Test
    fun pulse_withItsOwnColor_fadesToThatColor() {
        ShimmerEffect.Pulse(color = Color.Red).brush(0.5f, size, BASE, HIGHLIGHT) shouldBe SolidColor(lerp(BASE, Color.Red, 1f))
    }

    @Test
    fun sweep_cycle_isTheSweepPlusThePause() {
        ShimmerEffect.Sweep(durationMillis = 1_000, delayMillis = 500).cycleMillis shouldBe 1_500
        // A negative pause or a zero duration can't stop or break the animation.
        ShimmerEffect.Sweep(durationMillis = 0, delayMillis = -10).cycleMillis shouldBe 1
    }

    @Test
    fun sweep_isAGradient_whileTheBandCrosses_andTheBaseColor_duringThePause() {
        val sweep = ShimmerEffect.Sweep(durationMillis = 1_000, delayMillis = 1_000)
        sweep.brush(0.25f, size, BASE, HIGHLIGHT).shouldBeInstanceOf<LinearGradient>()
        sweep.brush(0.75f, size, BASE, HIGHLIGHT) shouldBe SolidColor(BASE)
    }

    @Test
    fun aCustomEffect_suppliesOnlyABrush_andMovesAtTheDefaultPace() {
        val custom = object : ShimmerEffect {
            override fun brush(
                progress: Float,
                size: Size,
                base: Color,
                highlight: Color,
            ) = SolidColor(Color.Blue)
        }
        custom.cycleMillis shouldBe ShimmerEffect.Sweep().durationMillis
    }

    private companion object {
        val BASE = Color.Gray
        val HIGHLIGHT = Color.White
    }

    @Test
    fun aShimmerThatStartsLater_movesWithTheEarlierOne() {
        fun progress(startedAt: Duration, now: Duration) =
            TargetBasedAnimation(shimmerCycle(1_400, startedAt), Float.VectorConverter, 0f, 1f).getValueFromNanos((now - startedAt).inWholeNanoseconds)

        listOf(5_100, 5_900, 6_500).forEach { now ->
            progress(startedAt = 5.seconds, now.milliseconds) shouldBe (progress(startedAt = 0.seconds, now.milliseconds) plusOrMinus 0.001f)
        }
        progress(startedAt = 700.milliseconds, now = 700.milliseconds) shouldBe 0.5f
    }
}