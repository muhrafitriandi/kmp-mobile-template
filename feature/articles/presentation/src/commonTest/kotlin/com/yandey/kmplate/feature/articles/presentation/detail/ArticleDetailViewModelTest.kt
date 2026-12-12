package com.yandey.kmplate.feature.articles.presentation.detail

import app.cash.turbine.test
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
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

    private fun viewModel(id: Long) = ArticleDetailViewModel(id, ObserveArticleUseCase(repository))

    @Test
    fun aCachedArticle_isShown_andFollowsUpdates() = runViewModelTest {
        val vm = viewModel(7)
        vm.state.value.article.contentOrNull()?.title shouldBe "Starship"

        repository.articles.value = listOf(anArticle(id = 7, title = "Starship, updated"))

        vm.state.value.article.contentOrNull()?.title shouldBe "Starship, updated"
    }

    @Test
    fun anArticleThatIsNotCached_isNotFound() = runViewModelTest {
        viewModel(99).state.value.article shouldBe LoadState.Empty
    }

    @Test
    fun readOnSite_opensTheArticlesUrl_andBackGoesBack() = runViewModelTest {
        val vm = viewModel(7)

        vm.test {
            vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
            effects.awaitItem() shouldBe ArticleDetailUiEffect.OpenUrl("https://example.com/articles/7")
            vm.onEvent(ArticleDetailUiEvent.Back)
            effects.awaitItem() shouldBe ArticleDetailUiEffect.NavigateBack
        }
    }

    @Test
    fun readOnSite_withoutAnArticle_doesNothing() = runViewModelTest {
        val vm = viewModel(99)

        vm.test {
            vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
            effects.expectNoEvents()
        }
    }
}