package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Schedules background work. Background work is "eventually, maybe": a success means the platform **accepted** the
 * request, not that it ran, and every task runs at least once, possibly more (kmp-background-work skill).
 */
interface BackgroundScheduler {
    /** Schedules [request] once. Unique by type (and key): [ExistingTaskPolicy] decides what happens to a pending one. */
    suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError>

    /** Cancels the pending or running task of [type] (and [uniqueKey]). A running one is stopped through cancellation. */
    suspend fun cancel(type: TaskType, uniqueKey: String? = null): EmptyResult<ScheduleError>

    /** Cancels every task of this app, never other libraries' work. */
    suspend fun cancelAll(): EmptyResult<ScheduleError>

    /** The status of the task of [type] (and [uniqueKey]), for a screen that must know. */
    fun observe(type: TaskType, uniqueKey: String? = null): Flow<TaskStatus>
}

/**
 * A one-time run of [definition].
 *
 * @property definition What runs.
 * @property payload Its input: ids, not data. The encoded JSON is at most [MAX_PAYLOAD_BYTES].
 * @property uniqueKey With the type, the unique name: `null` allows one pending task per type.
 * @property policy What happens when one with the same name is pending.
 * @property constraints When it may run.
 * @property initialDelay How long to wait before the first attempt.
 */
class OneTimeTask<P : Any>(
    val definition: TaskDefinition<P>,
    val payload: P,
    val uniqueKey: String? = null,
    val policy: ExistingTaskPolicy = ExistingTaskPolicy.Keep,
    val constraints: TaskConstraints = TaskConstraints.None,
    val initialDelay: Duration = Duration.ZERO,
) {
    init {
        require(!initialDelay.isNegative()) { "initialDelay must not be negative" }
        require(uniqueKey == null || uniqueKey.isNotBlank()) { "uniqueKey must not be blank" }
    }
}

/**
 * Work that repeats. Declared as a `@Single` class of its own in the feature's `data/background/`
 * (`class ArticlesRefreshTask : PeriodicTask by PeriodicTask(…)`) and scheduled again at every launch, never enqueued
 * from call sites. A class, because every declaration is collected as a list: Koin keys a binding function by its
 * return type, so two functions returning `PeriodicTask` would be one binding.
 */
interface PeriodicTask {
    /** What runs; periodic tasks have no payload. */
    val definition: TaskDefinition<NoPayload>

    /** The interval: a lower bound on both platforms, at least 15 minutes. */
    val every: Duration

    /** When it may run. */
    val constraints: TaskConstraints
}

/** A [PeriodicTask] of [definition] every [every] (at least 15 minutes, Android's minimum). */
fun PeriodicTask(
    definition: TaskDefinition<NoPayload>,
    every: Duration,
    constraints: TaskConstraints = TaskConstraints.None,
): PeriodicTask {
    require(every >= MIN_PERIOD) { "Periodic task ${definition.type}: every must be at least $MIN_PERIOD (Android's minimum)" }
    return DeclaredPeriodicTask(definition, every, constraints)
}

private class DeclaredPeriodicTask(
    override val definition: TaskDefinition<NoPayload>,
    override val every: Duration,
    override val constraints: TaskConstraints,
) : PeriodicTask

private val MIN_PERIOD = 15.minutes

/** What [BackgroundScheduler.enqueue] does when a task with the same name is already pending. */
enum class ExistingTaskPolicy {
    /** Keep the pending one and drop the new request. */
    Keep,

    /** Drop the pending one (cancelling it if it runs) and schedule the new request. */
    Replace,
}

/**
 * When a task may run. iOS supports less than Android (kmp-background-work, support matrix).
 *
 * @property network What connection it needs.
 * @property requiresCharging Only while charging.
 * @property batteryNotLow Android only: not while the battery is low.
 * @property storageNotLow Android only: not while storage is low.
 */
data class TaskConstraints(
    val network: NetworkRequirement = NetworkRequirement.None,
    val requiresCharging: Boolean = false,
    val batteryNotLow: Boolean = false,
    val storageNotLow: Boolean = false,
) {
    /** Common constraints. */
    companion object {
        /** No constraint. */
        val None: TaskConstraints = TaskConstraints()

        /** Any network connection. */
        val Connected: TaskConstraints = TaskConstraints(network = NetworkRequirement.Connected)
    }
}

/** The connection a task needs. */
enum class NetworkRequirement {
    /** None. */
    None,

    /** Any connection. */
    Connected,

    /** An unmetered one (Wi-Fi). iOS can't express it and treats it as [Connected]. */
    Unmetered,
}

/** Why the platform didn't accept a request. Expected on iOS: the user can turn Background App Refresh off. */
sealed interface ScheduleError : Error {
    /** The payload's JSON is larger than [MAX_PAYLOAD_BYTES]: pass ids, not data. */
    data object PayloadTooLarge : ScheduleError

    /** iOS: Background App Refresh is off, or the app isn't allowed to run in the background. */
    data object NotPermitted : ScheduleError

    /** iOS: too many pending requests. */
    data object TooManyPending : ScheduleError

    /** iOS: not available here (the simulator, Low Power Mode and similar restrictions). */
    data object Unavailable : ScheduleError

    /**
     * Anything else the platform reported.
     *
     * @property message The platform's text, for the log.
     */
    data class Platform(val message: String) : ScheduleError
}

/** Where a task is. On iOS it comes from this app's own records, because the system reports nothing. */
enum class TaskStatus {
    /** Nothing scheduled under this name. */
    NotScheduled,

    /** Waiting for its time, its constraints or a platform window. */
    Pending,

    /** Running now. */
    Running,

    /** The last run succeeded. */
    Succeeded,

    /** The last run failed for good. */
    Failed,

    /** Cancelled before it finished. */
    Cancelled,
}

/** The largest payload JSON a task accepts, in UTF-8 bytes: Android's 10 KB input limit, with room for the type and keys. */
const val MAX_PAYLOAD_BYTES: Int = 8 * 1024