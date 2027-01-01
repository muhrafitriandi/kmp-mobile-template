package com.yandey.kmplate.core.testing.notification

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.NotificationError
import com.yandey.kmplate.core.notification.Notifications
import kotlin.time.Instant

/** Keeps what was asked for: [shown], and [scheduled] with its time, both by id. Every call answers [failure] while it is set. */
class FakeNotifications : Notifications {
    val shown = mutableMapOf<String, AppNotification>()
    val scheduled = mutableMapOf<String, Pair<AppNotification, Instant>>()
    var failure: NotificationError? = null

    override suspend fun show(notification: AppNotification): EmptyResult<NotificationError> = unlessFailing { shown[notification.id] = notification }

    override suspend fun schedule(notification: AppNotification, at: Instant): EmptyResult<NotificationError> = unlessFailing { scheduled[notification.id] = notification to at }

    override suspend fun cancel(id: String): EmptyResult<NotificationError> = unlessFailing {
        shown -= id
        scheduled -= id
    }

    private fun unlessFailing(command: () -> Unit): EmptyResult<NotificationError> {
        failure?.let { return Result.Failure(it) }
        command()
        return Result.Success(Unit)
    }
}