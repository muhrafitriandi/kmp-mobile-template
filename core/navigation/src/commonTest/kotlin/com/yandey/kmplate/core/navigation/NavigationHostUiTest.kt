package com.yandey.kmplate.core.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class NavigationHostUiTest {
    @Test
    fun everyRouteThatComesOnTop_isReportedOnce_includingTheStartRouteAndBack() = runComposeUiTest {
        val shown = mutableListOf<NavRoute>()
        lateinit var navigator: Navigator
        setContent {
            NavigationHost(startRoute = ArticlesRoute.List, onRouteShown = { shown += it }) {
                navigator = it
                entry<ArticlesRoute.List> {}
                entry<ArticlesRoute.Detail> {}
            }
        }

        runOnIdle { navigator.goTo(ArticlesRoute.Detail(articleId = 1)) }
        runOnIdle { navigator.goBack() }
        waitForIdle()

        shown shouldBe listOf(ArticlesRoute.List, ArticlesRoute.Detail(articleId = 1), ArticlesRoute.List)
    }
}