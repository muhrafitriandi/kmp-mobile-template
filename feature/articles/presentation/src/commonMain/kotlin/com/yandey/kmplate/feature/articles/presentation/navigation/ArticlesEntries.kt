package com.yandey.kmplate.feature.articles.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.ListDetail
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.feature.articles.presentation.detail.ArticleDetailEntry
import com.yandey.kmplate.feature.articles.presentation.detail.NoArticleSelected
import com.yandey.kmplate.feature.articles.presentation.list.ArticleListEntry
import com.yandey.kmplate.feature.articles.presentation.online.OnlineArticlesEntry

/**
 * The feature's screens; `App()` calls this once inside its `NavigationHost`. On a wide window a list and the open
 * article are side by side ([ListDetail]); on a phone the article covers the list.
 */
fun EntryProviderScope<NavRoute>.articlesEntries(navigator: Navigator) {
    entry<ArticlesRoute.List>(metadata = ListDetail.list { NoArticleSelected() }) { ArticleListEntry(navigator) }
    entry<ArticlesRoute.OnlineList>(metadata = ListDetail.list { NoArticleSelected() }) { OnlineArticlesEntry(navigator) }
    entry<ArticlesRoute.Detail>(metadata = ListDetail.detail()) { route -> ArticleDetailEntry(route, navigator) }
}