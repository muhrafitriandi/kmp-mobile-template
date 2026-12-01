package com.yandey.kmplate.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackStackNavigatorTest {
    private data class Route(val id: String) : NavRoute

    private val root = Route("root")
    private val detail = Route("detail")
    private val unregistered = Route("unregistered")

    private fun navigatorFor(backStack: MutableList<NavRoute>) = BackStackNavigator(backStack, isRegistered = { it != unregistered })

    @Test
    fun goTo_pushesANewRoute_butIgnoresTheRouteAlreadyOnTop() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.goTo(detail) // double tap
        navigator.goTo(Route("detail")) // equal route from another click handler

        assertEquals(listOf<NavRoute>(root, detail), backStack)
    }

    @Test
    fun goTo_allowsTheSameRouteAgain_whenItIsNotOnTop() {
        val backStack = mutableListOf<NavRoute>(root)
        val navigator = navigatorFor(backStack)

        navigator.goTo(detail)
        navigator.goTo(Route("other"))
        navigator.goTo(detail)

        assertEquals(listOf<NavRoute>(root, detail, Route("other"), detail), backStack)
    }

    @Test
    fun goTo_refusesARouteWithoutAnEntry_andKeepsTheUserWhereTheyAre() {
        val backStack = mutableListOf<NavRoute>(root, detail)

        navigatorFor(backStack).goTo(unregistered)

        assertEquals(listOf<NavRoute>(root, detail), backStack)
    }

    @Test
    fun goBack_popsOneRoute_andReturnsFalseAtTheRootWithoutEmptyingTheStack() {
        val backStack = mutableListOf<NavRoute>(root, detail)
        val navigator = navigatorFor(backStack)

        assertTrue(navigator.goBack())
        assertFalse(navigator.goBack())
        assertFalse(navigator.goBack())

        assertEquals(listOf<NavRoute>(root), backStack)
    }

    @Test
    fun replaceAll_leavesOnlyTheNewRoute_evenWhenItWasAlreadyInTheStack() {
        val backStack = mutableListOf<NavRoute>(root, detail, Route("other"))

        navigatorFor(backStack).replaceAll(root)

        assertEquals(listOf<NavRoute>(root), backStack)
    }

    @Test
    fun replaceAll_refusesARouteWithoutAnEntry_andKeepsTheWholeStack() {
        val backStack = mutableListOf<NavRoute>(root, detail)

        navigatorFor(backStack).replaceAll(unregistered)

        assertEquals(listOf<NavRoute>(root, detail), backStack)
    }
}