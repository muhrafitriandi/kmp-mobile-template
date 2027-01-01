package com.yandey.kmplate.core.navigation

import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The only class that changes the back stack (kmp-navigation). Never empties it (an empty back stack renders nothing) and never
 * pushes a route without an entry, so a missing feature wiring leaves the user where they are instead of on a blank screen.
 * Such a route goes to [onRefused] (the app logs it); a route already on top is a double tap, not an error, and is ignored.
 *
 * A [goTo] before the previous push has been drawn ([onPushShown], called by [NavigationHost] on the next frame) is ignored
 * too, and so is one within [pushWindow] after it was drawn: two different rows tapped at once open one screen, not two.
 * The window starts when the screen is shown, not when it was pushed, because taps reach [goTo] through each screen's
 * effects one after the other: on a device so slow that drawing the new screen takes longer than [pushWindow], the second
 * tap would otherwise arrive after both guards expired. [goToInPlace] has the same guards. [goBack] and [replaceAll] are never throttled. [timeSource] is
 * monotonic, so tests can control it. Results sent back with [goBack] wait in [results] until the screen under reads them.
 */
internal class BackStackNavigator(
    private val backStack: MutableList<NavRoute>,
    private val isRegistered: (NavRoute) -> Boolean,
    private val onRefused: (NavRoute) -> Unit = {},
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val pushWindow: Duration = DEFAULT_PUSH_WINDOW,
    /** Called after each push; the host calls [onPushShown] once the next frame has been drawn. */
    private val onPush: () -> Unit = {},
    private val results: PendingResults = PendingResults(),
) : Navigator {
    private var lastPush: TimeMark? = null
    private var pushAwaitsFrame = false

    override fun goTo(route: NavRoute) = push(route, inPlace = false)

    override fun goToInPlace(route: NavRoute) = push(route, inPlace = true)

    private fun push(route: NavRoute, inPlace: Boolean) {
        if (!isRegistered(route)) return onRefused(route)
        val isDoubleTap = backStack.lastOrNull() == route || pushAwaitsFrame || lastPush?.let { it.elapsedNow() < pushWindow } == true
        if (isDoubleTap) return
        val replacesTop = inPlace && backStack.last()::class == route::class
        // Add first, then remove: the stack is never empty, not even for one frame.
        backStack.add(route)
        if (replacesTop) backStack.removeAt(backStack.lastIndex - 1)
        lastPush = timeSource.markNow()
        pushAwaitsFrame = true
        onPush()
    }

    /** The previous push has been drawn: from now on only [pushWindow], counted from now, holds back the next [goTo]. */
    fun onPushShown() {
        pushAwaitsFrame = false
        lastPush = timeSource.markNow()
    }

    override fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    override fun <T> goBack(key: ResultKey<T>, result: T): Boolean {
        if (backStack.size <= 1) return false
        results.put(key, result)
        return goBack()
    }

    override fun closeFrom(route: NavRoute): Boolean {
        val first = backStack.lastIndexOf(route)
        if (first <= 0) return false
        while (backStack.size > first) backStack.removeAt(backStack.lastIndex)
        return true
    }

    override fun <T> results(key: ResultKey<T>): Flow<T> = results.of(key)

    /**
     * A deep link's back stack: [routes] without an entry are refused (and dropped); if none is left, nothing changes. Like
     * [replaceAll], the stack is never empty, not even for one frame.
     */
    fun replaceStack(routes: List<NavRoute>) {
        val accepted = routes.filter { route -> isRegistered(route).also { if (!it) onRefused(route) } }
        if (accepted.isEmpty()) return
        results.clear()
        val old = backStack.size
        backStack.addAll(accepted)
        repeat(old) { backStack.removeAt(0) }
    }

    override fun replaceAll(route: NavRoute) {
        if (!isRegistered(route)) return onRefused(route)
        results.clear()
        // Add first, then trim: the stack is never empty, not even for one frame.
        backStack.add(route)
        while (backStack.size > 1) backStack.removeAt(0)
    }

    companion object {
        /** Longer than two taps in one gesture, shorter than a deliberate tap on the screen that just opened. */
        val DEFAULT_PUSH_WINDOW = 300.milliseconds
    }
}