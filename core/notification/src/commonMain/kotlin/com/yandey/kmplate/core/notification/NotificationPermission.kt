package com.yandey.kmplate.core.notification

import androidx.compose.runtime.Composable

/** Asks the user whether the app may show notifications. */
fun interface NotificationPermission {
    /**
     * Asks, unless the user has answered before: the systems ask once (iOS) or twice (Android), then only their settings
     * change the answer. Ask right after the user chose something that needs a notification, never at the first start.
     */
    fun request()
}

/**
 * The question for this screen. Call it in the Entry, ask from an effect, and send [onAnswer] to the ViewModel as an
 * event: `true` when notifications are allowed, also when the user didn't have to be asked. After a `false`, say what
 * won't work and offer the app's settings (`ExternalActions.openAppSettings`).
 */
@Composable
expect fun rememberNotificationPermission(onAnswer: (allowed: Boolean) -> Unit): NotificationPermission