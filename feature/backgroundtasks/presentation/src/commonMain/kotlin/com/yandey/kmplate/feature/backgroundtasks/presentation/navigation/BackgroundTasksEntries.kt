package com.yandey.kmplate.feature.backgroundtasks.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.feature.backgroundtasks.presentation.home.BackgroundTasksHomeEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.backgroundTasksEntries(navigator: Navigator) {
    entry<BackgroundTasksRoute.Home> { BackgroundTasksHomeEntry(navigator) }
}