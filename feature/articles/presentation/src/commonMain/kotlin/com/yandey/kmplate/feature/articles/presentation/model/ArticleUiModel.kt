package com.yandey.kmplate.feature.articles.presentation.model

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate

/** An article as the screens show it. [publishedOn] is the reader's calendar day, null when it isn't known. */
@Immutable
internal data class ArticleUiModel(
    val id: Long,
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val siteName: String,
    val publishedOn: LocalDate?,
    val url: String,
)