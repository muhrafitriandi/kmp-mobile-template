package com.yandey.kmplate.feature.articles.presentation.navigation

import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.route.ArticlesRoute

/**
 * `<scheme>://articles` opens the list; `<scheme>://articles/{id}` opens that article with the list under it, so back
 * stays in the app. Anything else under `articles` (a bad id, extra segments) is not ours: the app shows its start route.
 */
val articlesDeepLinks = DeepLinkParser { link ->
    if (link.host != ARTICLES_HOST) return@DeepLinkParser null
    when (link.path.size) {
        0 -> listOf(ArticlesRoute.List)
        1 -> link.path.single().toLongOrNull()?.takeIf { it > 0 }?.let { listOf(ArticlesRoute.List, ArticlesRoute.Detail(articleId = it)) }
        else -> null
    }
}

private const val ARTICLES_HOST = "articles"