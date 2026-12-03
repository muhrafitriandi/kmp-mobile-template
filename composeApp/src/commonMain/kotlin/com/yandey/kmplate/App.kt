package com.yandey.kmplate

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesEntries

/**
 * Root of the shared UI: decides the theme, the start route and which screens exist. The theme follows the system until
 * a settings store passes the user's ThemeMode in (kmp-compose-components §AppTheme).
 */
@Composable
fun App() {
    AppTheme {
        NavigationHost(startRoute = ArticlesRoute.List) {
            // One line per feature.
            articlesEntries(navigator = it)
        }
    }
}