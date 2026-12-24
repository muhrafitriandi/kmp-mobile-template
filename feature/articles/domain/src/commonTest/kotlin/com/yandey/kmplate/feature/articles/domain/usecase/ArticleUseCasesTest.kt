package com.yandey.kmplate.feature.articles.domain.usecase

import app.cash.turbine.test
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.PagedData
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ArticleUseCasesTest {
    @Test
    fun feed_dropsArticlesWithoutATitle_andCarriesTheEnd() = runTest {
        val kept = anArticle(id = 1, title = "🚀 Starship")
        val repository = FakeArticleRepository(listOf(kept, anArticle(id = 2, title = " \t"), anArticle(id = 3, title = "")))

        GetArticlesUseCase(repository)().data.test {
            awaitItem() shouldBe PagedData(listOf(kept), endReached = false)
            repository.endReached.value = true
            awaitItem() shouldBe PagedData(listOf(kept), endReached = true)
        }
    }

    @Test
    fun feed_skipsUpdatesThatChangeNothingVisible() = runTest {
        val repository = FakeArticleRepository(listOf(anArticle(id = 1)))

        GetArticlesUseCase(repository)().data.test {
            awaitItem()
            repository.articles.value = listOf(anArticle(id = 1), anArticle(id = 2, title = ""))
            expectNoEvents()
        }
    }

    @Test
    fun theOnlineList_dropsArticlesWithoutATitle_andTouchesNoCache() = runTest {
        val repository = FakeArticleRepository().apply { server += listOf(anArticle(id = 1), anArticle(id = 2, title = " ")) }
        val articles = GetOnlineArticlesUseCase(repository)()

        articles.refresh()

        articles.data.first().items.map { it.id } shouldBe listOf(1L)
        repository.calls shouldBe listOf("${FakeArticleRepository.LOAD_ONLINE_PAGE} 0")
    }

    @Test
    fun refresh_andLoadMore_reachTheRepositorysPager() = runTest {
        val repository = FakeArticleRepository()
        val articles = GetArticlesUseCase(repository)()

        articles.refresh()
        articles.refreshIfStale()
        articles.loadNextPage()

        repository.calls shouldBe listOf(FakeArticleRepository.REFRESH, FakeArticleRepository.REFRESH_IF_STALE, FakeArticleRepository.LOAD_NEXT_PAGE)
    }

    @Test
    fun search_asksTheRepositoryForThePageAtTheOffset() = runTest {
        val repository = FakeArticleRepository(listOf(anArticle(id = 1, title = "Mars rover"), anArticle(id = 2, title = "Moon base")))

        val page = SearchArticlesUseCase(repository)("mars", offset = 0)

        page shouldBe Result.Success(Page(listOf(anArticle(id = 1, title = "Mars rover")), nextKey = null))
        repository.calls shouldBe listOf("${FakeArticleRepository.SEARCH_ARTICLES} mars 0")
    }
}