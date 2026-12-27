package com.yandey.kmplate.core.background.window

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.queue.Window
import com.yandey.kmplate.core.background.queue.WindowRequest
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeNotPermitted
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeTooManyPendingTaskRequests
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeUnavailable
import platform.Foundation.timeIntervalSince1970
import kotlin.test.Test

/** The pure parts of the iOS windows, on the simulator: BGTaskScheduler itself never opens a window there. */
class WindowSubmitterTest {
    @Test
    fun theIdentifiersAreTheOnesInInfoPlist() {
        WindowIdentifiers.of(Window.Refresh, bundleId = "com.example.app") shouldBe "com.example.app.background.refresh"
        WindowIdentifiers.of(Window.Processing, bundleId = "com.example.app") shouldBe "com.example.app.background.processing"
    }

    @Test
    fun onlyTheWindowsInfoPlistListsArePermitted() {
        val both = listOf("com.example.app.background.refresh", "com.example.app.background.processing")

        WindowIdentifiers.permitted(both, bundleId = "com.example.app") shouldBe setOf(Window.Refresh, Window.Processing)
        WindowIdentifiers.permitted(both.take(1), bundleId = "com.example.app") shouldBe setOf(Window.Refresh)
        WindowIdentifiers.permitted(both, bundleId = "com.other.app") shouldBe emptySet()
        WindowIdentifiers.permitted(null, bundleId = "com.example.app") shouldBe emptySet()
    }

    @Test
    fun withoutPermittedWindows_aRequestFails_butWithdrawingOneDoesNot() {
        // The test bundle lists no windows, like an app without background work.
        val submitter = WindowSubmitterImpl()
        val request = WindowRequest(earliestMillis = 0, network = false, charging = false)

        Window.entries.forEach { window ->
            submitter.submit(window, request) shouldBe Result.Failure(ScheduleError.NotPermitted)
            submitter.submit(window, null) shouldBe Result.Success(Unit)
        }
    }

    @Test
    fun submitErrorsMapToScheduleErrors() {
        scheduleErrorFor(BGTaskSchedulerErrorCodeNotPermitted, null) shouldBe ScheduleError.NotPermitted
        scheduleErrorFor(BGTaskSchedulerErrorCodeTooManyPendingTaskRequests, null) shouldBe ScheduleError.TooManyPending
        scheduleErrorFor(BGTaskSchedulerErrorCodeUnavailable, null) shouldBe ScheduleError.Unavailable
        scheduleErrorFor(99, "odd") shouldBe ScheduleError.Platform("odd")
        scheduleErrorFor(null, null) shouldBe ScheduleError.Platform("BGTaskScheduler error null")
    }

    @Test
    fun aDateIsInSecondsSince1970() {
        WindowIdentifiers.dateOf(1_500).timeIntervalSince1970 shouldBe 1.5
    }
}