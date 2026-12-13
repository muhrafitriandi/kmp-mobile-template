package com.yandey.kmplate.core.navigation

/** What screens use to move around. Only the back-stack owner in [NavigationHost] implements it (kmp-navigation). */
public interface Navigator {
    /** Ignored when [route] has no entry, is already on top, or comes right after another push (a second tap in the same gesture). */
    public fun goTo(route: NavRoute)

    /** `false` at the root: nothing is popped and the platform handles back. */
    public fun goBack(): Boolean

    /** Clears the back stack and shows [route], e.g. after sign-in. Ignored when [route] has no entry. */
    public fun replaceAll(route: NavRoute)
}