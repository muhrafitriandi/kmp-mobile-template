package com.yandey.kmplate.core.navigation

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The only class that changes the back stack (kmp-navigation). Never empties it (an empty back stack renders nothing) and never
 * pushes a route without an entry, so a missing feature wiring leaves the user where they are instead of on a blank screen.
 * Such a route goes to [onRefused] (the app logs it); a route already on top is a double tap, not an error, and is ignored.
 *
 * A [goTo] within [pushWindow] of the previous push is ignored too, and so is one before the previous push has finished
 * entering ([onPushShown], called by [NavigationHost] when the screen's enter transition ends): until then the screen
 * underneath is still drawn, fading out, and takes taps. So two different rows tapped at once open one screen, not two,
 * however slow the device. [goBack] and [replaceAll] are never throttled. [timeSource] is monotonic, so tests can
 * control it.
 */
internal class BackStackNavigator(
    private val backStack: MutableList<NavRoute>,
    private val isRegistered: (NavRoute) -> Boolean,
    private val onRefused: (NavRoute) -> Unit = {},
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val pushWindow: Duration = DEFAULT_PUSH_WINDOW,
) : Navigator {
    private var lastPush: TimeMark? = null

    /** The last pushed route until its screen has finished entering ([onPushShown]); another [goTo] meanwhile is ignored. */
    var awaitedPush: NavRoute? = null
        private set

    override fun goTo(route: NavRoute) {
        if (!isRegistered(route)) return onRefused(route)
        val isDoubleTap = backStack.lastOrNull() == route || awaitedPush != null || lastPush?.let { it.elapsedNow() < pushWindow } == true
        if (isDoubleTap) return
        backStack.add(route)
        lastPush = timeSource.markNow()
        awaitedPush = route
    }

    /** The screen of [awaitedPush] has finished entering: from now on only [pushWindow] holds back the next [goTo]. */
    fun onPushShown() {
        awaitedPush = null
    }

    override fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        // Popped before it finished entering: it never will, so it must not hold back the next push.
        if (backStack.removeAt(backStack.lastIndex) == awaitedPush) awaitedPush = null
        return true
    }

    /**
     * A deep link's back stack: [routes] without an entry are refused (and dropped); if none is left, nothing changes. Like
     * [replaceAll], the stack is never empty, not even for one frame.
     */
    fun replaceStack(routes: List<NavRoute>) {
        val accepted = routes.filter { route -> isRegistered(route).also { if (!it) onRefused(route) } }
        if (accepted.isEmpty()) return
        awaitedPush = null
        val old = backStack.size
        backStack.addAll(accepted)
        repeat(old) { backStack.removeAt(0) }
    }

    override fun replaceAll(route: NavRoute) {
        if (!isRegistered(route)) return onRefused(route)
        awaitedPush = null
        // Add first, then trim: the stack is never empty, not even for one frame.
        backStack.add(route)
        while (backStack.size > 1) backStack.removeAt(0)
    }

    companion object {
        /** Longer than two taps in one gesture, shorter than a deliberate second tap after the screen opened. */
        val DEFAULT_PUSH_WINDOW = 300.milliseconds
    }
}