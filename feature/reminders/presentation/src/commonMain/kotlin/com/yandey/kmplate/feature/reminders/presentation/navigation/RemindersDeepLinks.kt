package com.yandey.kmplate.feature.reminders.presentation.navigation

import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.route.RemindersRoute

/** `<scheme>://reminders`, what a tapped reminder opens, with the start screen under it. */
fun remindersDeepLinks(startRoute: NavRoute): DeepLinkParser = DeepLinkParser { link ->
    if (link.host == HOST &&
        link.path.isEmpty()
    ) {
        listOf(startRoute, RemindersRoute.Home)
    } else {
        null
    }
}

private const val HOST = "reminders"

/** Opened by this app only, so any environment's build can use it. */
internal const val REMINDERS_LINK = "kmplate://$HOST"