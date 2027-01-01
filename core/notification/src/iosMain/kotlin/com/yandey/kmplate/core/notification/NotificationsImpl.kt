package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAttachment
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant

/** iOS keeps and shows a scheduled notification itself: the app doesn't have to run. */
@Factory
internal class NotificationsImpl(
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val categories: NotificationCategories,
) : Notifications {
    override suspend fun show(notification: AppNotification): EmptyResult<NotificationError> = add(notification, after = null)

    override suspend fun schedule(notification: AppNotification, at: Instant): EmptyResult<NotificationError> = add(notification, after = at - clock.now())

    override suspend fun cancel(id: String): EmptyResult<NotificationError> {
        val center = notificationCenter() ?: return Result.Failure(NotificationError.Refused)
        center.removePendingNotificationRequestsWithIdentifiers(listOf(id))
        center.removeDeliveredNotificationsWithIdentifiers(listOf(id))
        return Result.Success(Unit)
    }

    private suspend fun add(notification: AppNotification, after: Duration?): EmptyResult<NotificationError> {
        val center = notificationCenter()
        return when {
            center == null -> Result.Failure(NotificationError.Refused)
            !center.isAllowed() -> Result.Failure(NotificationError.NotAllowed)
            else -> center.added(notification, after)
        }
    }

    private suspend fun UNUserNotificationCenter.added(notification: AppNotification, after: Duration?): EmptyResult<NotificationError> {
        categories.register(this, notification.actions)
        val isAccepted = notification.image?.let { acceptsWithPicture(notification, it, after) } == true || accepts(notification.toRequest(after))
        return if (isAccepted) Result.Success(Unit) else Result.Failure(NotificationError.Refused)
    }

    private suspend fun UNUserNotificationCenter.isAllowed(): Boolean = suspendCancellableCoroutine { done ->
        getNotificationSettingsWithCompletionHandler { done.resume(it?.authorizationStatus == UNAuthorizationStatusAuthorized) }
    }

    /** Not stopped halfway: iOS may still be taking the file. */
    private suspend fun UNUserNotificationCenter.acceptsWithPicture(
        notification: AppNotification,
        image: LocalFile,
        after: Duration?,
    ): Boolean = withContext(dispatchers.io + NonCancellable) {
        image.attached { attachment -> attachment != null && accepts(notification.toRequest(after, attachment)) }
    }

    /** iOS keeps the request also when nobody waits for its answer any more. */
    private suspend fun UNUserNotificationCenter.accepts(request: UNNotificationRequest): Boolean = suspendCancellableCoroutine { done ->
        addNotificationRequest(request) { error -> done.resume(error == null) }
    }
}

/** Null, or a time that has passed, shows it at once: iOS takes no delay of zero. */
internal fun AppNotification.toRequest(after: Duration?, attachment: UNNotificationAttachment? = null): UNNotificationRequest {
    val content = UNMutableNotificationContent().apply {
        setTitle(this@toRequest.title) // a bare title is the content's own, still empty
        setBody(text)
        setThreadIdentifier(topic.id)
        setSound(UNNotificationSound.defaultSound)
        setUserInfo(mapOf<Any?, Any?>(LINK to link, NOTIFICATION to AppNotification.serializer().store(this@toRequest)))
        if (actions.isNotEmpty()) setCategoryIdentifier(actions.categoryId)
        setAttachments(listOfNotNull(attachment))
    }
    val trigger = after?.takeIf { it.isPositive() }?.let { UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(it.toDouble(DurationUnit.SECONDS), repeats = false) }
    return UNNotificationRequest.requestWithIdentifier(id, content, trigger)
}

/** Where a notification keeps its deep link. */
internal const val LINK = "link"

/** Where it keeps itself, for its buttons. */
internal const val NOTIFICATION = "notification"