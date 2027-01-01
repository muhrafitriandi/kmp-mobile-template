package com.yandey.kmplate.core.notification

import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** Taps the buttons the way Android does, by their intents. Koin runs, because Android creates the receiver. */
class NotificationActionReceiverTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val tray = NotificationTray(context, NotificationChannels(context))
    private val scheduler = FakeBackgroundScheduler()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val done = NotificationAction.Run("Done", "reminders.done")
    private val again = NotificationAction.Run("Again", "reminders.again", argument = "HOUR")
    private val reminder = AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), "app://articles/7", actions = listOf(done, again))

    @BeforeTest
    fun start() {
        allowNotifications()
        startKoin {
            modules(
                module {
                    single { ApplicationScope(scope) }
                    single { TappedActions(tray, scheduler) }
                },
            )
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        scope.cancel()
        tray.removeAll()
    }

    private fun isShown() = context.notificationManager.activeNotifications.any { it.tag == reminder.id }

    private fun waitUntil(condition: () -> Boolean) = (1..TRIES).any { condition().also { met -> if (!met) Thread.sleep(PAUSE_MILLIS) } }

    @Test
    fun eachButton_startsItsOwnWork_andTheNotificationGoes() {
        listOf(done, again).forEachIndexed { position, action ->
            tray.show(reminder, picture = null)
            waitUntil(::isShown) shouldBe true

            context.notificationManager.activeNotifications.single { it.tag == reminder.id }.notification.actions[position].actionIntent.send()

            waitUntil { scheduler.enqueued.size == position + 1 } shouldBe true
            scheduler.enqueued.last().payload shouldBe TappedAction(reminder, action)
            waitUntil { !isShown() } shouldBe true
        }
    }

    private companion object {
        const val TRIES = 100
        const val PAUSE_MILLIS = 100L
    }
}