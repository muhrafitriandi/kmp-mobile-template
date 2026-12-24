package com.yandey.kmplate.feature.publishers.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.PublishersRoute
import com.yandey.kmplate.feature.publishers.presentation.home.PublishersHomeEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
@Suppress("UnusedParameter") // the first screen does not navigate yet: new-screen.sh adds screens that do
fun EntryProviderScope<NavRoute>.publishersEntries(navigator: Navigator) {
    entry<PublishersRoute.Home> { PublishersHomeEntry() }
}