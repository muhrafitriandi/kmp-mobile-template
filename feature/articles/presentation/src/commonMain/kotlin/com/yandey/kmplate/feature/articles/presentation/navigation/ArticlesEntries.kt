package com.yandey.kmplate.feature.articles.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.feature.articles.presentation.detail.ArticleDetailEntry
import com.yandey.kmplate.feature.articles.presentation.list.ArticleListEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.articlesEntries(navigator: Navigator) {
    entry<ArticlesRoute.List> { ArticleListEntry(navigator) }
    entry<ArticlesRoute.Detail> { route -> ArticleDetailEntry(route, navigator) }
}