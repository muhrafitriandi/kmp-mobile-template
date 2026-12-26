package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Instant

class ArticleUiMapperTest {
    private val lateEveningUtc = Instant.parse("2026-12-03T23:30:00Z")

    @Test
    fun thePublishDate_isTheReadersCalendarDay() {
        anArticle(publishedAt = lateEveningUtc).toUiModel(TimeZone.UTC).publishedOn shouldBe LocalDate(2026, 12, 3)
        anArticle(publishedAt = lateEveningUtc).toUiModel(TimeZone.of("Asia/Jakarta")).publishedOn shouldBe LocalDate(2026, 12, 4)
    }

    @Test
    fun anUnknownPublishDate_staysUnknown() {
        anArticle(publishedAt = null).toUiModel(TimeZone.UTC).publishedOn shouldBe null
    }

    @Test
    fun everyOtherField_isCarriedOver() {
        val article = anArticle(id = 3, title = "🚀 Launch", imageUrl = "https://example.com/3.jpg")

        val ui = article.toUiModel(TimeZone.UTC)

        listOf(ui.id, ui.title, ui.summary, ui.imageUrl, ui.siteName, ui.url) shouldBe
            listOf(article.id, article.title, article.summary, article.imageUrl, article.siteName, article.url)
    }
}