package com.yandey.kmplate.feature.articles.presentation.model

import androidx.compose.runtime.Immutable

/** An article as the screens show it: everything already formatted. [publishedLabel] is null when the date isn't known. */
@Immutable
internal data class ArticleUiModel(
    val id: Long,
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val siteName: String,
    val publishedLabel: String?,
    val url: String,
)