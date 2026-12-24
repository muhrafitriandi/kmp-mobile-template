package com.yandey.kmplate.feature.articles.domain.usecase

import app.cash.turbine.test
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.ArticleFeed
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ArticleUseCasesTest {
    @Test
    fun feed_dropsArticlesWithoutATitle_andCarriesTheEnd() = runTest {
        val kept = anArticle(id = 1, title = "🚀 Starship")
        val repository = FakeArticleRepository(listOf(kept, anArticle(id = 2, title = " \t"), anArticle(id = 3, title = "")))

        ObserveArticleFeedUseCase(repository)().test {
            awaitItem() shouldBe ArticleFeed(listOf(kept), endReached = false)
            repository.endReached.value = true
            awaitItem() shouldBe ArticleFeed(listOf(kept), endReached = true)
        }
    }

    @Test
    fun feed_skipsUpdatesThatChangeNothingVisible() = runTest {
        val repository = FakeArticleRepository(listOf(anArticle(id = 1)))

        ObserveArticleFeedUseCase(repository)().test {
            awaitItem()
            repository.articles.value = listOf(anArticle(id = 1), anArticle(id = 2, title = ""))
            expectNoEvents()
        }
    }

    @Test
    fun refresh_reloadsAlways_orOnlyWhenStale() = runTest {
        val repository = FakeArticleRepository()
        val refresh = RefreshArticlesUseCase(repository)

        refresh()
        refresh(onlyIfStale = true)
        LoadMoreArticlesUseCase(repository)()

        repository.calls shouldBe listOf(FakeArticleRepository.REFRESH, FakeArticleRepository.REFRESH_IF_STALE, FakeArticleRepository.LOAD_NEXT_PAGE)
    }

    @Test
    fun aPage_dropsArticlesWithoutATitle_andKeepsTheNextOffset() = runTest {
        val kept = anArticle(id = 1, title = "Mars rover")
        val repository = FakeArticleRepository(listOf(kept, anArticle(id = 2, title = " "), anArticle(id = 3, title = "Moon base")))
        repository.searchPageSize = 2

        LoadArticlePageUseCase(repository)(offset = 0) shouldBe Result.Success(Page(listOf(kept), nextKey = 2))
        repository.calls shouldBe listOf("${FakeArticleRepository.LOAD_ARTICLE_PAGE} 0")
    }

    @Test
    fun search_asksTheRepositoryForThePageAtTheOffset() = runTest {
        val repository = FakeArticleRepository(listOf(anArticle(id = 1, title = "Mars rover"), anArticle(id = 2, title = "Moon base")))

        val page = SearchArticlesUseCase(repository)("mars", offset = 0)

        page shouldBe Result.Success(Page(listOf(anArticle(id = 1, title = "Mars rover")), nextKey = null))
        repository.calls shouldBe listOf("${FakeArticleRepository.SEARCH_ARTICLES} mars 0")
    }
}