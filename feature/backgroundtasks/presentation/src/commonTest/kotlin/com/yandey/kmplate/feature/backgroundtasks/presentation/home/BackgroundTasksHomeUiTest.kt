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
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_replace
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_back
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_empty_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_entry
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_pending
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_once_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskRunUiModel
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class BackgroundTasksHomeUiTest {
    private val list get() = hasScrollAction()

    @Test
    fun aStatusIsShown_andTheActionsSendTheirEvents() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<BackgroundTasksHomeUiEvent>()
        val state = BackgroundTasksHomeUiState(
            statuses = DemoTask.entries.associateWith { DemoTaskStatus.Idle } + (DemoTask.Once to DemoTaskStatus.Pending),
            runs = LoadState.Empty,
        )
        setContent { AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.backgroundtasks_task_once_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.backgroundtasks_status_pending)).assertIsDisplayed()
        onNode(list).performScrollToNode(hasText(getString(Res.string.backgroundtasks_action_replace)))
        onNodeWithText(getString(Res.string.backgroundtasks_action_replace)).performClick()
        onNodeWithContentDescription(getString(Res.string.backgroundtasks_back)).performClick()

        events shouldBe listOf(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Replace), BackgroundTasksHomeUiEvent.Back)
    }

    @Test
    fun anEmptyLogSaysSo() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(runs = LoadState.Empty), onEvent = {}) } }

        onNode(list).performScrollToNode(hasText(getString(Res.string.backgroundtasks_log_empty_title)))
        onNodeWithText(getString(Res.string.backgroundtasks_log_empty_title)).assertIsDisplayed()
    }

    @Test
    fun theLogShowsEachAttempt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val runs = listOf(TaskRunUiModel(1, DemoTask.Flaky, attempt = 2, outcome = RunOutcome.Retried, time = "09:41:10"))
        setContent { AppTheme(dynamicColor = false) { BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(runs = LoadState.Content(runs)), onEvent = {}) } }

        val entry = getString(Res.string.backgroundtasks_log_entry, 2, "09:41:10")
        onNode(list).performScrollToNode(hasText(entry))
        onNodeWithText(entry).assertIsDisplayed()
    }
}