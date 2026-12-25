package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.InlineBanner
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.ProgressBar
import com.yandey.kmplate.core.designsystem.component.SectionHeader
import com.yandey.kmplate.core.designsystem.component.StatusTag
import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.designsystem.component.Timeline
import com.yandey.kmplate.core.designsystem.component.TimelineEvent
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.format.deviceHourCycle
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.presentation.text.asString
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_cancel
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_clear
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_keep
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_replace
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_action_run
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_retrying
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_scheduled_now
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_started
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_home_title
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
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskEventUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The tasks, each with its status, its actions and, under them, its timeline: what happened after each tap. */
@Composable
internal fun BackgroundTasksHomeScreen(state: BackgroundTasksHomeUiState, onEvent: (BackgroundTasksHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.backgroundtasks_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(BackgroundTasksHomeUiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
            item(key = "note") {
                InlineBanner(
                    title = stringResource(Res.string.backgroundtasks_platform_note_title),
                    message = stringResource(Res.string.backgroundtasks_platform_note),
                    tone = StatusTone.Info,
                    modifier = Modifier.padding(Spacing.L),
                )
            }
            item(key = "tasks") {
                SectionHeader(
                    title = stringResource(Res.string.backgroundtasks_tasks_title),
                    actionLabel = stringResource(Res.string.backgroundtasks_action_clear),
                    onActionClick = { onEvent(BackgroundTasksHomeUiEvent.ClearHistory) },
                )
            }
            items(DemoTask.entries, key = { it.name }) { task ->
                TaskRow(task, state.statuses.getValue(task), onEvent)
                if (task == DemoTask.Timer) state.timer?.let { TimerPanel(it) }
                state.timelines[task]?.takeIf { it.isNotEmpty() }?.let { TaskTimeline(it) }
            }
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

/** What happened to a task, oldest first: the newest line is where it is now. */
@Composable
private fun TaskTimeline(events: List<TaskEventUiModel>) {
    val hourCycle = deviceHourCycle()
    Timeline(
        events = events.map { TimelineEvent(title = it.text.asString(), time = LocaleFormat.time(it.time, hourCycle)) },
        currentIndex = events.lastIndex,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, bottom = Spacing.L),
        markerSize = TimelineMarkerSize,
    )
}

private val TimelineMarkerSize = 12.dp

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
        val hourCycle = deviceHourCycle()
        TimerNote(
            stringResource(
                Res.string.backgroundtasks_timer_times,
                timer.attempt,
                LocaleFormat.time(timer.startedAt, hourCycle),
                LocaleFormat.time(timer.lastBeatAt, hourCycle),
            ),
        )
        timer.pausedSeconds?.let { TimerNote(stringResource(Res.string.backgroundtasks_timer_paused, it)) }
        if (timer.phase == TimerPhase.Stopped) TimerNote(stringResource(Res.string.backgroundtasks_timer_stopped_reason))
    }
}

@Composable
private fun TimerNote(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val previewTimer = TimerUiModel(
    phase = TimerPhase.Counting,
    attempt = 1,
    elapsedSeconds = 23,
    totalSeconds = 60,
    startedAt = LocalTime(9, 41, 0),
    lastBeatAt = LocalTime(9, 43, 40),
    pausedSeconds = 137,
)

private val previewFlakyTimeline = listOf(
    TaskEventUiModel(1, LocalTime(9, 41, 0), UiText.Resource(Res.string.backgroundtasks_event_scheduled_now)),
    TaskEventUiModel(2, LocalTime(9, 41, 0), UiText.Resource(Res.string.backgroundtasks_event_started, 1)),
    TaskEventUiModel(3, LocalTime(9, 41, 0), UiText.Resource(Res.string.backgroundtasks_event_retrying, 1, 2, 10)),
    TaskEventUiModel(4, LocalTime(9, 41, 10), UiText.Resource(Res.string.backgroundtasks_event_started, 2)),
)

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BackgroundTasksHomeContentPreview() {
    BackgroundTasksHomeScreen(
        BackgroundTasksHomeUiState(
            statuses = DemoTask.entries.associateWith { DemoTaskStatus.Idle } + (DemoTask.Flaky to DemoTaskStatus.Pending) +
                (DemoTask.Timer to DemoTaskStatus.Running),
            timelines = mapOf(DemoTask.Flaky to previewFlakyTimeline),
            timer = previewTimer,
        ),
        onEvent = {},
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BackgroundTasksHomeNeverRunPreview() {
    BackgroundTasksHomeScreen(BackgroundTasksHomeUiState(), onEvent = {})
}