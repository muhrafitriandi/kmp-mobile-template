package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.testing.aTimerRun
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TimerUiMapperTest {
    private val start = Instant.parse("2026-01-01T09:41:00Z")

    @Test
    fun anEndedRunSaysHowItEnded_whateverTheStatus() {
        aTimerRun(end = TimerEnd.Finished).toUiModel(DemoTaskStatus.Running).phase shouldBe TimerPhase.Finished
        aTimerRun(end = TimerEnd.Cancelled).toUiModel(DemoTaskStatus.Succeeded).phase shouldBe TimerPhase.Cancelled
    }

    @Test
    fun aRunThatNeverEnded_countsWhileTheTaskRuns_andIsStoppedOtherwise() {
        val run = aTimerRun(elapsedSeconds = 23)

        run.toUiModel(DemoTaskStatus.Running).phase shouldBe TimerPhase.Counting
        run.toUiModel(DemoTaskStatus.Cancelled).phase shouldBe TimerPhase.Cancelled // the row's own write may not be in yet
        listOf(DemoTaskStatus.Idle, DemoTaskStatus.Pending, DemoTaskStatus.Succeeded, DemoTaskStatus.Failed)
            .map { run.toUiModel(it).phase }
            .toSet() shouldBe setOf(TimerPhase.Stopped)
    }

    @Test
    fun timesAreInTheGivenZone_andProgressIsTheShareCounted() {
        val ui = aTimerRun(elapsedSeconds = 15, startedAt = start).toUiModel(DemoTaskStatus.Running, TimeZone.UTC)

        ui.startedAt shouldBe LocalTime(9, 41, 0)
        ui.lastBeatAt shouldBe LocalTime(9, 41, 15)
        ui.progress shouldBe 0.25f
    }

    @Test
    fun aPauseIsShownFromTwoSeconds() {
        val run = aTimerRun(elapsedSeconds = 10, startedAt = start)

        run.copy(lastBeatAt = start + 11.seconds).toUiModel(DemoTaskStatus.Running).pausedSeconds shouldBe null
        run.copy(lastBeatAt = start + 12.seconds).toUiModel(DemoTaskStatus.Running).pausedSeconds shouldBe 2
    }

    @Test
    fun aTimerOfNoSeconds_hasNoProgress_ratherThanDividingByZero() {
        aTimerRun(totalSeconds = 0).toUiModel(DemoTaskStatus.Idle).progress shouldBe 0f
    }
}