package com.yandey.kmplate.core.navigation

import com.yandey.kmplate.core.testing.navigation.FakeRoute
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BreadcrumbTest {
    @Test
    fun aBreadcrumb_isTheRouteType_withItsGroup_andNeverItsArguments() {
        FakeRoute.Home.breadcrumb() shouldBe "FakeRoute.Home"
        FakeRoute.Detail(id = 4242).breadcrumb() shouldBe "FakeRoute.Detail"
    }
}