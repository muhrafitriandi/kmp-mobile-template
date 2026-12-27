package com.yandey.kmplate.core.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** iOS asks once. After that it answers at once with what the user chose, here or in the settings. */
@Composable
actual fun rememberNotificationPermission(onAnswer: (allowed: Boolean) -> Unit): NotificationPermission {
    val currentOnAnswer by rememberUpdatedState(onAnswer)
    return remember {
        NotificationPermission {
            val alertAndSound = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
            UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(alertAndSound) { allowed, _ ->
                dispatch_async(dispatch_get_main_queue()) { currentOnAnswer(allowed) }
            }
        }
    }
}