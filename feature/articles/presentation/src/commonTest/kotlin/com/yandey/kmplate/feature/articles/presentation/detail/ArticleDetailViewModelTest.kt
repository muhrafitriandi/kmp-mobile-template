package com.yandey.kmplate.feature.articles.presentation.detail

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.DownloadArticlePictureUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_file_gone
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_link_unsupported
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_no_app
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_error_not_found
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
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

    private val noInternet = ArticlesError.Data(DataError.Network.NO_INTERNET)

    private fun viewModel(id: Long) =
        ArticleDetailViewModel(id, ObserveArticleUseCase(repository), RefreshArticleUseCase(repository), DownloadArticlePictureUseCase(repository), externalActions, messages)

    private fun viewModelWithPicture() = viewModel(7).also { repository.articles.value = listOf(anArticle(id = 7, title = "Starship").copy(imageUrl = PICTURE)) }

    @Test
    fun aCachedArticle_isShown_andFollowsUpdates_andIsRefreshedOnlyIfStale() = runViewModelTest {
        val vm = viewModel(7)
        vm.state.value.article.contentOrNull()?.title shouldBe "Starship"
        repository.calls shouldBe listOf("${FakeArticleRepository.REFRESH_ARTICLE_IF_STALE} 7")

        repository.articles.value = listOf(anArticle(id = 7, title = "Starship, updated"))

        vm.state.value.article.contentOrNull()?.title shouldBe "Starship, updated"
    }

    @Test
    fun anArticleThatIsNotCached_isLoadedFromTheServer_likeADeepLinkPastTheFirstPage() = runViewModelTest {
        repository.server += anArticle(id = 99, title = "Older news")

        viewModel(99).state.value.article.contentOrNull()?.title shouldBe "Older news"
    }

    @Test
    fun whileAnArticleThatIsNotCachedLoads_theSkeletonShows_butNotForACachedOne() = runViewModelTest {
        repository.gate = CompletableDeferred()

        val missing = viewModel(99)
        val cached = viewModel(7)

        missing.state.value shouldBe ArticleDetailUiState(article = LoadState.Loading, isRefreshing = true)
        cached.state.value.article.contentOrNull()?.title shouldBe "Starship" // content: the loading slot isn't drawn
        repository.gate?.complete(Unit)
        missing.state.value.isRefreshing shouldBe false
    }

    @Test
    fun anArticleThatIsNotCached_isShownWhenItsRefreshEnds_withNoBlankScreenBetween() = runViewModelTest {
        repository.server += anArticle(id = 99, title = "Older news")
        repository.changeGate = CompletableDeferred() // Room hasn't told its running observers of the write yet (KMP-4801)

        val vm = viewModel(99)

        vm.state.value.isRefreshing shouldBe false
        vm.state.value.article.contentOrNull()?.title shouldBe "Older news"
    }

    @Test
    fun anArticleTheServerDoesntHave_isNotFound() = runViewModelTest {
        viewModel(99).state.value.article shouldBe LoadState.Empty
    }

    @Test
    fun aFailureWithNothingCached_fillsTheScreen_andRetryLoadsIt() = runViewModelTest {
        repository.nextResult = Result.Failure(noInternet)
        repository.server += anArticle(id = 99, title = "Older news")
        val vm = viewModel(99)
        vm.state.value.article.shouldBeInstanceOf<LoadState.Error>()

        repository.nextResult = Result.Success(Unit)
        vm.onEvent(ArticleDetailUiEvent.Retry)

        vm.state.value.article.contentOrNull()?.title shouldBe "Older news"
    }

    @Test
    fun aFailureOverACachedArticle_isAMessage_andTheArticleStays() = runViewModelTest {
        repository.nextResult = Result.Failure(ArticlesError.NotFound)

        val vm = viewModel(7)

        vm.state.value.article.contentOrNull()?.title shouldBe "Starship"
        messages.current.first()!!.text shouldBe UiText.Resource(Res.string.articles_error_not_found)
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
        repository.nextResult = Result.Failure(noInternet)
        val vm = viewModel(99)

        vm.onEvent(ArticleDetailUiEvent.ReadOnSite)
        vm.onEvent(ArticleDetailUiEvent.Share)

        externalActions.calls shouldBe emptyList()
    }

    @Test
    fun aPicture_downloadsWithProgress_thenOpensAndIsShared() = runViewModelTest {
        val vm = viewModelWithPicture()
        repository.gate = CompletableDeferred()

        vm.onEvent(ArticleDetailUiEvent.DownloadPicture)
        vm.state.value.picture shouldBe PictureDownload.Running(progress = 0.5f)
        repository.gate?.complete(Unit)
        vm.state.value.picture.shouldBeInstanceOf<PictureDownload.Done>().file.name shouldBe "starship.jpg"
        vm.onEvent(ArticleDetailUiEvent.OpenPicture)
        vm.onEvent(ArticleDetailUiEvent.SharePicture)

        externalActions.calls shouldBe listOf("openFile starship.jpg", "shareFile starship.jpg")
    }

    @Test
    fun aCancelledDownload_offersItAgain_andItsLateAnswerChangesNothing() = runViewModelTest {
        val vm = viewModelWithPicture()
        repository.gate = CompletableDeferred()
        vm.onEvent(ArticleDetailUiEvent.DownloadPicture)

        vm.onEvent(ArticleDetailUiEvent.CancelDownload)
        repository.gate?.complete(Unit)

        vm.state.value.picture shouldBe PictureDownload.None
        messages.current.first() shouldBe null
    }

    @Test
    fun aFailedDownload_isAMessage_andCanBeTriedAgain() = runViewModelTest {
        val vm = viewModelWithPicture()
        repository.nextResult = Result.Failure(noInternet)

        vm.onEvent(ArticleDetailUiEvent.DownloadPicture)

        vm.state.value.picture shouldBe PictureDownload.None
        messages.current.first()!!.text shouldBe noInternet.toMessage()
    }

    @Test
    fun aFileTheSystemDeleted_isAMessage_andCanBeDownloadedAgain() = runViewModelTest {
        val vm = viewModelWithPicture()
        vm.onEvent(ArticleDetailUiEvent.DownloadPicture)
        externalActions.nextResult = Result.Failure(ExternalActionError.FileGone)

        vm.onEvent(ArticleDetailUiEvent.OpenPicture)

        vm.state.value.picture shouldBe PictureDownload.None
        messages.current.first()!!.text shouldBe UiText.Resource(Res.string.articles_detail_file_gone)
    }

    private companion object {
        const val PICTURE = "https://example.com/starship.jpg"
    }
}