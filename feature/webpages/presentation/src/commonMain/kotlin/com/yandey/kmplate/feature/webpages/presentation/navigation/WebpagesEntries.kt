package com.yandey.kmplate.feature.webpages.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.WebpagesRoute
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackEntry
import com.yandey.kmplate.feature.webpages.presentation.home.WebpagesHomeEntry
import com.yandey.kmplate.feature.webpages.presentation.site.SiteEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.webpagesEntries(navigator: Navigator) {
    entry<WebpagesRoute.Home> { WebpagesHomeEntry(navigator) }
    entry<WebpagesRoute.Site> { SiteEntry(navigator) }
    entry<WebpagesRoute.Feedback> { FeedbackEntry(navigator) }
}