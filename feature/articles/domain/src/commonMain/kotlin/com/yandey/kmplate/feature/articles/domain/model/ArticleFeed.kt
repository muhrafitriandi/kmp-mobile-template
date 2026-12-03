package com.yandey.kmplate.feature.articles.domain.model

/** The articles to list, and whether the server has no more after them. */
data class ArticleFeed(
    val articles: List<Article>,
    val endReached: Boolean,
)