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

    /** A deliberate next tap, after the screen opened: the push has been drawn and the window has passed. */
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
    fun closeFrom_closesTheRouteAndEverythingOnTopOfIt() {
        val backStack = mutableListOf<NavRoute>(root, detail, Route("step2"), Route("step3"))
        val navigator = navigatorFor(backStack)

        navigator.closeFrom(Route("not open")) shouldBe false
        navigator.closeFrom(root) shouldBe false
        backStack.size shouldBe 4

        navigator.closeFrom(detail) shouldBe true

        backStack shouldBe listOf<NavRoute>(root)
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
        time += 300.milliseconds
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"))
    }

    @Test
    fun goTo_ignoresASecondPush_untilTheFirstIsDrawn_evenAfterThePushWindow() {
        val backStack = mutableListOf<NavRoute>(root)
        var pushes = 0
        val navigator = BackStackNavigator(backStack, isRegistered = { true }, timeSource = time, onPush = { pushes++ })

        navigator.goTo(detail)
        time += 1_000.milliseconds // a device so slow that the frame takes longer than the window
        navigator.goTo(Route("other"))

        backStack shouldBe listOf<NavRoute>(root, detail)
        pushes shouldBe 1
        navigator.onPushShown()
        time += 300.milliseconds
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"))
        pushes shouldBe 2
    }

    @Test
    fun goTo_ignoresATapQueuedBehindASlowFrame_theWindowStartsWhenTheScreenIsShown() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        time += 1_000.milliseconds // drawing the new screen took longer than the window
        navigator.onPushShown()
        navigator.goTo(Route("other")) // the second row's tap, queued behind the first

        backStack shouldBe listOf<NavRoute>(root, detail)
        time += 299.milliseconds
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail)
        time += 1.milliseconds
        navigator.goTo(Route("other"))
        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"))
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

    private data class Item(val id: Int) : NavRoute

    @Test
    fun goToInPlace_replacesARouteOfTheSameTypeOnTop_andPushesOverAnyOtherType() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goToInPlace(Item(1)) // a list on top: a push, like goTo
        navigator.later()
        navigator.goToInPlace(Item(2)) // another item: it takes the open one's place
        navigator.later()
        navigator.goToInPlace(Item(2)) // the same one again: a double tap

        backStack shouldBe listOf<NavRoute>(root, Item(2))
        navigator.goBack() shouldBe true
        backStack shouldBe listOf<NavRoute>(root)
    }

    @Test
    fun goToInPlace_hasTheSameGuardsAsGoTo() {
        val backStack = mutableListOf<NavRoute>(root, Item(1))
        val navigator = navigatorFor(backStack)

        navigator.goToInPlace(Item(2))
        navigator.goToInPlace(Item(3)) // in the same gesture: ignored
        navigator.later()
        navigator.goToInPlace(unregistered)

        backStack shouldBe listOf<NavRoute>(root, Item(2))
        refused shouldBe listOf<NavRoute>(unregistered)
    }
}