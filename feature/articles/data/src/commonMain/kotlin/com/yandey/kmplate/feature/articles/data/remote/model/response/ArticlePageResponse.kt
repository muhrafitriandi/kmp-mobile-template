package com.yandey.kmplate.feature.articles.data.remote.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of `GET v4/articles/`; [next] is the next page's URL, null on the last page. */
@Serializable
internal data class ArticlePageResponse(
    @SerialName("next") val next: String? = null,
    @SerialName("results") val results: List<ArticleDto> = emptyList(),
)