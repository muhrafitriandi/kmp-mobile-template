package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** The publish date is the day in [timeZone] (the device's by default), so "today" matches the reader's calendar. */
internal fun Article.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()) = ArticleUiModel(
    id = id,
    title = title,
    summary = summary,
    imageUrl = imageUrl,
    siteName = siteName,
    publishedOn = publishedAt?.toLocalDateTime(timeZone)?.date,
    url = url,
)