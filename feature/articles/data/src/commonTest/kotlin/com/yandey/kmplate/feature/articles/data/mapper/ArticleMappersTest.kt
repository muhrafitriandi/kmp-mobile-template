package com.yandey.kmplate.feature.articles.data.mapper

import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Instant

class ArticleMappersTest {
    private val dto = ArticleDto(
        id = 7,
        title = "  Starship 🚀 ",
        summary = " Flight 12\n",
        imageUrl = " ",
        newsSite = "SpaceNews",
        url = "https://example.com/7",
        publishedAt = "2026-12-03T10:15:00+02:00",
    )

    @Test
    fun dto_toEntity_toDomain_keepsEveryField() {
        val article = dto.toStored(position = 3).toDomain()

        article.title shouldBe "Starship 🚀"
        article.summary shouldBe "Flight 12"
        article.imageUrl.shouldBeNull() // blank URL: no image instead of a broken one
        article.siteName shouldBe "SpaceNews"
        article.publishedAt shouldBe Instant.parse("2026-12-03T08:15:00Z")
        dto.toStored(position = 3).position shouldBe 3
    }

    @Test
    fun anUnreadableDate_sortsAsTheEpoch_insteadOfFailingThePage() {
        dto.copy(publishedAt = "yesterday").toStored(0).publishedAtMillis shouldBe 0
    }

    @Test
    fun nextOffset_continuesAfterThePage_andStopsAtTheEnd() {
        val page = ArticlePageResponse(next = "https://x/?offset=40", results = List(20) { dto.copy(id = it.toLong()) })

        page.nextOffset(offset = 20) shouldBe 40
        page.toStoredPage(offset = 20).map { it.position } shouldBe (20 until 40).toList()
        page.copy(next = null).nextOffset(20).shouldBeNull()
        // A "next" link with no items would page forever.
        page.copy(results = emptyList()).nextOffset(20).shouldBeNull()
    }
}