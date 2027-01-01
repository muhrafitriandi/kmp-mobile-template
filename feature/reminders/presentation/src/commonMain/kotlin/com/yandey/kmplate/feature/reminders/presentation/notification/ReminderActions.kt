package com.yandey.kmplate.feature.reminders.presentation.notification

import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.NotificationActionHandler
import com.yandey.kmplate.core.notification.Notifications
import com.yandey.kmplate.feature.reminders.presentation.home.ReminderDelay
import org.koin.core.annotation.Factory
import kotlin.time.Clock

/** "Remind me again": the same reminder after the same time, which is the argument ([ReminderDelay.name]). */
@Factory
internal class ReminderAgain(
    private val notifications: Notifications,
    private val clock: Clock,
) : NotificationActionHandler {
    override val id = ID

    override suspend fun run(notification: AppNotification, argument: String) {
        val delay = ReminderDelay.entries.find { it.name == argument } ?: return // of an older release
        notifications.schedule(notification, at = clock.now() + delay.duration) // refused: the user turned them off
    }

    companion object {
        const val ID = "reminders.again"
    }
}

/** "Done": the reminder is gone with its notification. An app that keeps its reminders marks this one here, with a use case. */
@Factory
internal class ReminderDone : NotificationActionHandler {
    override val id = ID

    override suspend fun run(notification: AppNotification, argument: String) = Unit

    companion object {
        const val ID = "reminders.done"
    }
}