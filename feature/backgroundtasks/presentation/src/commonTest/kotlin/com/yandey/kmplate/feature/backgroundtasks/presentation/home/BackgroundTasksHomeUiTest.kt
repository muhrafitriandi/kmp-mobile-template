package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.format.HourCycle
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.format.deviceHourCycle
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_replace
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_pruned
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_retrying
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_started
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_pending
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_once_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_paused
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_seconds
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_stopped_reason
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_times
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskEventUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class BackgroundTasksHomeUiTest {
    private val list get() = hasScrollAction()

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Content") { BackgroundTasksHomeContentPreview() }
            sample("Never run") { BackgroundTasksHomeNeverRunPreview() }
        }
    }

    @Test
    fun aStatusIsShown_andTheActionsSendTheirEvents() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<BackgroundTasksHomeUiEvent>()
        val state = BackgroundTasksHomeUiState(
            statuses = DemoTask.entries.associateWith { DemoTaskStatus.Idle } + (DemoTask.Once to DemoTaskStatus.Pending),
        )
        setContent { AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.backgroundtasks_task_once_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.backgroundtasks_status_pending)).assertIsDisplayed()
        onNode(list).performScrollToNode(hasText(getString(Res.string.backgroundtasks_action_replace)))
        onNodeWithText(getString(Res.string.backgroundtasks_action_replace)).performClick()
        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()

        events shouldBe listOf(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Replace), BackgroundTasksHomeUiEvent.Back)
    }

    @Test
    fun theTimerShowsHowFarItCounted_andWhyItStopped() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val timer = TimerUiModel(
            phase = TimerPhase.Stopped,
            attempt = 1,
            elapsedSeconds = 23,
            totalSeconds = 60,
            startedAt = LocalTime(9, 41, 0),
            lastBeatAt = LocalTime(9, 43, 40),
            pausedSeconds = 137,
        )
        var hourCycle = HourCycle.H24
        setContent {
            hourCycle = deviceHourCycle()
            AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(timer = timer), onEvent = {}) }
        }
        waitForIdle()

        listOf(
            getString(Res.string.backgroundtasks_timer_seconds, 23, 60),
            // In the device's own 12- or 24-hour clock.
            getString(Res.string.backgroundtasks_timer_times, 1, LocaleFormat.time(timer.startedAt, hourCycle), LocaleFormat.time(timer.lastBeatAt, hourCycle)),
            getString(Res.string.backgroundtasks_timer_paused, 137),
            getString(Res.string.backgroundtasks_timer_stopped_reason),
        ).forEach { text ->
            onNode(list).performScrollToNode(hasText(text))
            onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test
    fun eachTaskShowsWhatHappenedToIt_withTheTime() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val timelines = mapOf(
            DemoTask.Flaky to listOf(
                TaskEventUiModel(1, LocalTime(9, 41, 0), UiText.Resource(Res.string.backgroundtasks_event_started, 1)),
                TaskEventUiModel(2, LocalTime(9, 41, 1), UiText.Resource(Res.string.backgroundtasks_event_retrying, 1, 2, 10)),
            ),
            DemoTask.Cleanup to listOf(TaskEventUiModel(3, LocalTime(9, 42, 0), UiText.Plural(Res.plurals.backgroundtasks_event_pruned, 4, 4))),
        )
        var hourCycle = HourCycle.H24
        setContent {
            hourCycle = deviceHourCycle()
            AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(timelines = timelines), onEvent = {}) }
        }
        waitForIdle()

        listOf(
            getString(Res.string.backgroundtasks_event_started, 1),
            getString(Res.string.backgroundtasks_event_retrying, 1, 2, 10),
            LocaleFormat.time(LocalTime(9, 41, 1), hourCycle),
            getPluralString(Res.plurals.backgroundtasks_event_pruned, 4, 4),
        ).forEach { text ->
            onNode(list).performScrollToNode(hasText(text))
            onNodeWithText(text).assertIsDisplayed()
        }
    }
}