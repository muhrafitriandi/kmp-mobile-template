package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.Backoff
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskBudget
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskType
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** Which sample task a one-time run belongs to: an id, never data (kmp-background-work). */
@Serializable
internal data class DemoPayload(val task: String)

/** The sample's background work. Persisted by type: never rename one after release. */
internal object DemoTasks {
    /** Run once, unique and when online: one handler, told apart by the payload and the unique key. */
    val OneTime: TaskDefinition<DemoPayload> = TaskDefinition(TaskType("demo.one-time"), serializer<DemoPayload>())

    /** Retries twice, 10 s apart, then succeeds. */
    val Flaky: TaskDefinition<NoPayload> = TaskDefinition(
        TaskType("demo.flaky"),
        serializer<NoPayload>(),
        retry = RetryPolicy(maxAttempts = 3, backoff = Backoff.Linear, initialDelay = 10.seconds),
    )

    val Broken: TaskDefinition<NoPayload> = TaskDefinition(TaskType("demo.broken"), serializer<NoPayload>())

    /** Counts to [TIMER_SECONDS]: more than the 30 s of an iOS refresh window, so a processing window. Cancellable while it counts. */
    val Timer: TaskDefinition<NoPayload> = TaskDefinition(TaskType("demo.timer"), serializer<NoPayload>(), budget = TaskBudget.Long)

    /** Prunes week-old events. */
    val Cleanup: TaskDefinition<NoPayload> = TaskDefinition(TaskType("demo.cleanup"), serializer<NoPayload>())

    val CLEANUP_EVERY = 1.days

    const val TIMER_SECONDS = 60
}

/** The sample's periodic task, declared like any feature's (`BackgroundWork.start()` schedules it at launch). */
@Single
internal class DemoCleanupTask : PeriodicTask by PeriodicTask(DemoTasks.Cleanup, every = DemoTasks.CLEANUP_EVERY)