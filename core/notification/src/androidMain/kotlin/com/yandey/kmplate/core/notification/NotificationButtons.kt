package com.yandey.kmplate.core.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build

/** The notification's buttons, in its order. */
internal fun AppNotification.buttons(context: Context): List<Notification.Action> = actions.mapIndexed { position, action ->
    when (action) {
        is NotificationAction.Open -> button(action, context.opening(action.link)).build()

        is NotificationAction.Run -> when {
            !action.needsUnlock -> button(action, running(context, position, action)).build()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> button(action, running(context, position, action)).setAuthenticationRequired(true).build()
            else -> button(action, context.opening(link)).build() // opening a screen always asks for the unlock
        }
    }
}

/** The same way in as any other deep link, but always this app: a second flavor on the phone has the same scheme. */
internal fun Context.opening(link: String): PendingIntent {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(packageName)
    return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
}

/** No icon: Android shows none since version 7. */
private fun button(action: NotificationAction, intent: PendingIntent) = Notification.Action.Builder(null as Icon?, action.label, intent)

private fun AppNotification.running(
    context: Context,
    position: Int,
    action: NotificationAction.Run,
): PendingIntent {
    val intent = Intent(context, NotificationActionReceiver::class.java)
        // Android tells two buttons apart by the address, not by what the intent carries.
        .setData(Uri.fromParts("notification", id, position.toString()))
        .putExtra(NotificationActionReceiver.TAPPED, TappedAction.serializer().store(TappedAction(this, action)))
    return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}