package com.yandey.kmplate.feature.articles.data.remote.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** [publishedAt] is ISO-8601 with an offset, e.g. `2026-12-03T10:15:00Z`. */
@Serializable
internal data class ArticleDto(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String = "",
    @SerialName("summary") val summary: String = "",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("news_site") val newsSite: String = "",
    @SerialName("url") val url: String = "",
    @SerialName("published_at") val publishedAt: String,
)