package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionAuthenticationRequired
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import kotlin.test.Test

class NotificationButtonsTest {
    private val done = NotificationAction.Run("Done", "reminders.done", argument = "7")
    private val delete = NotificationAction.Run("Delete", "reminders.delete", needsUnlock = true)
    private val all = NotificationAction.Open("All", "app://articles")
    private val reminder =
        AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), "app://articles/7", actions = listOf(done, delete, all))

    @Test
    fun theCategory_hasTheButtonsInOrder_andWhatTheyNeed() {
        val category = reminder.actions.toCategory()

        category.identifier shouldBe reminder.toRequest(after = null).content.categoryIdentifier
        category.actions.map { it as UNNotificationAction }.map { it.title to it.options } shouldContainExactly listOf(
            "Done" to UNNotificationActionOptionNone,
            "Delete" to UNNotificationActionOptionAuthenticationRequired,
            "All" to UNNotificationActionOptionForeground,
        )
    }

    @Test
    fun theSameButtons_areOneCategory_whateverTheyAreAbout() {
        listOf(done.copy(argument = "8")).categoryId shouldBe listOf(done).categoryId
        listOf(done.copy(label = "Selesai")).categoryId shouldNotBe listOf(done).categoryId
        listOf(done.copy(needsUnlock = true)).categoryId shouldNotBe listOf(done).categoryId
    }

    @Test
    fun aTap_isTheButtonItWasOn_orTheNotification() {
        val kept = reminder.toRequest(after = null).content.userInfo

        tapOf(kept, button = "0") shouldBe Tap.Run(TappedAction(reminder, done))
        tapOf(kept, button = "2") shouldBe Tap.Link("app://articles")
        tapOf(kept, UNNotificationDefaultActionIdentifier) shouldBe Tap.Link("app://articles/7")
        tapOf(kept, button = "9") shouldBe Tap.Link("app://articles/7")
        tapOf(emptyMap<Any?, Any?>(), button = "0") shouldBe null
    }

    @Test
    fun iOSIsToldWhenTheWorkEnds_afterSuccess_aBug_orTooLong() = runTest {
        val order = mutableListOf<String>()
        val works = mapOf<String, suspend () -> Unit>("ok" to { order += "ok" }, "bug" to { error("bug") }, "slow" to { awaitCancellation() })
        val handlers = works.map { (name, work) ->
            object : NotificationActionHandler {
                override val id = name

                override suspend fun run(notification: AppNotification, argument: String) = work()
            }
        }
        val dispatcher = StandardTestDispatcher(testScheduler)
        val taps =
            NotificationTaps(
                lazy {
                    NotificationActions(handlers)
                },
                listOf(Preload("language") { order += "language" }),
                ApplicationScope(CoroutineScope(SupervisorJob() + dispatcher)),
                TestAppDispatchers(dispatcher),
            )

        val failures = unexpectedFailuresDuring {
            works.keys.forEach { name ->
                taps.run(TappedAction(reminder, done.copy(handler = name))) { order += "done" }
                advanceUntilIdle()
            }
        }

        order shouldContainExactly listOf("language", "ok", "done", "language", "done", "language", "done")
        failures.size shouldBe 2
    }
}