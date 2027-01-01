package com.yandey.kmplate.core.navigation

import kotlinx.coroutines.flow.Flow

/** What screens use to move around. Only the back-stack owner in [NavigationHost] implements it (kmp-navigation). */
interface Navigator {
    /** Ignored when [route] has no entry, is already on top, or comes right after another push (a second tap in the same gesture). */
    fun goTo(route: NavRoute)

    /**
     * Like [goTo], but when the route on top is of the same type as [route], [route] takes its place instead of going on
     * top: another article picked in a list + detail layout ([ListDetail]) replaces the open one, so Back closes the
     * detail instead of stepping through every article seen. With another type on top it is [goTo].
     */
    fun goToInPlace(route: NavRoute)

    /** `false` at the root: nothing is popped and the platform handles back. */
    fun goBack(): Boolean

    /**
     * Like [goBack], and hands [result] to the screen under this one, which reads it with [ObserveResults]. At the root
     * nothing is popped and the result is dropped.
     */
    fun <T> goBack(key: ResultKey<T>, result: T): Boolean

    /**
     * Closes [route] and every screen on top of it: the end of a flow of several screens, with its first route. `false`
     * when [route] isn't open or is the root; nothing is closed then.
     */
    fun closeFrom(route: NavRoute): Boolean

    /**
     * The results for [key] sent back to the screen that collects this, each delivered once. One waits in saved state
     * until it is read; [replaceAll] and a deep link drop the ones nobody read. Screens use [ObserveResults].
     */
    fun <T> results(key: ResultKey<T>): Flow<T>

    /** Clears the back stack and shows [route], e.g. after sign-in. Ignored when [route] has no entry. */
    fun replaceAll(route: NavRoute)
}