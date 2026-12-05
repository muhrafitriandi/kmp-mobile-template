package com.yandey.kmplate.core.navigation

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BackStackNavigatorTest {
    private data class Route(val id: String) : NavRoute

    private val root = Route("root")
    private val detail = Route("detail")
    private val unregistered = Route("unregistered")

    private val refused = mutableListOf<NavRoute>()

    private fun navigatorFor(backStack: MutableList<NavRoute>) = BackStackNavigator(backStack, isRegistered = { it != unregistered }, onRefused = { refused += it })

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
        navigator.goTo(Route("other"))
        navigator.goTo(detail)

        backStack shouldBe listOf<NavRoute>(root, detail, Route("other"), detail)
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