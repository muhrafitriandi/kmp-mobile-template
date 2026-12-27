package com.yandey.kmplate.core.background.window

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.queue.Window
import com.yandey.kmplate.core.background.queue.WindowRequest
import com.yandey.kmplate.core.background.queue.WindowSubmitter
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import org.koin.core.annotation.Single
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeNotPermitted
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeTooManyPendingTaskRequests
import platform.BackgroundTasks.BGTaskSchedulerErrorCodeUnavailable
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.dateWithTimeIntervalSince1970

/** The two identifiers listed in `Info.plist` (`BGTaskSchedulerPermittedIdentifiers`), under the app's bundle id. */
internal object WindowIdentifiers {
    private const val MILLIS_PER_SECOND = 1_000.0
    private const val PERMITTED_KEY = "BGTaskSchedulerPermittedIdentifiers"

    fun of(window: Window, bundleId: String = NSBundle.mainBundle.bundleIdentifier.orEmpty()): String = when (window) {
        Window.Refresh -> "$bundleId.background.refresh"
        Window.Processing -> "$bundleId.background.processing"
    }

    /**
     * The windows `Info.plist` lists. iOS throws when the app registers an identifier that isn't listed, so an app that
     * removed the keys (no background work, docs/NEW_PROJECT.md) registers and submits nothing.
     */
    fun permitted(
        listed: List<*>? = NSBundle.mainBundle.objectForInfoDictionaryKey(PERMITTED_KEY) as? List<*>,
        bundleId: String = NSBundle.mainBundle.bundleIdentifier.orEmpty(),
    ): Set<Window> = Window.entries.filterTo(mutableSetOf()) { listed.orEmpty().contains(of(it, bundleId)) }

    fun dateOf(epochMillis: Long): NSDate = NSDate.dateWithTimeIntervalSince1970(epochMillis / MILLIS_PER_SECOND)
}

/** Submits a window request to `BGTaskScheduler`: one pending request per identifier, so a new one replaces the old. */
@Single
internal class WindowSubmitterImpl : WindowSubmitter {
    private val permitted by lazy { WindowIdentifiers.permitted() }

    override fun submit(window: Window, request: WindowRequest?): EmptyResult<ScheduleError> {
        val identifier = WindowIdentifiers.of(window)
        return when {
            // Also in an app without background work: a window it doesn't list has nothing to withdraw.
            request == null -> {
                if (window in permitted) BGTaskScheduler.sharedScheduler.cancelTaskRequestWithIdentifier(identifier)
                Result.Success(Unit)
            }

            window !in permitted -> Result.Failure(ScheduleError.NotPermitted)

            else -> submit(request.toTaskRequest(window, identifier))
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun submit(taskRequest: BGTaskRequest): EmptyResult<ScheduleError> = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        if (BGTaskScheduler.sharedScheduler.submitTaskRequest(taskRequest, error.ptr)) {
            Result.Success(Unit)
        } else {
            Result.Failure(scheduleErrorFor(error.value?.code, error.value?.localizedDescription))
        }
    }
}

private fun WindowRequest.toTaskRequest(window: Window, identifier: String): BGTaskRequest {
    val request = when (window) {
        Window.Refresh -> BGAppRefreshTaskRequest(identifier = identifier)

        Window.Processing -> BGProcessingTaskRequest(identifier = identifier).also {
            it.requiresNetworkConnectivity = network
            it.requiresExternalPower = charging
        }
    }
    request.earliestBeginDate = WindowIdentifiers.dateOf(earliestMillis)
    return request
}

/** `BGTaskScheduler.Error` codes from `submit`; anything else keeps the platform's text for the log. */
internal fun scheduleErrorFor(code: Long?, message: String?): ScheduleError = when (code) {
    BGTaskSchedulerErrorCodeNotPermitted -> ScheduleError.NotPermitted
    BGTaskSchedulerErrorCodeTooManyPendingTaskRequests -> ScheduleError.TooManyPending
    BGTaskSchedulerErrorCodeUnavailable -> ScheduleError.Unavailable
    else -> ScheduleError.Platform(message ?: "BGTaskScheduler error $code")
}