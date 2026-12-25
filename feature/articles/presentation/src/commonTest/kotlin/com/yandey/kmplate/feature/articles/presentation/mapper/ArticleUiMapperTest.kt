package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Instant

class ArticleUiMapperTest {
    private val lateEveningUtc = Instant.parse("2026-12-03T23:30:00Z")

    @Test
    fun thePublishDate_isTheReadersCalendarDay() {
        anArticle(publishedAt = lateEveningUtc).toUiModel(TimeZone.UTC, "en-US").publishedLabel shouldBe "Dec 3, 2026"
        anArticle(publishedAt = lateEveningUtc).toUiModel(TimeZone.of("Asia/Jakarta"), "en-US").publishedLabel shouldBe "Dec 4, 2026"
    }

    @Test
    fun thePublishDate_isWrittenInTheReadersLanguage() {
        anArticle(publishedAt = lateEveningUtc).toUiModel(TimeZone.UTC, "id-ID").publishedLabel shouldBe "3 Des 2026"
    }

    @Test
    fun anUnknownPublishDate_hasNoLabel() {
        anArticle(publishedAt = null).toUiModel(TimeZone.UTC, "en-US").publishedLabel shouldBe null
    }

    @Test
    fun everyOtherField_isCarriedOver() {
        val article = anArticle(id = 3, title = "🚀 Launch", imageUrl = "https://example.com/3.jpg")

        val ui = article.toUiModel(TimeZone.UTC)

        listOf(ui.id, ui.title, ui.summary, ui.imageUrl, ui.siteName, ui.url) shouldBe
            listOf(article.id, article.title, article.summary, article.imageUrl, article.siteName, article.url)
    }
}