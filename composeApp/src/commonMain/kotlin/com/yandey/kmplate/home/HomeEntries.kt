package com.yandey.kmplate.home

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.route.HomeRoute

/** Placeholder entries until the articles feature replaces them (roadmap Phase 9). A feature exposes the same shape. */
internal fun EntryProviderScope<NavRoute>.homeEntries() {
    entry<HomeRoute.Home> { HomeScreen() }
}