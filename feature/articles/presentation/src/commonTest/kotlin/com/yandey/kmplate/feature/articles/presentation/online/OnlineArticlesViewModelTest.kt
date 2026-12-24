package com.yandey.kmplate.feature.articles.presentation.online

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.articles.domain.usecase.GetOnlineArticlesUseCase
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.LOAD_ONLINE_PAGE
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OnlineArticlesViewModelTest {
    private val repository = FakeArticleRepository().apply {
        server += (1L..3L).map { anArticle(id = it) }
        searchPageSize = 2
    }

    private fun viewModel() = OnlineArticlesViewModel(GetOnlineArticlesUseCase(repository), UserMessageController())

    private val OnlineArticlesViewModel.ids: List<Long> get() = state.value.articles.items.contentOrNull().orEmpty().map { it.id }

    @Test
    fun itOpensWithPageOne_andLoadsTheNextOne_withoutTheCache() = runViewModelTest {
        val vm = viewModel()
        vm.ids shouldBe listOf(1L, 2L)

        vm.onEvent(OnlineArticlesUiEvent.LoadMore)

        vm.ids shouldBe listOf(1L, 2L, 3L)
        vm.state.value.articles.endReached shouldBe true
        repository.calls shouldBe listOf("$LOAD_ONLINE_PAGE 0", "$LOAD_ONLINE_PAGE 2")
        repository.articles.value shouldBe emptyList()
    }

    @Test
    fun offline_itIsAnError_andRetryLoads() = runViewModelTest {
        repository.onlineFailure = DataError.Network.NO_INTERNET
        val vm = viewModel()
        vm.state.value.articles.items shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())

        repository.onlineFailure = null
        vm.onEvent(OnlineArticlesUiEvent.Refresh)
        vm.ids shouldBe listOf(1L, 2L)
    }

    @Test
    fun anArticleAndBack_areEffects() = runViewModelTest {
        val vm = viewModel()
        vm.test {
            vm.onEvent(OnlineArticlesUiEvent.ArticleClicked(2))
            effects.awaitItem() shouldBe OnlineArticlesUiEffect.OpenArticle(2)
            vm.onEvent(OnlineArticlesUiEvent.BackClicked)
            effects.awaitItem() shouldBe OnlineArticlesUiEffect.GoBack
        }
    }
}