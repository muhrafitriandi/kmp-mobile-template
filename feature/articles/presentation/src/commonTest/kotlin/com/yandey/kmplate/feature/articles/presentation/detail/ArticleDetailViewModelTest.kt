package com.yandey.kmplate.feature.articles.presentation.detail

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_link_unsupported
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_no_app
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

    private val externalActions = FakeExternalActions()
    private val messages = UserMessageController()

    private fun viewModel(id: Long) = ArticleDetailViewModel(id, ObserveArticleUseCase(repository), externalActions, messages)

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
    fun readOnSite_opensTheArticlesUrl_inAnotherApp() = runViewModelTest {
        viewModel(7).onEvent(ArticleDetailUiEvent.ReadOnSite)

        externalActions.calls shouldBe listOf("openUrl https://example.com/articles/7")
        messages.current.first() shouldBe null
    }

    @Test
    fun share_sharesTheTitleAndUrl_withTheTitleAsSubject() = runViewModelTest {
        viewModel(7).onEvent(ArticleDetailUiEvent.Share)

        externalActions.calls shouldBe listOf("shareText Starship\nhttps://example.com/articles/7 | Starship")
    }

    @Test
    fun anActionNoAppCanHandle_isAMessage() = runViewModelTest {
        externalActions.nextResult = Result.Failure(ExternalActionError.NoHandler)

        viewModel(7).onEvent(ArticleDetailUiEvent.Share)

        messages.current.first()!!.text shouldBe UiText.Resource(Res.string.articles_detail_no_app)
    }

    @Test
    fun aLinkWithAnUnsupportedScheme_isAMessage_andNothingOpens() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 7, url = "javascript:alert(1)"))

        viewModel(7).onEvent(ArticleDetailUiEvent.ReadOnSite)

        messages.current.first()!!.text shouldBe UiText.Resource(Res.string.articles_detail_link_unsupported)
    }

    @Test
    fun back_goesBack() = runViewModelTest {
        val vm = viewModel(7)

        vm.test {
            vm.onEvent(ArticleDetailUiEvent.Back)
            effects.awaitItem() shouldBe ArticleDetailUiEffect.NavigateBack
        }
    }

    @Test
    fun theActions_withoutAnArticle_doNothing() = runViewModelTest {
        val vm = viewModel(99)

        vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
        vm.onEvent(ArticleDetailUiEvent.Share)

        externalActions.calls shouldBe emptyList()
    }
}