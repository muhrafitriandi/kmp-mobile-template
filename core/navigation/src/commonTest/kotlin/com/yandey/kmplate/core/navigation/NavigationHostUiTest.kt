package com.yandey.kmplate.core.navigation

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeDeepLinks
import com.yandey.kmplate.core.testing.navigation.fakeDetailLink
import com.yandey.kmplate.core.testing.navigation.fakeEntries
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
    fun aSensitiveScreen_countsAsShown_untilItsTransitionIsOver() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var protectedScreens = 0
        lateinit var navigator: Navigator
        setContent {
            NavigationHost(
                startRoute = FakeRoute.Home,
                routeSerializers = fakeRouteSerializers,
                whileSensitive = {
                    DisposableEffect(Unit) {
                        protectedScreens++
                        onDispose { protectedScreens-- }
                    }
                },
            ) {
                navigator = it
                fakeEntries(it)
            }
        }
        runOnIdle { protectedScreens shouldBe 0 }

        runOnIdle { navigator.goTo(FakeRoute.Secret) }
        runOnIdle { protectedScreens shouldBe 1 }

        mainClock.autoAdvance = false
        runOnUiThread { navigator.goBack() }
        repeat(3) { mainClock.advanceTimeByFrame() }
        onNodeWithText("Fake secret").assertExists()
        protectedScreens shouldBe 1

        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText("Fake secret").assertDoesNotExist()
        protectedScreens shouldBe 0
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

    @Test
    fun aWideWindow_showsTheListAndItsDetailSideBySide_keepsTheSelectionAcrossSizes_andBackClosesTheDetailFirst() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val systemBack = DirectNavigationEventInput()
        var wide by mutableStateOf(true)
        lateinit var navigator: Navigator
        setContent {
            val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher.addInput(systemBack)
                onDispose { dispatcher.removeInput(systemBack) }
            }
            NavigationHost(startRoute = FakeRoute.Home, routeSerializers = fakeRouteSerializers, twoPanes = wide) { host ->
                navigator = host
                entry<FakeRoute.Home>(metadata = ListDetail.list { BasicText("Nothing selected") }) { BasicText("The list") }
                entry<FakeRoute.Detail>(metadata = ListDetail.detail()) { route -> BasicText("Detail ${route.id}") }
            }
        }
        onNodeWithText("The list").assertIsDisplayed()
        onNodeWithText("Nothing selected").assertIsDisplayed()

        runOnIdle { navigator.goToInPlace(FakeRoute.Detail(id = 1)) }
        onNodeWithText("The list").assertIsDisplayed()
        onNodeWithText("Detail 1").assertIsDisplayed()

        // The selection is the back stack, so it outlives the layout: a narrow window shows only the detail.
        wide = false
        onNodeWithText("Detail 1").assertIsDisplayed()
        onNodeWithText("The list").assertDoesNotExist()
        wide = true
        onNodeWithText("The list").assertIsDisplayed()
        onNodeWithText("Detail 1").assertIsDisplayed()

        // Back closes the detail pane and leaves the list, which is the root.
        runOnIdle { systemBack.backCompleted() }
        onNodeWithText("The list").assertIsDisplayed()
        onNodeWithText("Nothing selected").assertIsDisplayed()
        onNodeWithText("Detail 1").assertDoesNotExist()
    }
}