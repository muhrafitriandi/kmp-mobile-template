package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.result.onFailure
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Schedules through `core:background`: WorkManager keeps a notification over a restart of the phone, without a receiver or a file of our own. */
@Factory
internal class NotificationsImpl(
    private val tray: NotificationTray,
    private val pictures: NotificationPictures,
    private val scheduler: BackgroundScheduler,
    private val clock: Clock,
) : Notifications {
    override suspend fun show(notification: AppNotification): EmptyResult<NotificationError> = tray.show(notification, notification.image?.let { pictures.read(it) })

    override suspend fun schedule(notification: AppNotification, at: Instant): EmptyResult<NotificationError> {
        if (!tray.allows(notification.topic)) return Result.Failure(NotificationError.NotAllowed)
        pictures.keep(notification.id, notification.image)
        val task = OneTimeTask(
            definition = NotificationTasks.Show,
            payload = notification,
            uniqueKey = notification.id,
            policy = ExistingTaskPolicy.Replace,
            initialDelay = (at - clock.now()).coerceAtLeast(Duration.ZERO),
        )
        return scheduler.enqueue(task).onFailure { pictures.forget(notification.id) }.mapError { NotificationError.Refused }
    }

    override suspend fun cancel(id: String): EmptyResult<NotificationError> {
        tray.remove(id)
        pictures.forget(id)
        return scheduler.cancel(NotificationTasks.Show.type, uniqueKey = id).mapError { NotificationError.Refused }
    }
}