package com.yandey.kmplate.core.background.window

import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.queue.TaskQueueScheduler
import com.yandey.kmplate.core.background.queue.Window
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskScheduler
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Registers the two windows and runs the queue when the system opens one. [register] must run before launch finishes
 * (Apple's rule), so `BackgroundWork.start()` calls it from `iOSApp.init`. Work runs in its own scope, never the app
 * scope, so the window's expiration always reaches it.
 */
@Single
internal class BackgroundWindows(
    private val queue: TaskQueueScheduler,
    private val runner: Lazy<TaskRunner>,
    dispatchers: AppDispatchers,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)

    /** Once per process: registering an identifier twice throws, and so does one `Info.plist` doesn't list. */
    @OptIn(ExperimentalAtomicApi::class)
    fun register() {
        if (!registered.compareAndSet(expectedValue = false, newValue = true)) return
        WindowIdentifiers.permitted().forEach { window ->
            BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(WindowIdentifiers.of(window), usingQueue = null) { task ->
                task?.let { launch(window, it) }
            }
        }
    }

    private fun launch(window: Window, task: BGTask) {
        val completion = Completion(task)
        val job = scope.launch {
            val success = try {
                queue.runWindow(window, runner.value)
            } catch (_: CancellationException) {
                false // expired: the unfinished tasks are back in the queue
            }
            completion.complete(success)
        }
        task.expirationHandler = {
            job.cancel()
            completion.complete(false)
        }
    }

    private companion object {
        @OptIn(ExperimentalAtomicApi::class)
        val registered = AtomicBoolean(false)
    }

    /** `setTaskCompleted` exactly once: the run and the expiration race to it. */
    @OptIn(ExperimentalAtomicApi::class)
    private class Completion(private val task: BGTask) {
        private val done = AtomicBoolean(false)

        fun complete(success: Boolean) {
            if (done.compareAndSet(expectedValue = false, newValue = true)) task.setTaskCompletedWithSuccess(success)
        }
    }
}