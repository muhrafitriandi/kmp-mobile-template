package com.yandey.kmplate.feature.articles.testing

import com.yandey.kmplate.feature.articles.domain.model.Article
import kotlin.time.Instant

/** An article with readable defaults; override only what a test is about. */
fun anArticle(
    id: Long = 1,
    title: String = "Article $id",
    summary: String = "Summary of article $id",
    imageUrl: String? = null,
    siteName: String = "NASA",
    url: String = "https://example.com/articles/$id",
    publishedAt: Instant? = Instant.fromEpochSeconds(FIRST_PUBLISHED_EPOCH_SECONDS + id),
) = Article(id, title, summary, imageUrl, siteName, url, publishedAt)

/** 2023-11-14: articles get one second apart, so their order is stable. */
private const val FIRST_PUBLISHED_EPOCH_SECONDS = 1_700_000_000L