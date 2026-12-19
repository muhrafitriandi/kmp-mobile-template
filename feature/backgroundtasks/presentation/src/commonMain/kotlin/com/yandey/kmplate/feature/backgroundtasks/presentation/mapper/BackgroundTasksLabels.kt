package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_not_permitted
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_other
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_too_many
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_unavailable
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_outcome_cancelled
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_outcome_failed
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_outcome_retried
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_outcome_succeeded
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_cancelled
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_failed
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_idle
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_pending
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_running
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_status_succeeded
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_broken_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_broken_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_cleanup_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_cleanup_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_flaky_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_flaky_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_once_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_once_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_online_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_online_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_timer_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_timer_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_unique_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_task_unique_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_cancelled
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_counting
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_finished
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_stopped
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import org.jetbrains.compose.resources.StringResource

internal val DemoTask.title: StringResource
    get() = when (this) {
        DemoTask.Once -> Res.string.backgroundtasks_task_once_title
        DemoTask.Unique -> Res.string.backgroundtasks_task_unique_title
        DemoTask.WhenOnline -> Res.string.backgroundtasks_task_online_title
        DemoTask.Flaky -> Res.string.backgroundtasks_task_flaky_title
        DemoTask.Broken -> Res.string.backgroundtasks_task_broken_title
        DemoTask.Timer -> Res.string.backgroundtasks_task_timer_title
        DemoTask.Cleanup -> Res.string.backgroundtasks_task_cleanup_title
    }

internal val DemoTask.body: StringResource
    get() = when (this) {
        DemoTask.Once -> Res.string.backgroundtasks_task_once_body
        DemoTask.Unique -> Res.string.backgroundtasks_task_unique_body
        DemoTask.WhenOnline -> Res.string.backgroundtasks_task_online_body
        DemoTask.Flaky -> Res.string.backgroundtasks_task_flaky_body
        DemoTask.Broken -> Res.string.backgroundtasks_task_broken_body
        DemoTask.Timer -> Res.string.backgroundtasks_task_timer_body
        DemoTask.Cleanup -> Res.string.backgroundtasks_task_cleanup_body
    }

internal val DemoTaskStatus.label: StringResource
    get() = when (this) {
        DemoTaskStatus.Idle -> Res.string.backgroundtasks_status_idle
        DemoTaskStatus.Pending -> Res.string.backgroundtasks_status_pending
        DemoTaskStatus.Running -> Res.string.backgroundtasks_status_running
        DemoTaskStatus.Succeeded -> Res.string.backgroundtasks_status_succeeded
        DemoTaskStatus.Failed -> Res.string.backgroundtasks_status_failed
        DemoTaskStatus.Cancelled -> Res.string.backgroundtasks_status_cancelled
    }

internal val DemoTaskStatus.tone: StatusTone
    get() = when (this) {
        DemoTaskStatus.Idle, DemoTaskStatus.Cancelled -> StatusTone.Neutral
        DemoTaskStatus.Pending -> StatusTone.Warning
        DemoTaskStatus.Running -> StatusTone.Info
        DemoTaskStatus.Succeeded -> StatusTone.Success
        DemoTaskStatus.Failed -> StatusTone.Error
    }

internal val TimerPhase.label: StringResource
    get() = when (this) {
        TimerPhase.Counting -> Res.string.backgroundtasks_timer_counting
        TimerPhase.Finished -> Res.string.backgroundtasks_timer_finished
        TimerPhase.Cancelled -> Res.string.backgroundtasks_timer_cancelled
        TimerPhase.Stopped -> Res.string.backgroundtasks_timer_stopped
    }

internal val TimerPhase.tone: StatusTone
    get() = when (this) {
        TimerPhase.Counting -> StatusTone.Info
        TimerPhase.Finished -> StatusTone.Success
        TimerPhase.Cancelled -> StatusTone.Neutral
        TimerPhase.Stopped -> StatusTone.Warning
    }

internal val RunOutcome.label: StringResource
    get() = when (this) {
        RunOutcome.Succeeded -> Res.string.backgroundtasks_outcome_succeeded
        RunOutcome.Retried -> Res.string.backgroundtasks_outcome_retried
        RunOutcome.Failed -> Res.string.backgroundtasks_outcome_failed
        RunOutcome.Cancelled -> Res.string.backgroundtasks_outcome_cancelled
    }

internal val RunOutcome.tone: StatusTone
    get() = when (this) {
        RunOutcome.Succeeded -> StatusTone.Success
        RunOutcome.Retried -> StatusTone.Warning
        RunOutcome.Failed -> StatusTone.Error
        RunOutcome.Cancelled -> StatusTone.Neutral
    }

internal fun BackgroundTasksError.toMessage(): UiText = when (this) {
    is BackgroundTasksError.Data -> error.toMessage()

    is BackgroundTasksError.NotScheduled -> UiText.Resource(
        when (reason) {
            BackgroundTasksError.Refusal.NotPermitted -> Res.string.backgroundtasks_error_not_permitted
            BackgroundTasksError.Refusal.Unavailable -> Res.string.backgroundtasks_error_unavailable
            BackgroundTasksError.Refusal.TooManyPending -> Res.string.backgroundtasks_error_too_many
            BackgroundTasksError.Refusal.Other -> Res.string.backgroundtasks_error_other
        },
    )
}

/** The user can fix it: Background App Refresh is a switch in the system settings. */
internal fun BackgroundTasksError.isFixedInSettings(): Boolean = this is BackgroundTasksError.NotScheduled && reason == BackgroundTasksError.Refusal.NotPermitted