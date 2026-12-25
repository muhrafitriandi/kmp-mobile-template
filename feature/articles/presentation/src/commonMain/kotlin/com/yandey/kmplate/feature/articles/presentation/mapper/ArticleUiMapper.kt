package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.format.currentLocaleTag
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The publish date in [timeZone] (the device's by default), so "today" matches the reader's calendar,
 * written in [localeTag]'s medium date style ("Dec 3, 2026", "3 Des 2026").
 */
internal fun Article.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault(), localeTag: String = currentLocaleTag()) = ArticleUiModel(
    id = id,
    title = title,
    summary = summary,
    imageUrl = imageUrl,
    siteName = siteName,
    publishedLabel = publishedAt?.let { LocaleFormat.date(it.toLocalDateTime(timeZone).date, localeTag = localeTag) },
    url = url,
)