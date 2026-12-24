package com.yandey.kmplate.feature.articles.data.mapper

import com.yandey.kmplate.core.common.paging.PageState
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.feature.articles.data.local.ArticleContent
import com.yandey.kmplate.feature.articles.data.local.StoredArticle
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import com.yandey.kmplate.feature.articles.domain.model.Article
import kotlin.time.Instant

/**
 * [position] is the article's place in the server's order across all pages, null for one fetched on its own (not listed).
 * An unreadable date sorts as the epoch. The store that writes it stamps `storedAtMillis`.
 */
internal fun ArticleDto.toStored(position: Int?) = StoredArticle(
    id = id,
    content = ArticleContent(
        title = title.trim(),
        summary = summary.trim(),
        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
        siteName = newsSite,
        url = url,
    ),
    publishedAtMillis = Instant.parseOrNull(publishedAt)?.toEpochMilliseconds() ?: 0,
    position = position,
    storedAtMillis = 0,
)

/** The page as stored articles, numbered from the page's [offset]. */
internal fun ArticlePageResponse.toStoredPage(offset: Int) = results.mapIndexed { index, dto -> dto.toStored(offset + index) }

/** Where the page after the one at [offset] starts; null on the last page (or an empty one, so paging can't loop). */
internal fun ArticlePageResponse.nextOffset(offset: Int): Int? = if (next == null || results.isEmpty()) null else offset + results.size

internal fun ArticlePageStateEntity.toPageState() = PageState(nextKey = nextOffset, refreshedAt = Instant.fromEpochMilliseconds(refreshedAtMillis))

internal fun PageState<Int>.toEntity() = ArticlePageStateEntity(nextOffset = nextKey, refreshedAtMillis = refreshedAt.toEpochMilliseconds())

/** A search result, which isn't stored: through [StoredArticle], so it reads exactly like a cached article. */
internal fun ArticleDto.toDomain() = toStored(position = null).toDomain()

internal fun StoredArticle.toDomain() = Article(
    id = id,
    title = content.title,
    summary = content.summary,
    imageUrl = content.imageUrl,
    siteName = content.siteName,
    url = content.url,
    publishedAt = Instant.fromEpochMilliseconds(publishedAtMillis),
)