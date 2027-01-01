package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import kotlin.time.Instant

/**
 * Notifications the app shows itself, without a server (ADR 0045). The user allows them first ([NotificationPermission]).
 * Injected where they are needed; tests use `FakeNotifications` (`core:testing`).
 */
interface Notifications {
    /** Shows [notification] now, also while the app is open. */
    suspend fun show(notification: AppNotification): EmptyResult<NotificationError>

    /**
     * Shows [notification] at [at], also when the app is closed or the phone was restarted; at once when that has passed.
     * iOS is on time. Android may be late, by minutes or, while the phone lies unused, by hours: right for "read this
     * tonight", wrong for an alarm clock. After a force stop, Android shows it only when the user opens the app again;
     * some brands force stop an app that is swiped out of the recent apps (kmp-background-work, "Platform support").
     */
    suspend fun schedule(notification: AppNotification, at: Instant): EmptyResult<NotificationError>

    /** Takes back the notification with [id]: a scheduled one won't show, a shown one goes. */
    suspend fun cancel(id: String): EmptyResult<NotificationError>
}

/** Why a notification wasn't shown or scheduled. */
sealed interface NotificationError : Error {
    /** The user turned the app's notifications, or this topic, off. */
    data object NotAllowed : NotificationError

    /** The system refused it. iOS keeps at most 64 scheduled ones. */
    data object Refused : NotificationError
}