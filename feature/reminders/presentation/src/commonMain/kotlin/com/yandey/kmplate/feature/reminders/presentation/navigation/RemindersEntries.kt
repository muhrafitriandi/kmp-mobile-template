package com.yandey.kmplate.feature.reminders.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.RemindersRoute
import com.yandey.kmplate.feature.reminders.presentation.home.RemindersHomeEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.remindersEntries(navigator: Navigator) {
    entry<RemindersRoute.Home> { RemindersHomeEntry(navigator) }
}