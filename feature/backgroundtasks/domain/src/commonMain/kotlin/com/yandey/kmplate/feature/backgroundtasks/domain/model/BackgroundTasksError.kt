package com.yandey.kmplate.feature.backgroundtasks.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the background-tasks sample (kmp-error-handling). */
sealed interface BackgroundTasksError : Error {
    /** The platform didn't accept the task. Expected on iOS, where the user can turn Background App Refresh off. */
    data class NotScheduled(val reason: Refusal) : BackgroundTasksError

    data class Data(val error: DataError) : BackgroundTasksError

    /** Why the platform refused. */
    enum class Refusal { NotPermitted, Unavailable, TooManyPending, Other }
}