package com.yandey.kmplate.core.background

/**
 * Runs one [TaskDefinition]: a thin adapter that calls one use case or repository function and maps its result, usually
 * with [toTaskOutcome]. It has no logic of its own and must be idempotent: a task runs at least once, possibly more.
 * Bound with `@Factory` in the feature's `data` module (`data/background/`), found by list injection.
 */
interface BackgroundTaskHandler<P : Any> {
    /** The work this handler runs. One handler per [TaskType]. */
    val definition: TaskDefinition<P>

    /** Does the work. Cancellation (the platform stopped it) must reach the caller: never swallow `CancellationException`. */
    suspend fun run(payload: P, context: TaskContext): TaskOutcome
}

/**
 * What a handler knows about the current run.
 *
 * @property attempt 1 for the first run, then 2, 3, … after each [TaskOutcome.Retry].
 * @property runId Unique per run, for a server that de-duplicates requests.
 */
data class TaskContext(
    val attempt: Int,
    val runId: String,
)

/** How a run ended. */
sealed interface TaskOutcome {
    /** Done. */
    data object Success : TaskOutcome

    /**
     * A transient failure: run again later, with backoff, until the definition's `maxAttempts`.
     *
     * @property reason For the log: never a payload or personal data.
     */
    data class Retry(val reason: String) : TaskOutcome

    /**
     * A permanent failure: stop.
     *
     * @property reason For the log: never a payload or personal data.
     */
    data class Failure(val reason: String) : TaskOutcome
}