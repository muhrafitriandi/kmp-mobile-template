package com.yandey.kmplate.feature.privatenote.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.PrivateNoteRoute
import com.yandey.kmplate.feature.privatenote.presentation.home.PrivateNoteHomeEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.privateNoteEntries(navigator: Navigator) {
    entry<PrivateNoteRoute.Home> { PrivateNoteHomeEntry(navigator) }
}