package com.yandey.kmplate.feature.articles.domain.model

import kotlin.time.Instant

/** A news article as the app knows it, wherever it came from. [publishedAt] is null when the publisher's date is missing or unreadable. */
data class Article(
    val id: Long,
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val siteName: String,
    val url: String,
    val publishedAt: Instant?,
)