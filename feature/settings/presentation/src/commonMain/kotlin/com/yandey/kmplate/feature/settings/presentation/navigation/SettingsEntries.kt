package com.yandey.kmplate.feature.settings.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.feature.settings.presentation.home.SettingsHomeEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.settingsEntries(navigator: Navigator) {
    entry<SettingsRoute.Home> { SettingsHomeEntry(navigator) }
}
// Phase 33 verification: a one-feature change (do not merge).