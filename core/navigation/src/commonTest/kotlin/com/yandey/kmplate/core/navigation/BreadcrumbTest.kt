package com.yandey.kmplate.core.navigation

import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BreadcrumbTest {
    @Test
    fun aBreadcrumb_isTheRouteType_withItsGroup_andNeverItsArguments() {
        ArticlesRoute.List.breadcrumb() shouldBe "ArticlesRoute.List"
        ArticlesRoute.Detail(articleId = 4242).breadcrumb() shouldBe "ArticlesRoute.Detail"
    }
}