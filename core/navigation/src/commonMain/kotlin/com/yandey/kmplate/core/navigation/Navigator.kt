package com.yandey.kmplate.core.navigation

/** What screens use to move around. Only the back-stack owner in [NavigationHost] implements it (kmp-navigation). */
interface Navigator {
    /** Ignored when [route] has no entry or is already on top. */
    fun goTo(route: NavRoute)

    /** `false` at the root: nothing is popped and the platform handles back. */
    fun goBack(): Boolean

    /** Clears the back stack and shows [route], e.g. after sign-in. Ignored when [route] has no entry. */
    fun replaceAll(route: NavRoute)
}