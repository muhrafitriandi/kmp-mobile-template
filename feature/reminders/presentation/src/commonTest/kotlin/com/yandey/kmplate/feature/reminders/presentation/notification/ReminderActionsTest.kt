package com.yandey.kmplate.feature.reminders.presentation.notification

import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.NotificationTopic
import com.yandey.kmplate.core.testing.notification.FakeNotifications
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class ReminderActionsTest {
    private val notifications = FakeNotifications()
    private val clock = TestClock()
    private val reminder = AppNotification("reminder", "Your reminder", "Call the garage", NotificationTopic("reminders", "Reminders"), "kmplate://reminders")

    @Test
    fun again_schedulesTheSameReminder_afterTheSameTime() = runTest {
        ReminderAgain(notifications, clock).run(reminder, argument = "HOUR")

        notifications.scheduled.values.single() shouldBe (reminder to clock.now() + 1.hours)
    }

    @Test
    fun aTimeThisReleaseDoesntKnow_schedulesNothing() = runTest {
        ReminderAgain(notifications, clock).run(reminder, argument = "FORTNIGHT")

        notifications.scheduled.shouldBeEmpty()
    }

    @Test
    fun done_leavesNothingBehind() = runTest {
        ReminderDone().run(reminder, argument = "")

        notifications.scheduled.shouldBeEmpty()
    }
}