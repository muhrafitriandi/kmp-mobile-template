package com.yandey.kmplate.core.notification

import android.app.Notification
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class NotificationsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val tray = NotificationTray(context)
    private val scheduler = FakeBackgroundScheduler()
    private val clock = TestClock()
    private val notifications = NotificationsImpl(tray, scheduler, clock)
    private val reminder = AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), link = "app://articles/7")

    @BeforeTest
    fun allow() = allowNotifications()

    @AfterTest
    fun tearDown() = tray.removeAll()

    /** Android shows a notification a moment after it was handed over. */
    private fun shown(id: String): Notification? = (1..TRIES).firstNotNullOfOrNull {
        context.notificationManager.activeNotifications.firstOrNull { it.tag == id }?.notification.also { found -> if (found == null) Thread.sleep(PAUSE_MILLIS) }
    }

    @Test
    fun aNotification_isShown_withItsTexts_andOpensOnATap() = runTest {
        notifications.show(reminder) shouldBe Result.Success(Unit)

        val shown = shown(reminder.id).shouldNotBeNull()
        shown.extras.getString(Notification.EXTRA_TITLE) shouldBe "Starship"
        shown.extras.getString(Notification.EXTRA_TEXT) shouldBe "Read it now"
        shown.contentIntent.creatorPackage shouldBe context.packageName
    }

    @Test
    fun aScheduledOne_waitsForItsTime_andReplacesTheEarlierOne() = runTest {
        notifications.schedule(reminder, at = clock.now() + 2.hours) shouldBe Result.Success(Unit)
        notifications.schedule(reminder, at = clock.now() - 1.hours) shouldBe Result.Success(Unit)

        scheduler.enqueued.map { it.initialDelay } shouldBe listOf(2.hours, Duration.ZERO)
        scheduler.enqueued.map { it.uniqueKey } shouldBe listOf("article-7", "article-7")
    }

    @Test
    fun whenItsTimeComes_itIsShown_andCancellingRemovesIt() = runTest {
        ShowNotificationHandler(tray).run(reminder, TaskContext(attempt = 1, runId = "run")) shouldBe TaskOutcome.Success
        shown(reminder.id).shouldNotBeNull()

        notifications.cancel(reminder.id) shouldBe Result.Success(Unit)

        (1..TRIES).any {
            Thread.sleep(PAUSE_MILLIS)
            context.notificationManager.activeNotifications.none { it.tag == reminder.id }
        } shouldBe true
    }

    private companion object {
        const val TRIES = 50
        const val PAUSE_MILLIS = 100L
    }
}