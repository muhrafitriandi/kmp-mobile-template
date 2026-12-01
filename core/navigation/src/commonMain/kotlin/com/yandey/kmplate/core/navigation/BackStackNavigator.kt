package com.yandey.kmplate.core.navigation

/**
 * The only class that changes the back stack (kmp-navigation). Never empties it (an empty back stack renders nothing) and never
 * pushes a route without an entry, so a missing feature wiring leaves the user where they are instead of on a blank screen.
 */
internal class BackStackNavigator(
    private val backStack: MutableList<NavRoute>,
    private val isRegistered: (NavRoute) -> Boolean,
) : Navigator {
    override fun goTo(route: NavRoute) {
        // shortcut: refused routes are not logged yet; log them with Kermit once core:observability exists (Phase 4).
        if (!isRegistered(route) || backStack.lastOrNull() == route) return
        backStack.add(route)
    }

    override fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    override fun replaceAll(route: NavRoute) {
        if (!isRegistered(route)) return
        // Add first, then trim: the stack is never empty, not even for one frame.
        backStack.add(route)
        while (backStack.size > 1) backStack.removeAt(0)
    }
}