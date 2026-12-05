package com.yandey.kmplate.core.navigation

/**
 * The only class that changes the back stack (kmp-navigation). Never empties it (an empty back stack renders nothing) and never
 * pushes a route without an entry, so a missing feature wiring leaves the user where they are instead of on a blank screen.
 * Such a route goes to [onRefused] (the app logs it); a route already on top is a double tap, not an error, and is ignored.
 */
internal class BackStackNavigator(
    private val backStack: MutableList<NavRoute>,
    private val isRegistered: (NavRoute) -> Boolean,
    private val onRefused: (NavRoute) -> Unit = {},
) : Navigator {
    override fun goTo(route: NavRoute) {
        if (!isRegistered(route)) return onRefused(route)
        if (backStack.lastOrNull() == route) return
        backStack.add(route)
    }

    override fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    /**
     * A deep link's back stack: [routes] without an entry are refused (and dropped); if none is left, nothing changes. Like
     * [replaceAll], the stack is never empty, not even for one frame.
     */
    fun replaceStack(routes: List<NavRoute>) {
        val accepted = routes.filter { route -> isRegistered(route).also { if (!it) onRefused(route) } }
        if (accepted.isEmpty()) return
        val old = backStack.size
        backStack.addAll(accepted)
        repeat(old) { backStack.removeAt(0) }
    }

    override fun replaceAll(route: NavRoute) {
        if (!isRegistered(route)) return onRefused(route)
        // Add first, then trim: the stack is never empty, not even for one frame.
        backStack.add(route)
        while (backStack.size > 1) backStack.removeAt(0)
    }
}