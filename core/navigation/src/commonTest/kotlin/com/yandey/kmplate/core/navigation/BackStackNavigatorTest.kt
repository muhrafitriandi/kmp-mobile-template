package com.yandey.kmplate.core.navigation

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class BackStackNavigatorTest {
    private data class Route(val id: String) : NavRoute

    private val root = Route("root")
    private val detail = Route("detail")
    private val unregistered = Route("unregistered")

    private val refused = mutableListOf<NavRoute>()

    private val time = TestTimeSource()

    private fun navigatorFor(backStack: MutableList<NavRoute>) = BackStackNavigator(
        backStack,
        isRegistered = { it != unregistered },
        onRefused = { refused += it },
        timeSource = time,
        pushWindow = 300.milliseconds,
    )

    /** A deliberate next tap, after the screen opened: the push has entered and the window has passed. */
    private fun BackStackNavigator.later() {
        onPushShown()
        time += 1_000.milliseconds
    }

    @Test
    fun goTo_pushesANewRoute_butIgnoresTheRouteAlreadyOnTop() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.goTo(detail) // double tap
        navigator.goTo(Route("detail")) // equal route from another click handler

        backStack shouldBe listOf<NavRoute>(root, detail)
    }

    @Test
    fun goTo_allowsTheSameRouteAgain_whenItIsNotOnTop() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.later()
        navigator.goTo(Route("other"))
        navigator.later()
        navigator.goTo(detail)

        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"), detail)
    }

    @Test
    fun goTo_ignoresASecondPush_withinThePushWindow_evenOfAnotherRoute() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        time += 299.milliseconds
        navigator.goTo(Route("other")) // a second row tapped in the same gesture

        backStack shouldBe listOf<NavRoute>(root, detail)
        navigator.onPushShown()
        time += 1.milliseconds
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"))
    }

    @Test
    fun goTo_ignoresASecondPush_untilTheFirstHasEntered_evenAfterThePushWindow() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.awaitedPush shouldBe detail
        time += 1_000.milliseconds // the list still fades out, and takes a tap, after the window
        navigator.goTo(Route("other"))

        backStack shouldBe listOf<NavRoute>(root, detail)
        navigator.onPushShown()
        navigator.awaitedPush shouldBe null
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"))
    }

    @Test
    fun aPushPoppedBeforeItEntered_doesNotHoldBackTheNextOne() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.goBack() shouldBe true
        time += 1_000.milliseconds
        navigator.goTo(Route("other"))

        backStack shouldBe listOf<NavRoute>(root, Route("other"))
    }

    @Test
    fun replaceAll_andADeepLink_endTheWaitForAPush() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.replaceAll(root)
        navigator.awaitedPush shouldBe null
        time += 1_000.milliseconds
        navigator.goTo(detail)
        navigator.awaitedPush shouldBe detail
        navigator.replaceStack(listOf(root))
        navigator.awaitedPush shouldBe null
    }

    @Test
    fun goBack_andReplaceAll_areNotThrottled() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.goBack() shouldBe true
        navigator.replaceAll(detail)

        backStack shouldBe listOf<NavRoute>(detail)
    }

    @Test
    fun aRefusedRoute_orTheRouteOnTop_doesNotStartThePushWindow() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(unregistered)
        navigator.goTo(root)
        navigator.goTo(detail)

        backStack shouldBe listOf<NavRoute>(root, detail)
    }

    @Test
    fun goTo_refusesARouteWithoutAnEntry_andKeepsTheUserWhereTheyAre() {
        val backStack = mutableListOf<NavRoute>(root, detail)

        navigatorFor(backStack).goTo(unregistered)

        backStack shouldBe listOf<NavRoute>(root, detail)
    }

    @Test
    fun goBack_popsOneRoute_andReturnsFalseAtTheRootWithoutEmptyingTheStack() {
        val backStack = mutableListOf<NavRoute>(root, detail)
        val navigator = navigatorFor(backStack)

        navigator.goBack() shouldBe true
        navigator.goBack() shouldBe false
        navigator.goBack() shouldBe false

        backStack shouldBe listOf<NavRoute>(root)
    }

    @Test
    fun replaceAll_leavesOnlyTheNewRoute_evenWhenItWasAlreadyInTheStack() {
        val backStack = mutableListOf<NavRoute>(root, detail, Route("other"))

        navigatorFor(backStack).replaceAll(root)

        backStack shouldBe listOf<NavRoute>(root)
    }

    @Test
    fun replaceAll_refusesARouteWithoutAnEntry_andKeepsTheWholeStack() {
        val backStack = mutableListOf<NavRoute>(root, detail)

        navigatorFor(backStack).replaceAll(unregistered)

        backStack shouldBe listOf<NavRoute>(root, detail)
    }

    @Test
    fun aRouteWithoutAnEntry_isReportedOncePerAttempt_butADoubleTapIsNot() {
        val backStack = mutableListOf<NavRoute>(root, detail)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail) // already on top: a double tap, not an error
        navigator.goTo(unregistered)
        navigator.replaceAll(unregistered)

        refused shouldBe listOf<NavRoute>(unregistered, unregistered)
    }

    @Test
    fun replaceStack_showsTheDeepLinkStack_andDropsRoutesWithoutAnEntry() {
        val backStack = mutableListOf<NavRoute>(root, Route("old"))
        val navigator = navigatorFor(backStack)

        navigator.replaceStack(listOf(root, unregistered, detail))

        backStack shouldBe listOf<NavRoute>(root, detail)
        refused shouldBe listOf<NavRoute>(unregistered)
    }

    @Test
    fun replaceStack_withNothingRegistered_leavesTheStackAsItWas() {
        val backStack = mutableListOf<NavRoute>(root, detail)

        navigatorFor(backStack).replaceStack(listOf(unregistered))

        backStack shouldBe listOf<NavRoute>(root, detail)
    }
}