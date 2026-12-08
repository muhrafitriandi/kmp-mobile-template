package com.yandey.kmplate.core.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class NavigationHostUiTest {
    @Test
    fun everyRouteThatComesOnTop_isReportedOnce_includingTheStartRouteAndBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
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

    @Test
    fun aDeepLink_replacesTheBackStack_andAnUnknownOneShowsTheStartRoute() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val shown = mutableListOf<NavRoute>()
        val inbox = DeepLinkInbox()
        val parser = DeepLinkParser { link ->
            link.path.singleOrNull()?.toLongOrNull()?.let { listOf(ArticlesRoute.List, ArticlesRoute.Detail(articleId = it)) }
        }
        inbox.open("app://articles/7") // before the first composition, like a cold start
        setContent {
            NavigationHost(startRoute = ArticlesRoute.List, onRouteShown = { shown += it }, deepLinks = inbox.links, deepLinkParsers = listOf(parser)) {
                entry<ArticlesRoute.List> {}
                entry<ArticlesRoute.Detail> {}
            }
        }
        waitForIdle()
        runOnIdle { inbox.open("app://unknown") }
        waitForIdle()

        shown.last() shouldBe ArticlesRoute.List
        (ArticlesRoute.Detail(articleId = 7) in shown) shouldBe true
    }
}