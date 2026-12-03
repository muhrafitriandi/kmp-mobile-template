package com.yandey.kmplate.feature.articles.presentation.detail

import app.cash.turbine.test
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleDetailViewModelTest {
    private val repository = FakeArticleRepository(listOf(anArticle(id = 7, title = "Starship")))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(id: Long) = ArticleDetailViewModel(id, ObserveArticleUseCase(repository))

    @Test
    fun aCachedArticle_isShown_andFollowsUpdates() = runTest {
        val vm = viewModel(7)
        vm.state.value.article?.title shouldBe "Starship"

        repository.articles.value = listOf(anArticle(id = 7, title = "Starship, updated"))

        vm.state.value.article?.title shouldBe "Starship, updated"
    }

    @Test
    fun anArticleThatIsNotCached_isNotFound() = runTest {
        viewModel(99).state.value.notFound shouldBe true
    }

    @Test
    fun readOnSite_opensTheArticlesUrl_andBackGoesBack() = runTest {
        val vm = viewModel(7)

        vm.effects.test {
            vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
            awaitItem() shouldBe ArticleDetailUiEffect.OpenUrl("https://example.com/articles/7")
            vm.onEvent(ArticleDetailUiEvent.Back)
            awaitItem() shouldBe ArticleDetailUiEffect.NavigateBack
        }
    }

    @Test
    fun readOnSite_withoutAnArticle_doesNothing() = runTest {
        val vm = viewModel(99)

        vm.effects.test {
            vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
            expectNoEvents()
        }
    }
}