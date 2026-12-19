package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import co.touchlab.kermit.StaticConfig
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.testing.time.TestClock
import kotlinx.coroutines.awaitCancellation
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import kotlin.time.Duration.Companion.seconds

@Serializable
data class ItemPayload(
    val id: String,
    val note: String = "",
)

val succeeding = TaskDefinition(TaskType("test.succeeding"), serializer<NoPayload>())
val retrying = TaskDefinition(TaskType("test.retrying"), serializer<NoPayload>(), retry = RetryPolicy(maxAttempts = 3))
val failing = TaskDefinition(TaskType("test.failing"), serializer<NoPayload>())
val slow = TaskDefinition(TaskType("test.slow"), serializer<NoPayload>(), timeout = 5.seconds)
val throwing = TaskDefinition(TaskType("test.throwing"), serializer<NoPayload>())
val item = TaskDefinition(TaskType("test.item"), serializer<ItemPayload>())

/** Records what each handler saw, so a test can check the payload and the context it was given. */
class Calls {
    val seen = mutableListOf<Pair<Any, TaskContext>>()
}

fun testHandlers(calls: Calls = Calls()): List<BackgroundTaskHandler<*>> = listOf(
    handler(succeeding, calls) { TaskOutcome.Success },
    handler(retrying, calls) { TaskOutcome.Retry("flaky") },
    handler(failing, calls) { TaskOutcome.Failure("broken") },
    handler(slow, calls) { awaitCancellation() },
    handler(throwing, calls) { error("a bug") },
    handler(item, calls) { TaskOutcome.Success },
)

fun <P : Any> handler(
    definition: TaskDefinition<P>,
    calls: Calls = Calls(),
    body: suspend (P) -> TaskOutcome,
): BackgroundTaskHandler<P> = object : BackgroundTaskHandler<P> {
    override val definition = definition

    override suspend fun run(payload: P, context: TaskContext): TaskOutcome {
        calls.seen += payload to context
        return body(payload)
    }
}

class RecordingCrashReporter : CrashReporter {
    val exceptions = mutableListOf<Throwable>()

    override fun recordException(throwable: Throwable) {
        exceptions += throwable
    }

    override fun log(message: String) = Unit

    override fun setUserId(userId: String?) = Unit
}

fun testRunner(handlers: List<BackgroundTaskHandler<*>> = testHandlers(), crashReporter: CrashReporter = RecordingCrashReporter()): TaskRunner =
    createTaskRunner(handlers, Logger(StaticConfig()), crashReporter, TestClock())