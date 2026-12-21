package com.yandey.kmplate.core.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeDeepLinks
import com.yandey.kmplate.core.testing.navigation.fakeDetailLink
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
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
            NavigationHost(startRoute = FakeRoute.Home, routeSerializers = fakeRouteSerializers, onRouteShown = { shown += it }) {
                navigator = it
                entry<FakeRoute.Home> {}
                entry<FakeRoute.Detail> {}
            }
        }

        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 1)) }
        runOnIdle { navigator.goBack() }
        waitForIdle()

        shown shouldBe listOf(FakeRoute.Home, FakeRoute.Detail(id = 1), FakeRoute.Home)
    }

    @Test
    fun aResultSentBack_reachesTheScreenUnder_onceItIsShownAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val picked = ResultKey<Long>("test.picked")
        val received = mutableListOf<Long>()
        lateinit var navigator: Navigator
        setContent {
            NavigationHost(startRoute = FakeRoute.Home, routeSerializers = fakeRouteSerializers) { host ->
                navigator = host
                entry<FakeRoute.Home> { ObserveResults(host, picked) { result -> received += result } }
                entry<FakeRoute.Detail> {}
            }
        }

        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 3)) }
        runOnIdle { navigator.goBack(picked, 3L) }
        waitForIdle()

        received shouldBe listOf(3L)
    }

    @Test
    fun aDeepLink_replacesTheBackStack_andAnUnknownOneShowsTheStartRoute() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val shown = mutableListOf<NavRoute>()
        val inbox = DeepLinkInbox()
        inbox.open(fakeDetailLink(id = 7)) // before the first composition, like a cold start
        setContent {
            NavigationHost(
                startRoute = FakeRoute.Home,
                routeSerializers = fakeRouteSerializers,
                onRouteShown = { shown += it },
                deepLinks = inbox.links,
                deepLinkParsers = listOf(fakeDeepLinks),
            ) {
                entry<FakeRoute.Home> {}
                entry<FakeRoute.Detail> {}
            }
        }
        waitForIdle()
        runOnIdle { inbox.open("app://unknown") }
        waitForIdle()

        shown.last() shouldBe FakeRoute.Home
        (FakeRoute.Detail(id = 7) in shown) shouldBe true
    }
}