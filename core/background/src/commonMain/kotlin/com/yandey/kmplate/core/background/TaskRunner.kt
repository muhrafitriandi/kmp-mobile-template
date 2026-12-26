package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.observability.LogTags
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

/**
 * Runs one attempt of a task: the only code the platforms call (a WorkManager worker, an iOS window). It finds the
 * handler, decodes the payload, applies the definition's timeout and `maxAttempts`, and logs the outcome. Payloads are
 * never logged.
 */
interface TaskRunner {
    /** The definitions that have a handler. */
    val definitions: List<TaskDefinition<*>>

    /**
     * Runs [type] with its encoded payload. `CancellationException` (the platform stopped the work) is rethrown; a
     * timeout is a [TaskOutcome.Retry]; any other exception is reported and is a [TaskOutcome.Failure].
     */
    suspend fun run(
        type: TaskType,
        payloadJson: String,
        context: TaskContext,
    ): TaskOutcome
}

/**
 * The runner over [handlers]. Fails when two handlers share a [TaskType]. A task starts after [preloads], as the first screen
 * does (ADR 0023): the work may have started the process, and must not run before the user's language is set.
 */
fun createTaskRunner(
    handlers: List<BackgroundTaskHandler<*>>,
    logger: Logger,
    crashReporter: CrashReporter,
    clock: Clock,
    preloads: List<Preload> = emptyList(),
): TaskRunner = TaskRunnerImpl(TaskRegistry(handlers), logger.withTag(LogTags.BACKGROUND), crashReporter, clock, preloads)

internal class TaskRunnerImpl(
    private val registry: TaskRegistry,
    private val logger: Logger,
    private val crashReporter: CrashReporter,
    private val clock: Clock,
    private val preloads: List<Preload>,
) : TaskRunner {
    override val definitions: List<TaskDefinition<*>> get() = registry.definitions

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // the worker's error boundary: a timeout is an outcome, a bug is reported
    override suspend fun run(
        type: TaskType,
        payloadJson: String,
        context: TaskContext,
    ): TaskOutcome {
        val handler = registry[type]
        if (handler == null) {
            // A task queued by an older release whose handler is gone: nothing can run it.
            logger.w { "$type attempt ${context.attempt}: no handler, dropped" }
            return TaskOutcome.Failure("no handler for $type")
        }
        val started = clock.now()
        logger.d { "$type attempt ${context.attempt} started (run ${context.runId})" }
        val outcome = try {
            withTimeout(handler.definition.timeout) {
                preloads.forEach { it.await() }
                handler.runDecoded(payloadJson, context)
            }
        } catch (_: TimeoutCancellationException) {
            TaskOutcome.Retry("timed out after ${handler.definition.timeout}")
        } catch (e: CancellationException) {
            logger.i { "$type attempt ${context.attempt} cancelled after ${clock.now() - started}" }
            throw e
        } catch (e: Exception) {
            // A worker is a process boundary: report the bug instead of crashing the background process.
            crashReporter.recordException(e)
            TaskOutcome.Failure("${e::class.simpleName} thrown")
        }
        val final = outcome.giveUpAfter(context.attempt, handler.definition.retry.maxAttempts)
        logger.i { "$type attempt ${context.attempt}: $final in ${clock.now() - started}" }
        return final
    }

    private suspend fun <P : Any> BackgroundTaskHandler<P>.runDecoded(payloadJson: String, context: TaskContext): TaskOutcome =
        when (val decoded = TaskPayloads.decode(definition.payload, payloadJson)) {
            is DecodedPayload.Decoded -> run(decoded.payload, context)

            is DecodedPayload.Undecodable -> {
                crashReporter.recordException(decoded.cause)
                TaskOutcome.Failure("undecodable payload")
            }
        }

    private fun TaskOutcome.giveUpAfter(attempt: Int, maxAttempts: Int): TaskOutcome =
        if (this is TaskOutcome.Retry && attempt >= maxAttempts) TaskOutcome.Failure("gave up after $attempt attempts: $reason") else this
}