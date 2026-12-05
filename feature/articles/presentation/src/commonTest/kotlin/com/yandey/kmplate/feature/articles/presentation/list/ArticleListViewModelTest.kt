package com.yandey.kmplate.feature.articles.presentation.list

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.LoadMoreArticlesUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleFeedUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticlesUseCase
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.LOAD_NEXT_PAGE
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.REFRESH
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.REFRESH_IF_STALE
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleListViewModelTest {
    private val repository = FakeArticleRepository()
    private val noInternet = ArticlesError.Data(DataError.Network.NO_INTERNET)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ArticleListViewModel(
        ObserveArticleFeedUseCase(repository),
        RefreshArticlesUseCase(repository),
        LoadMoreArticlesUseCase(repository),
    )

    @Test
    fun opening_showsTheCache_andRefreshesOnlyIfStale() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))

        val vm = viewModel()

        vm.state.value.articles.map { it.id } shouldBe listOf(1L)
        vm.state.value.isRefreshing shouldBe false
        repository.calls shouldBe listOf(REFRESH_IF_STALE)
    }

    @Test
    fun whileTheFirstLoadRuns_theScreenShowsLoading() = runTest {
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.isInitialLoading shouldBe true
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate?.complete(Unit)

        vm.state.value.isInitialLoading shouldBe false
        vm.state.value.articles.size shouldBe 1
    }

    @Test
    fun aFailureWithNothingCached_fillsTheScreen_andRetryClearsIt() = runTest {
        repository.nextResult = Result.Failure(noInternet)
        val vm = viewModel()

        vm.state.value.fullScreenError shouldBe DataError.Network.NO_INTERNET.toMessage()

        repository.nextResult = Result.Success(Unit)
        repository.articles.value = listOf(anArticle(id = 1))
        vm.onEvent(ArticleListUiEvent.Refresh)

        vm.state.value.fullScreenError.shouldBeNull()
        repository.calls shouldBe listOf(REFRESH_IF_STALE, REFRESH)
    }

    @Test
    fun aFailureWithACachedList_isAMessage_andTheListStays() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.effects.test {
            vm.onEvent(ArticleListUiEvent.Refresh)
            awaitItem() shouldBe ArticleListUiEffect.ShowMessage(DataError.Network.NO_INTERNET.toMessage())
        }
        vm.state.value.fullScreenError.shouldBeNull()
        vm.state.value.articles.size shouldBe 1
    }

    @Test
    fun loadMore_appendsTheNextPage() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.nextPage = listOf(anArticle(id = 2))
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.LoadMore)

        vm.state.value.articles.map { it.id } shouldBe listOf(1L, 2L)
        vm.state.value.isLoadingMore shouldBe false
    }

    @Test
    fun loadMore_isIgnored_whileRefreshing_loading_empty_orAtTheEnd() = runTest {
        // Empty.
        viewModel().onEvent(ArticleListUiEvent.LoadMore)
        // At the end.
        repository.articles.value = listOf(anArticle(id = 1))
        repository.endReached.value = true
        viewModel().onEvent(ArticleListUiEvent.LoadMore)
        // While refreshing, and while already loading.
        repository.endReached.value = false
        repository.gate = CompletableDeferred()
        val busy = viewModel()
        busy.onEvent(ArticleListUiEvent.LoadMore)
        repository.gate?.complete(Unit)
        repository.gate = CompletableDeferred()
        busy.onEvent(ArticleListUiEvent.LoadMore)
        busy.onEvent(ArticleListUiEvent.LoadMore)
        repository.gate?.complete(Unit)

        repository.calls.count { it == LOAD_NEXT_PAGE } shouldBe 1
    }

    @Test
    fun aSecondRefresh_whileOneRuns_isIgnored() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.Refresh)
        repository.gate?.complete(Unit)

        repository.calls shouldBe listOf(REFRESH_IF_STALE)
    }

    @Test
    fun aCancelledRefresh_orLoadMore_clearsItsBusyFlag_soTheNextOneRuns() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        repository.gate?.completeExceptionally(CancellationException("cancelled"))

        vm.state.value.isRefreshing shouldBe false
        repository.gate = CompletableDeferred()
        vm.onEvent(ArticleListUiEvent.LoadMore)
        repository.gate?.completeExceptionally(CancellationException("cancelled"))

        vm.state.value.isLoadingMore shouldBe false
        repository.gate = null
        vm.onEvent(ArticleListUiEvent.Refresh)
        vm.onEvent(ArticleListUiEvent.LoadMore)
        repository.calls shouldBe listOf(REFRESH_IF_STALE, LOAD_NEXT_PAGE, REFRESH, LOAD_NEXT_PAGE)
    }

    @Test
    fun refreshTwiceInOneTick_callsTheUseCaseOnce() = runTest {
        // Queued, not run: both events arrive before the first job starts.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.Refresh)
        vm.onEvent(ArticleListUiEvent.Refresh)
        advanceUntilIdle()

        repository.calls shouldBe listOf(REFRESH_IF_STALE)
        vm.state.value.isRefreshing shouldBe false
    }

    @Test
    fun loadMoreTwiceInOneTick_loadsOnePage() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        vm.onEvent(ArticleListUiEvent.LoadMore)
        vm.onEvent(ArticleListUiEvent.LoadMore)
        advanceUntilIdle()

        repository.calls shouldBe listOf(REFRESH_IF_STALE, LOAD_NEXT_PAGE)
        vm.state.value.isLoadingMore shouldBe false
    }

    @Test
    fun aFailedLoadMore_isAMessage() = runTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.effects.test {
            vm.onEvent(ArticleListUiEvent.LoadMore)
            awaitItem() shouldBe ArticleListUiEffect.ShowMessage(DataError.Network.NO_INTERNET.toMessage())
        }
        vm.state.value.isLoadingMore shouldBe false
    }

    @Test
    fun clickingAnArticle_opensIt() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(ArticleListUiEvent.ArticleClicked(41_033))
            awaitItem() shouldBe ArticleListUiEffect.OpenArticle(41_033)
        }
    }

    @Test
    fun theSettingsAction_opensSettings() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(ArticleListUiEvent.SettingsClicked)
            awaitItem() shouldBe ArticleListUiEffect.OpenSettings
        }
    }
}