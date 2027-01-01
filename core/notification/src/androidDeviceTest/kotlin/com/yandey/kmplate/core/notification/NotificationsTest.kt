package com.yandey.kmplate.core.notification

import android.app.Notification
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class NotificationsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val tray = NotificationTray(context, NotificationChannels(context))
    private val scheduler = FakeBackgroundScheduler()
    private val clock = TestClock()
    private val pictures = NotificationPictures(context, TestAppDispatchers(Dispatchers.Default))
    private val notifications = NotificationsImpl(tray, pictures, scheduler, clock)
    private val handler = ShowNotificationHandler(tray, pictures)
    private val run = TaskContext(attempt = 1, runId = "run")
    private val files = TestPictures(context.cacheDir)
    private val reminder = AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), link = "app://articles/7")

    @BeforeTest
    fun allow() = allowNotifications()

    @AfterTest
    fun tearDown() = runTest {
        NotificationsUserData(tray, pictures).clear() shouldBe Result.Success(Unit)
        files.delete()
    }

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
        handler.run(reminder, run) shouldBe TaskOutcome.Success
        shown(reminder.id).shouldNotBeNull()

        notifications.cancel(reminder.id) shouldBe Result.Success(Unit)

        (1..TRIES).any {
            Thread.sleep(PAUSE_MILLIS)
            context.notificationManager.activeNotifications.none { it.tag == reminder.id }
        } shouldBe true
    }

    @Test
    fun itsButtons_areShownInOrder_andOnlyTheRiskyOneAsksForTheUnlock() = runTest {
        notifications.show(
            reminder.copy(
                actions = listOf(
                    NotificationAction.Run("Done", "reminders.done"),
                    NotificationAction.Run("Delete", "reminders.delete", needsUnlock = true),
                    NotificationAction.Open("All", "app://articles"),
                ),
            ),
        ) shouldBe Result.Success(Unit)

        val buttons = shown(reminder.id).shouldNotBeNull().actions.toList()
        buttons.map { it.title.toString() } shouldBe listOf("Done", "Delete", "All")
        // Before Android 12 the second one opens the app, which asks for the unlock by itself.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            buttons.map { it.isAuthenticationRequired } shouldBe listOf(false, true, false)
            buttons.map { it.actionIntent.isBroadcast } shouldBe listOf(true, true, false)
        }
    }

    @Test
    fun aPicture_isShownSmall_andLargeWhenOpened() = runTest {
        notifications.show(reminder.copy(image = files.picture(width = 400, height = 200))) shouldBe Result.Success(Unit)

        val shown = shown(reminder.id).shouldNotBeNull()
        shown.extras.getString(Notification.EXTRA_TEMPLATE) shouldBe Notification.BigPictureStyle::class.java.name
        shown.getLargeIcon().shouldNotBeNull()
        shown.extras.getString(Notification.EXTRA_TEXT) shouldBe "Read it now"
    }

    @Test
    fun aScheduledPicture_outlivesItsFile_andIsGoneOnceShown() = runTest {
        val picture = files.picture(width = 400, height = 200)
        notifications.schedule(reminder.copy(image = picture), at = clock.now() + 48.hours) shouldBe Result.Success(Unit)
        files.delete()

        handler.run(reminder, run) shouldBe TaskOutcome.Success

        shown(reminder.id).shouldNotBeNull().getLargeIcon().shouldNotBeNull()
        pictures.kept(reminder.id).shouldBeNull()
    }

    @Test
    fun cancelling_orSchedulingWithoutOne_forgetsThePicture() = runTest {
        val withPicture = reminder.copy(image = files.picture(width = 40, height = 20))

        notifications.schedule(withPicture, at = clock.now() + 2.hours)
        notifications.schedule(reminder, at = clock.now() + 2.hours)
        pictures.kept(reminder.id).shouldBeNull()

        notifications.schedule(withPicture, at = clock.now() + 2.hours)
        notifications.cancel(reminder.id)
        pictures.kept(reminder.id).shouldBeNull()
    }

    @Test
    fun aMissingOrBrokenPicture_leavesTheTexts() = runTest {
        listOf(files.missing(), files.broken()).forEach { image ->
            notifications.schedule(reminder.copy(image = image), at = clock.now() + 2.hours) shouldBe Result.Success(Unit)
            handler.run(reminder, run) shouldBe TaskOutcome.Success

            shown(reminder.id).shouldNotBeNull().getLargeIcon().shouldBeNull()
            tray.removeAll()
        }
    }

    private companion object {
        const val TRIES = 50
        const val PAUSE_MILLIS = 100L
    }
}