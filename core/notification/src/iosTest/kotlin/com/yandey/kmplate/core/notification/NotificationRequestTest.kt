package com.yandey.kmplate.core.notification

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class NotificationRequestTest {
    private val reminder = AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), link = "app://articles/7")

    @Test
    fun aRequest_hasTheTexts_theTopic_andTheLinkATapOpens() {
        val request = reminder.toRequest(after = 2.minutes)

        request.identifier shouldBe "article-7"
        request.content.title shouldBe "Starship"
        request.content.body shouldBe "Read it now"
        request.content.threadIdentifier shouldBe "reminders"
        request.content.userInfo[LINK] shouldBe "app://articles/7"
        (request.trigger as? UNTimeIntervalNotificationTrigger).shouldNotBeNull().timeInterval shouldBe 120.0
    }

    @Test
    fun now_orATimeThatHasPassed_showsItAtOnce() {
        listOf(null, Duration.ZERO, (-1).minutes).forEach { reminder.toRequest(after = it).trigger.shouldBeNull() }
    }
}