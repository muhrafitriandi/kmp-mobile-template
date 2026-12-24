package com.yandey.kmplate.feature.articles.data.local

import kotlinx.serialization.Serializable

/** An article as the data layer keeps it. [ArticleLocalDataSource] stores its [content] encrypted. */
internal data class StoredArticle(
    val id: Long,
    val content: ArticleContent,
    val publishedAtMillis: Long,
    val position: Int?,
    val storedAtMillis: Long,
)

/** What an article says: everything in here is encrypted on the device. */
@Serializable
internal data class ArticleContent(
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val siteName: String,
    val url: String,
)