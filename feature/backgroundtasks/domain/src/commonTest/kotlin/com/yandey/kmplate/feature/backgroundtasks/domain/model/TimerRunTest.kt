package com.yandey.kmplate.feature.backgroundtasks.domain.model

import com.yandey.kmplate.feature.backgroundtasks.testing.aTimerRun
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimerRunTest {
    @Test
    fun aCountThatKeptUpWithTheClock_wasNotPaused() {
        aTimerRun(elapsedSeconds = 23).pausedFor shouldBe Duration.ZERO
    }

    @Test
    fun clockTimeTheCountDidNotAdvance_isThePause() {
        val run = aTimerRun(elapsedSeconds = 23)

        run.copy(lastBeatAt = run.startedAt + 2.minutes + 40.seconds).pausedFor shouldBe 2.minutes + 17.seconds
    }

    @Test
    fun aClockSetBack_isNeverANegativePause() {
        val run = aTimerRun(elapsedSeconds = 23)

        run.copy(lastBeatAt = run.startedAt - 1.minutes).pausedFor shouldBe Duration.ZERO
    }
}