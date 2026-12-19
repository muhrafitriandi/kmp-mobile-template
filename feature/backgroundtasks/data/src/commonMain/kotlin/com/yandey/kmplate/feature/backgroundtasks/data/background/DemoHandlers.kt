package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskEventLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.local.TimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** Runs once, unique and when online: the payload says which. */
@Factory
internal class OneTimeDemoHandler(private val events: TaskEventLocalDataSource) : BackgroundTaskHandler<DemoPayload> {
    override val definition = DemoTasks.OneTime

    override suspend fun run(payload: DemoPayload, context: TaskContext): TaskOutcome {
        val task = DemoTask.entries.find { it.name == payload.task } ?: return TaskOutcome.Failure("unknown task ${payload.task}")
        return events.tracing(task, definition.retry, context) { TaskOutcome.Success }
    }
}

@Factory
internal class FlakyDemoHandler(private val events: TaskEventLocalDataSource) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Flaky

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = events.tracing(DemoTask.Flaky, definition.retry, context) {
        if (context.attempt < SUCCEEDS_ON_ATTEMPT) TaskOutcome.Retry("flaky on purpose") else TaskOutcome.Success
    }

    private companion object {
        const val SUCCEEDS_ON_ATTEMPT = 3
    }
}

@Factory
internal class BrokenDemoHandler(private val events: TaskEventLocalDataSource) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Broken

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = events.tracing(DemoTask.Broken, definition.retry, context) {
        TaskOutcome.Failure("broken on purpose")
    }
}

/**
 * Counts to [DemoTasks.TIMER_SECONDS] and saves every second, so the screen shows a running task as it runs and, after a
 * pause or a stop, how far it got. Cancelling stops it at the next second.
 */
@Factory
internal class TimerDemoHandler(
    private val events: TaskEventLocalDataSource,
    private val timer: TimerRunLocalDataSource,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Timer

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = events.tracing(DemoTask.Timer, definition.retry, context) {
        timer.start(context.runId, context.attempt, DemoTasks.TIMER_SECONDS).fold(
            onSuccess = { count(context.runId) },
            onFailure = { TaskOutcome.Retry("timer not saved: $it") },
        )
    }

    private suspend fun count(runId: String): TaskOutcome {
        try {
            for (second in 1..DemoTasks.TIMER_SECONDS) {
                delay(1.seconds) // cancellable: cancelling the task stops it here
                timer.beat(runId, second) // a failed write only shows the count a second behind: the count goes on
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { timer.end(runId, TimerEnd.Cancelled) }
            throw e
        }
        timer.end(runId, TimerEnd.Finished)
        return TaskOutcome.Success
    }
}

/** Keeps a week of events, and says how many it removed. */
@Factory
internal class CleanupDemoHandler(
    private val events: TaskEventLocalDataSource,
    private val clock: Clock,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Cleanup

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = events.tracing(DemoTask.Cleanup, definition.retry, context) {
        events.prune(olderThan = clock.now() - KEEP_FOR).fold(
            onSuccess = { removed ->
                events.record(DemoTask.Cleanup, TaskEventKind.Pruned(context.attempt, removed))
                TaskOutcome.Success
            },
            onFailure = { TaskOutcome.Retry("events not pruned: $it") },
        )
    }

    private companion object {
        val KEEP_FOR = 7.days
    }
}

/**
 * Runs [block] between two events: [TaskEventKind.Started], then how it ended. A retry names when the next attempt can
 * start ([retry]), or that it gave up on the last attempt, as the runner will. A cancelled run is recorded as cancelled
 * and the cancellation goes on: the platform stopped it. A failed write only leaves a gap in the timeline: the task runs.
 */
internal suspend fun TaskEventLocalDataSource.tracing(
    task: DemoTask,
    retry: RetryPolicy,
    context: TaskContext,
    block: suspend () -> TaskOutcome,
): TaskOutcome {
    record(task, TaskEventKind.Started(context.attempt))
    val outcome = try {
        block()
    } catch (e: CancellationException) {
        withContext(NonCancellable) { record(task, TaskEventKind.Cancelled(context.attempt)) }
        throw e
    }
    record(task, outcome.toEvent(context.attempt, retry))
    return outcome
}

private fun TaskOutcome.toEvent(attempt: Int, retry: RetryPolicy): TaskEventKind = when (this) {
    TaskOutcome.Success -> TaskEventKind.Succeeded(attempt)

    is TaskOutcome.Failure -> TaskEventKind.Failed(attempt)

    is TaskOutcome.Retry -> if (attempt < retry.maxAttempts) {
        TaskEventKind.Retrying(attempt, nextIn = retry.delayBefore(attempt + 1))
    } else {
        TaskEventKind.Failed(attempt, gaveUp = true)
    }
}