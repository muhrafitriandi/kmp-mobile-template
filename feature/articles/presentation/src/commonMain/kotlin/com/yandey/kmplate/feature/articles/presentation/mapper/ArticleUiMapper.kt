package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.toLocalDateTime

// shortcut: English month names ("3 Dec 2026"); use a platform date formatter when the app gets a second language.
private val PublishedFormat = LocalDate.Format {
    day(Padding.NONE)
    chars(" ")
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    chars(" ")
    year()
}

/** The publish date in [timeZone] (the device's by default), so "today" matches the reader's calendar. */
internal fun Article.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()) = ArticleUiModel(
    id = id,
    title = title,
    summary = summary,
    imageUrl = imageUrl,
    siteName = siteName,
    publishedLabel = PublishedFormat.format(publishedAt.toLocalDateTime(timeZone).date),
    url = url,
)