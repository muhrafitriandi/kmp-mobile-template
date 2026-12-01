package com.yandey.kmplate

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.route.HomeRoute
import com.yandey.kmplate.home.homeEntries

/** Root of the shared UI: decides the theme, the start route and which screens exist. `AppTheme` replaces `MaterialTheme` in Phase 8. */
@Composable
fun App() {
    MaterialTheme {
        NavigationHost(startRoute = HomeRoute.Home) {
            // One line per feature, e.g. articlesEntries(navigator = it).
            homeEntries()
        }
    }
}