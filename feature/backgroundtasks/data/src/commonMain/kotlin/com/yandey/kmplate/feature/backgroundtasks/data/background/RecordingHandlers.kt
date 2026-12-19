package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.local.TimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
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
internal class OneTimeDemoHandler(private val log: TaskRunLocalDataSource) : BackgroundTaskHandler<DemoPayload> {
    override val definition = DemoTasks.OneTime

    override suspend fun run(payload: DemoPayload, context: TaskContext): TaskOutcome {
        val task = DemoTask.entries.find { it.name == payload.task } ?: return TaskOutcome.Failure("unknown task ${payload.task}")
        return log.recording(task, context) { TaskOutcome.Success }
    }
}

@Factory
internal class FlakyDemoHandler(private val log: TaskRunLocalDataSource) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Flaky

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = log.recording(DemoTask.Flaky, context) {
        if (context.attempt < SUCCEEDS_ON_ATTEMPT) TaskOutcome.Retry("flaky on purpose") else TaskOutcome.Success
    }

    private companion object {
        const val SUCCEEDS_ON_ATTEMPT = 3
    }
}

@Factory
internal class BrokenDemoHandler(private val log: TaskRunLocalDataSource) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Broken

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = log.recording(DemoTask.Broken, context) {
        TaskOutcome.Failure("broken on purpose")
    }
}

/**
 * Counts to [DemoTasks.TIMER_SECONDS] and saves every second, so the screen shows a running task as it runs and, after a
 * pause or a stop, how far it got. Cancelling stops it at the next second.
 */
@Factory
internal class TimerDemoHandler(
    private val log: TaskRunLocalDataSource,
    private val timer: TimerRunLocalDataSource,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Timer

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = log.recording(DemoTask.Timer, context) {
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

/** Keeps a week of runs. */
@Factory
internal class CleanupDemoHandler(
    private val log: TaskRunLocalDataSource,
    private val clock: Clock,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = DemoTasks.Cleanup

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = log.recording(DemoTask.Cleanup, context) {
        log.prune(olderThan = clock.now() - 7.days)
        TaskOutcome.Success
    }
}

/**
 * Runs [block] and records its outcome as one row of the log. A cancelled run is recorded as cancelled and the
 * cancellation goes on: the platform stopped it.
 */
internal suspend fun TaskRunLocalDataSource.recording(
    task: DemoTask,
    context: TaskContext,
    block: suspend () -> TaskOutcome,
): TaskOutcome {
    val outcome = try {
        block()
    } catch (e: CancellationException) {
        withContext(NonCancellable) { record(task, context.attempt, RunOutcome.Cancelled) }
        throw e
    }
    val recorded = when (outcome) {
        TaskOutcome.Success -> RunOutcome.Succeeded
        is TaskOutcome.Retry -> RunOutcome.Retried
        is TaskOutcome.Failure -> RunOutcome.Failed
    }
    record(task, context.attempt, recorded)
    return outcome
}