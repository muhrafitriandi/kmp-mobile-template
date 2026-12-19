package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.InlineBanner
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.ProgressBar
import com.yandey.kmplate.core.designsystem.component.SectionHeader
import com.yandey.kmplate.core.designsystem.component.StatusTag
import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_cancel
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_clear
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_keep
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_replace
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_run
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_back
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_home_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_empty_body
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_empty_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_entry
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_log_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_platform_note
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_platform_note_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_tasks_title
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_paused
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_seconds
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_stopped_reason
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_timer_times
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.body
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.label
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.title
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.tone
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskRunUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel
import org.jetbrains.compose.resources.stringResource

/** The tasks with their status and actions, then the run log. One list, so the log scrolls under the tasks. */
@Composable
internal fun BackgroundTasksHomeScreen(state: BackgroundTasksHomeUiState, onEvent: (BackgroundTasksHomeUiEvent) -> Unit) {
    Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.backgroundtasks_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(BackgroundTasksHomeUiEvent.Back) },
                navigationContentDescription = stringResource(Res.string.backgroundtasks_back),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item(key = "note") {
                InlineBanner(
                    title = stringResource(Res.string.backgroundtasks_platform_note_title),
                    message = stringResource(Res.string.backgroundtasks_platform_note),
                    tone = StatusTone.Info,
                    modifier = Modifier.padding(Spacing.L),
                )
            }
            item(key = "tasks") { SectionHeader(title = stringResource(Res.string.backgroundtasks_tasks_title)) }
            items(DemoTask.entries, key = { it.name }) { task ->
                TaskRow(task, state.statuses.getValue(task), onEvent)
                if (task == DemoTask.Timer) state.timer?.let { TimerPanel(it) }
            }
            item(key = "log") {
                SectionHeader(
                    title = stringResource(Res.string.backgroundtasks_log_title),
                    actionLabel = stringResource(Res.string.backgroundtasks_action_clear),
                    onActionClick = { onEvent(BackgroundTasksHomeUiEvent.ClearRuns) },
                )
            }
            runLog(state.runs)
        }
    }
}

@Composable
private fun TaskRow(
    task: DemoTask,
    status: DemoTaskStatus,
    onEvent: (BackgroundTasksHomeUiEvent) -> Unit,
) {
    Column {
        ListRow(
            headline = stringResource(task.title),
            supportingText = stringResource(task.body),
            trailingContent = { StatusTag(text = stringResource(status.label), tone = status.tone) },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, bottom = Spacing.M),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            TaskActions(task, onEvent)
        }
    }
}

@Composable
private fun TaskActions(task: DemoTask, onEvent: (BackgroundTasksHomeUiEvent) -> Unit) {
    if (task == DemoTask.Unique) {
        PillButton(stringResource(Res.string.backgroundtasks_action_keep), onClick = { onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Keep)) })
        PillButton(
            stringResource(Res.string.backgroundtasks_action_replace),
            onClick = { onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Replace)) },
            style = ButtonStyle.Tonal,
        )
        return
    }
    PillButton(stringResource(Res.string.backgroundtasks_action_run), onClick = { onEvent(BackgroundTasksHomeUiEvent.Run(task)) })
    if (task == DemoTask.Timer || task == DemoTask.Cleanup) {
        PillButton(
            stringResource(Res.string.backgroundtasks_action_cancel),
            onClick = { onEvent(BackgroundTasksHomeUiEvent.Cancel(task)) },
            style = ButtonStyle.Outlined,
        )
    }
}

/** The timer's latest attempt: how far it counted, when, and why it stopped if it didn't finish. */
@Composable
private fun TimerPanel(timer: TimerUiModel) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, bottom = Spacing.L),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            StatusTag(text = stringResource(timer.phase.label), tone = timer.phase.tone)
            Text(
                text = stringResource(Res.string.backgroundtasks_timer_seconds, timer.elapsedSeconds, timer.totalSeconds),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        ProgressBar(modifier = Modifier.fillMaxWidth(), progress = timer.progress)
        TimerNote(stringResource(Res.string.backgroundtasks_timer_times, timer.attempt, timer.startedAt, timer.lastBeatAt))
        timer.pausedSeconds?.let { TimerNote(stringResource(Res.string.backgroundtasks_timer_paused, it)) }
        if (timer.phase == TimerPhase.Stopped) TimerNote(stringResource(Res.string.backgroundtasks_timer_stopped_reason))
    }
}

@Composable
private fun TimerNote(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun LazyListScope.runLog(runs: LoadState<List<TaskRunUiModel>>) {
    when (runs) {
        is LoadState.Content -> items(runs.value, key = { it.id }) { run ->
            ListRow(
                headline = stringResource(run.task.title),
                supportingText = stringResource(Res.string.backgroundtasks_log_entry, run.attempt, run.time),
                trailingContent = { StatusTag(text = stringResource(run.outcome.label), tone = run.outcome.tone) },
                showDivider = true,
            )
        }

        // The log is local: it is never loading for long and never fails, so anything else reads as "no runs yet".
        else -> item(key = "empty") {
            EmptyState(
                title = stringResource(Res.string.backgroundtasks_log_empty_title),
                body = stringResource(Res.string.backgroundtasks_log_empty_body),
                modifier = Modifier.fillMaxWidth().padding(Spacing.L),
            )
        }
    }
}

private val previewTimer = TimerUiModel(
    phase = TimerPhase.Counting,
    attempt = 1,
    elapsedSeconds = 23,
    totalSeconds = 60,
    startedAt = "09:41:00",
    lastBeatAt = "09:43:40",
    pausedSeconds = 137,
)

private val previewRuns = listOf(
    TaskRunUiModel(2, DemoTask.Flaky, attempt = 2, outcome = RunOutcome.Retried, time = "09:41:10"),
    TaskRunUiModel(1, DemoTask.Flaky, attempt = 1, outcome = RunOutcome.Retried, time = "09:41:00"),
)

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun BackgroundTasksHomeContentPreview() {
    BackgroundTasksHomeScreen(
        BackgroundTasksHomeUiState(
            statuses = DemoTask.entries.associateWith { DemoTaskStatus.Idle } + (DemoTask.Flaky to DemoTaskStatus.Pending) +
                (DemoTask.Timer to DemoTaskStatus.Running),
            timer = previewTimer,
            runs = LoadState.Content(previewRuns),
        ),
        onEvent = {},
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun BackgroundTasksHomeEmptyPreview() {
    BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(runs = LoadState.Empty), onEvent = {})
}