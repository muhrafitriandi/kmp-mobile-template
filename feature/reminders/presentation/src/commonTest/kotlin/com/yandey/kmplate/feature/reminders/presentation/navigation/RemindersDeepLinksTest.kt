package com.yandey.kmplate.feature.reminders.presentation.navigation

import com.yandey.kmplate.core.navigation.deeplink.DeepLink
import com.yandey.kmplate.core.navigation.route.RemindersRoute
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RemindersDeepLinksTest {
    private fun parse(url: String) = remindersDeepLinks(startRoute = RemindersRoute.Home).parse(DeepLink.parse(url).shouldNotBeNull())

    @Test
    fun theLinkOfAReminder_opensItsScreen_overTheStartScreen() {
        parse(REMINDERS_LINK) shouldBe listOf(RemindersRoute.Home, RemindersRoute.Home)
    }

    @Test
    fun anyOtherLink_isNotOurs() {
        parse("$REMINDERS_LINK/1") shouldBe null
        parse("kmplate://articles") shouldBe null
    }
}