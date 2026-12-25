package com.yandey.kmplate.feature.articles.data.remote.model.response

import com.yandey.kmplate.core.common.date.DateInput
import com.yandey.kmplate.core.common.date.DateInputFormat
import com.yandey.kmplate.core.network.serialization.DateSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** [publishedAt] is null when the server sends none, or one that can't be read. */
@Serializable
internal data class ArticleDto(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String = "",
    @SerialName("summary") val summary: String = "",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("news_site") val newsSite: String = "",
    @SerialName("url") val url: String = "",
    @Serializable(ArticleDateSerializer::class) @SerialName("published_at") val publishedAt: Instant? = null,
)

/** The API writes ISO 8601 with an offset, e.g. `2026-12-03T10:15:00Z`. */
internal object ArticleDateSerializer : DateSerializer(DateInput(DateInputFormat.Iso))