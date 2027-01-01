package com.yandey.kmplate.core.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
        .setContentIntent(opens(notification.link))
        .setAutoCancel(true)
        .build()

    /** Opened, the notification shows the picture large instead of the small one. */
    private fun large(picture: Bitmap, text: String) = Notification.BigPictureStyle().bigPicture(picture).bigLargeIcon(null as Bitmap?).setSummaryText(text)

    /** The same way in as any other deep link, but always this app: a second flavor on the phone has the same scheme. */
    private fun opens(link: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(appContext.packageName)
        return PendingIntent.getActivity(appContext, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        /** The id tells them apart, as Android's tag. */
        const val NUMBER = 1
    }
}