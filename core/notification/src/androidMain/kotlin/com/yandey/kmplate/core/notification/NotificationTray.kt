package com.yandey.kmplate.core.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/** The notifications Android shows for this app. */
@Factory
internal class NotificationTray(@Provided context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.notificationManager

    fun show(notification: AppNotification, picture: Bitmap?): EmptyResult<NotificationError> {
        if (!allows(notification.topic)) return Result.Failure(NotificationError.NotAllowed)
        // Also when it exists: its name follows the app's language, and what the user chose for it stays.
        manager.createNotificationChannel(NotificationChannel(notification.topic.id, notification.topic.name, NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(notification.id, NUMBER, built(notification, picture))
        return Result.Success(Unit)
    }

    fun allows(topic: NotificationTopic): Boolean = manager.areNotificationsEnabled() && manager.getNotificationChannel(topic.id)?.importance != NotificationManager.IMPORTANCE_NONE

    fun remove(id: String) = manager.cancel(id, NUMBER)

    fun removeAll() = manager.cancelAll()

    private fun built(notification: AppNotification, picture: Bitmap?): Notification = Notification.Builder(appContext, notification.topic.id)
        .setSmallIcon(R.drawable.core_notification_icon)
        .setContentTitle(notification.title)
        .setContentText(notification.text)
        .setLargeIcon(picture)
        .setStyle(if (picture == null) Notification.BigTextStyle().bigText(notification.text) else large(picture, notification.text))
        .setContentIntent(appContext.opening(notification.link))
        .setActions(*notification.buttons(appContext).toTypedArray())
        .setAutoCancel(true)
        .build()

    /** Opened, the notification shows the picture large instead of the small one. */
    private fun large(picture: Bitmap, text: String) = Notification.BigPictureStyle().bigPicture(picture).bigLargeIcon(null as Bitmap?).setSummaryText(text)

    private companion object {
        /** The id tells them apart, as Android's tag. */
        const val NUMBER = 1
    }
}