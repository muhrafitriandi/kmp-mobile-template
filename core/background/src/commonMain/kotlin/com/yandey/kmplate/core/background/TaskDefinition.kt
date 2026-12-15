package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.Result
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * One kind of background work: its name, payload type and defaults. Declared once, in `<Feature>Tasks.kt` next to its
 * handler, and never renamed after release (a rename is a new type, plus one release that still handles the old one).
 *
 * @property type The persisted name.
 * @property payload How the payload is stored: `serializer<P>()`. Payloads carry ids, not data, and only gain fields
 *   with defaults across releases.
 * @property budget How long the platform may let it run, which picks the iOS window.
 * @property retry How often and how late a [TaskOutcome.Retry] runs again.
 * @property timeout How long one attempt may run before it counts as a [TaskOutcome.Retry], on both platforms.
 */
class TaskDefinition<P : Any>(
    val type: TaskType,
    val payload: KSerializer<P>,
    val budget: TaskBudget = TaskBudget.Short,
    val retry: RetryPolicy = RetryPolicy.Default,
    val timeout: Duration = budget.defaultTimeout,
) {
    init {
        require(timeout.isPositive() && timeout <= budget.maxTimeout) {
            "Task $type: the timeout must be positive and at most ${budget.maxTimeout} for a ${budget.name} task"
        }
    }

    /** [payload] as the JSON the platforms store: a [ScheduleError.PayloadTooLarge] above [MAX_PAYLOAD_BYTES]. */
    fun encode(payload: P): Result<String, ScheduleError> = TaskPayloads.encode(this.payload, payload)

    override fun toString(): String = "TaskDefinition($type)"
}

/** How long a task may run. On iOS it picks the window: a short task runs in a refresh window, a long one in a processing window. */
enum class TaskBudget(
    /** The timeout a definition gets unless it sets one. */
    val defaultTimeout: Duration,
    /** The longest timeout the platforms allow for it. */
    val maxTimeout: Duration,
) {
    /** Seconds: a refresh. iOS gives a refresh window about 30 s. */
    Short(defaultTimeout = 20.seconds, maxTimeout = 25.seconds),

    /** Minutes: cleanup, a larger sync. iOS runs it in a processing window, usually at night while charging. */
    Long(defaultTimeout = 5.minutes, maxTimeout = 9.minutes),
}

/** The payload of a task that needs no input. */
@Serializable
data object NoPayload