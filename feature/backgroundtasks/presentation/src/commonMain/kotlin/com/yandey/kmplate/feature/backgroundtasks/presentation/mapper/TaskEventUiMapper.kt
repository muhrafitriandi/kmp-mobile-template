package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_cancel_requested
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_cancelled
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_failed
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_gave_up
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_kept
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_pruned
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_replaced
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_retrying
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_scheduled
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_scheduled_now
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_scheduled_online
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_started
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_event_succeeded
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskEventUiModel
import kotlinx.datetime.TimeZone
import kotlin.time.Duration

/** A task's events as its timeline: the repository gives them newest first, the timeline reads oldest first. */
internal fun List<TaskEvent>.toTimeline(timeZone: TimeZone = TimeZone.currentSystemDefault()): List<TaskEventUiModel> = asReversed().map { it.toUiModel(timeZone) }

internal fun TaskEvent.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()): TaskEventUiModel =
    TaskEventUiModel(id = id, time = at.toClockTime(timeZone), text = kind.text)

/** What happened, in the user's words: what was asked, what the platform said, what the attempt did. */
internal val TaskEventKind.text: UiText
    get() = when (this) {
        is TaskEventKind.Scheduled -> scheduledText(startsIn, needsNetwork)

        TaskEventKind.KeptExisting -> UiText.Resource(Res.string.backgroundtasks_event_kept)

        is TaskEventKind.Replaced -> UiText.Resource(Res.string.backgroundtasks_event_replaced, startsIn.inWholeSeconds)

        // The refusal's own message says it wasn't scheduled, and why.
        is TaskEventKind.Refused -> UiText.Resource(reason.message)

        TaskEventKind.CancelRequested -> UiText.Resource(Res.string.backgroundtasks_event_cancel_requested)

        is TaskEventKind.Started -> UiText.Resource(Res.string.backgroundtasks_event_started, attempt)

        is TaskEventKind.Succeeded -> UiText.Resource(Res.string.backgroundtasks_event_succeeded, attempt)

        is TaskEventKind.Retrying -> UiText.Resource(Res.string.backgroundtasks_event_retrying, attempt, attempt + 1, nextIn.inWholeSeconds)

        is TaskEventKind.Failed -> UiText.Resource(if (gaveUp) Res.string.backgroundtasks_event_gave_up else Res.string.backgroundtasks_event_failed, attempt)

        is TaskEventKind.Cancelled -> UiText.Resource(Res.string.backgroundtasks_event_cancelled, attempt)

        is TaskEventKind.Pruned -> UiText.Plural(Res.plurals.backgroundtasks_event_pruned, count, count)
    }

private fun scheduledText(startsIn: Duration, needsNetwork: Boolean): UiText = when {
    needsNetwork -> UiText.Resource(Res.string.backgroundtasks_event_scheduled_online, startsIn.inWholeSeconds)
    startsIn == Duration.ZERO -> UiText.Resource(Res.string.backgroundtasks_event_scheduled_now)
    else -> UiText.Resource(Res.string.backgroundtasks_event_scheduled, startsIn.inWholeSeconds)
}