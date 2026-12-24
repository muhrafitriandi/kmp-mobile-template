package com.yandey.kmplate.feature.articles.presentation.list

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.search.SEARCH_DEBOUNCE
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.GetArticlesUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.SearchArticlesUseCase
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.LOAD_NEXT_PAGE
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.REFRESH
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.REFRESH_IF_STALE
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository.Companion.SEARCH_ARTICLES
import com.yandey.kmplate.feature.articles.testing.anArticle
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleListViewModelTest {
    private val repository = FakeArticleRepository()
    private val noInternet = ArticlesError.Data(DataError.Network.NO_INTERNET)
    private val messages = UserMessageController()

    private fun viewModel() = ArticleListViewModel(
        GetArticlesUseCase(repository),
        SearchArticlesUseCase(repository),
        messages,
    )

    private val ArticleListViewModel.resultIds: List<Long> get() = state.value.search.results.contentOrNull().orEmpty().map { it.id }

    private fun TestScope.type(vm: ArticleListViewModel, query: String) {
        vm.onEvent(ArticleListUiEvent.SearchChanged(query))
        advanceTimeBy(SEARCH_DEBOUNCE)
        runCurrent()
    }

    private val ArticleListViewModel.ids: List<Long> get() = state.value.articles.items.contentOrNull().orEmpty().map { it.id }

    @Test
    fun opening_showsTheCache_andRefreshesOnlyIfStale() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))

        val vm = viewModel()

        vm.ids shouldBe listOf(1L)
        vm.state.value.articles.isRefreshing shouldBe false
        repository.calls shouldBe listOf(REFRESH_IF_STALE)
    }

    @Test
    fun whileTheFirstLoadRuns_theScreenShowsLoading() = runViewModelTest {
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.articles.items shouldBe LoadState.Loading
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate?.complete(Unit)

        vm.ids.size shouldBe 1
    }

    @Test
    fun aStalenessCheckThatEndsBeforeTheCacheIsRead_staysLoading_untilTheCachedArticlesArrive() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.readGate = CompletableDeferred()
        val vm = viewModel()

        // The check is done, the cache hasn't answered: not empty, which flashed before the articles (KMP-3701).
        vm.state.value.articles.items shouldBe LoadState.Loading
        repository.readGate?.complete(Unit)

        vm.ids shouldBe listOf(1L)
        vm.state.value.articles.isRefreshing shouldBe false
    }

    @Test
    fun theFirstDownload_goesFromLoadingToTheArticles_neverThroughEmpty() = runViewModelTest {
        repository.gate = CompletableDeferred()
        repository.changeGate = CompletableDeferred()
        val vm = viewModel()
        val shown = mutableListOf<LoadState<*>>()
        backgroundScope.launch(Dispatchers.Main) { vm.state.collect { shown += it.articles.items } }

        // The download is stored and the refresh ends; Room tells its running observers a moment later (KMP-4801).
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate?.complete(Unit)
        repository.changeGate?.complete(Unit)

        vm.ids shouldBe listOf(1L)
        shown.filterNot { it is LoadState.Content }.distinct() shouldBe listOf(LoadState.Loading)
    }

    @Test
    fun cachedArticles_areShownWithoutADownloadState_soNoSkeletonIsDrawn() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.readGate = CompletableDeferred()
        val vm = viewModel()
        val shown = mutableListOf<ArticleListUiState>()
        backgroundScope.launch(Dispatchers.Main) { vm.state.collect { shown += it } }

        repository.readGate?.complete(Unit)

        vm.ids shouldBe listOf(1L)
        shown.none { it.articles.items == LoadState.Loading && it.articles.isRefreshing } shouldBe true
    }

    @Test
    fun theScreenIsReadingItsCache_untilTheArticles_orADownload_areThere() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.readGate = CompletableDeferred()
        val cached = viewModel()
        cached.state.value.articles.isReadingCache shouldBe true
        repository.readGate?.complete(Unit)
        cached.state.value.articles.isReadingCache shouldBe false

        repository.articles.value = emptyList()
        repository.gate = CompletableDeferred()
        val downloading = viewModel()
        downloading.state.value.articles.items shouldBe LoadState.Loading
        downloading.state.value.articles.isReadingCache shouldBe false // the skeleton shows
    }

    @Test
    fun aFailedCheckBeforeTheCacheIsRead_isAMessage_overTheCachedArticles() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.readGate = CompletableDeferred()
        repository.nextResult = Result.Failure(noInternet)
        val vm = viewModel()

        repository.readGate?.complete(Unit)

        vm.ids shouldBe listOf(1L)
        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
    }

    @Test
    fun aFailureWithNothingCached_fillsTheScreen_andRetryClearsIt() = runViewModelTest {
        repository.nextResult = Result.Failure(noInternet)
        val vm = viewModel()

        vm.state.value.articles.items shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())

        repository.nextResult = Result.Success(Unit)
        repository.articles.value = listOf(anArticle(id = 1))
        vm.onEvent(ArticleListUiEvent.Refresh)

        vm.state.value.articles.items.shouldBeInstanceOf<LoadState.Content<*>>()
        repository.calls shouldBe listOf(REFRESH_IF_STALE, REFRESH)
    }

    @Test
    fun aFailureWithACachedList_isAMessage_andTheListStays() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.onEvent(ArticleListUiEvent.Refresh)

        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
        vm.ids shouldBe listOf(1L)
    }

    @Test
    fun loadMore_appendsTheNextPage() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.nextPage = listOf(anArticle(id = 2))
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.LoadMore)

        vm.ids shouldBe listOf(1L, 2L)
        vm.state.value.articles.isLoadingMore shouldBe false
    }

    @Test
    fun loadMore_isIgnored_whileRefreshing_loading_empty_orAtTheEnd() = runViewModelTest {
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
    fun aSecondRefresh_whileOneRuns_isIgnored() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.Refresh)
        repository.gate?.complete(Unit)

        repository.calls shouldBe listOf(REFRESH_IF_STALE)
    }

    @Test
    fun theFirstScreenStart_joinsTheOpeningRefresh() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.ScreenStarted)
        repository.gate?.complete(Unit)

        repository.calls shouldBe listOf(REFRESH_IF_STALE)
    }

    @Test
    fun comingBackLater_refreshesAgain_onlyIfStale() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.ScreenStarted)

        repository.calls shouldBe listOf(REFRESH_IF_STALE, REFRESH_IF_STALE)
    }

    @Test
    fun aRefreshTheUserDidNotAskFor_neverShowsThePullIndicator() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        val shown = mutableListOf<ArticleListUiState>()
        backgroundScope.launch(Dispatchers.Main) { vm.state.collect { shown += it } }
        repository.gate = CompletableDeferred()

        vm.onEvent(ArticleListUiEvent.ScreenStarted) // back from an article
        repository.gate?.complete(Unit)

        shown.any { it.articles.isRefreshing } shouldBe true
        shown.none { it.articles.isPullRefreshing } shouldBe true
    }

    @Test
    fun aPull_showsTheIndicator_untilTheRefreshEnds_alsoWhenItFails() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        listOf(Result.Success(Unit), Result.Failure(noInternet)).forEach { result ->
            repository.gate = CompletableDeferred()
            repository.nextResult = result

            vm.onEvent(ArticleListUiEvent.Refresh)
            vm.state.value.articles.isPullRefreshing shouldBe true

            repository.gate?.complete(Unit)
            vm.state.value.articles.isPullRefreshing shouldBe false
        }
    }

    @Test
    fun aPull_whileTheScreensOwnRefreshRuns_showsTheIndicator_untilThatOneEnds() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.Refresh)
        vm.state.value.articles.isPullRefreshing shouldBe true

        repository.gate?.complete(Unit)
        vm.state.value.articles.isPullRefreshing shouldBe false
    }

    @Test
    fun aRetryWithNothingListed_showsTheSkeleton_notThePullIndicator() = runViewModelTest {
        repository.nextResult = Result.Failure(noInternet)
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.onEvent(ArticleListUiEvent.Refresh)

        vm.state.value.articles.items shouldBe LoadState.Loading
        vm.state.value.articles.isPullRefreshing shouldBe false
    }

    @Test
    fun aCancelledRefresh_orLoadMore_clearsItsBusyFlag_soTheNextOneRuns() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        repository.gate?.completeExceptionally(CancellationException("cancelled"))

        vm.state.value.articles.isRefreshing shouldBe false
        repository.gate = CompletableDeferred()
        vm.onEvent(ArticleListUiEvent.LoadMore)
        repository.gate?.completeExceptionally(CancellationException("cancelled"))

        vm.state.value.articles.isLoadingMore shouldBe false
        repository.gate = null
        vm.onEvent(ArticleListUiEvent.Refresh)
        vm.onEvent(ArticleListUiEvent.LoadMore)
        repository.calls shouldBe listOf(REFRESH_IF_STALE, LOAD_NEXT_PAGE, REFRESH, LOAD_NEXT_PAGE)
    }

    @Test
    fun refreshTwiceInOneTick_callsTheUseCaseOnce() = runViewModelTest {
        // Queued, not run: both events arrive before the first job starts.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.Refresh)
        vm.onEvent(ArticleListUiEvent.Refresh)
        advanceUntilIdle()

        repository.calls shouldBe listOf(REFRESH_IF_STALE)
        vm.state.value.articles.isRefreshing shouldBe false
    }

    @Test
    fun loadMoreTwiceInOneTick_loadsOnePage() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        vm.onEvent(ArticleListUiEvent.LoadMore)
        vm.onEvent(ArticleListUiEvent.LoadMore)
        advanceUntilIdle()

        repository.calls shouldBe listOf(REFRESH_IF_STALE, LOAD_NEXT_PAGE)
        vm.state.value.articles.isLoadingMore shouldBe false
    }

    @Test
    fun aFailedLoadMore_showsARetryFooter_andRetryLoadsThePage() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        repository.nextPage = listOf(anArticle(id = 2))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.onEvent(ArticleListUiEvent.LoadMore)

        vm.state.value.articles.loadMoreError shouldBe DataError.Network.NO_INTERNET.toMessage()
        vm.state.value.articles.isLoadingMore shouldBe false
        vm.ids shouldBe listOf(1L)

        repository.nextResult = Result.Success(Unit)
        vm.onEvent(ArticleListUiEvent.LoadMore)

        vm.state.value.articles.loadMoreError.shouldBeNull()
        vm.ids shouldBe listOf(1L, 2L)
    }

    @Test
    fun aRefresh_clearsALoadMoreError() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)
        vm.onEvent(ArticleListUiEvent.LoadMore)
        repository.nextResult = Result.Success(Unit)

        vm.onEvent(ArticleListUiEvent.Refresh)

        vm.state.value.articles.loadMoreError.shouldBeNull()
    }

    @Test
    fun nothingCached_andNothingFetched_isEmpty() = runViewModelTest {
        viewModel().state.value.articles.items shouldBe LoadState.Empty
    }

    @Test
    fun aRefreshThatEmptiesTheFeed_showsLoading_thenEmpty() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1))
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.test {
            states.awaitItem().articles.items.shouldBeInstanceOf<LoadState.Content<*>>()
            vm.onEvent(ArticleListUiEvent.Refresh)
            states.awaitItem().articles.isPullRefreshing shouldBe true
            states.awaitItem().articles.isRefreshing shouldBe true
            repository.articles.value = emptyList()
            states.awaitItem().articles.items shouldBe LoadState.Loading
            repository.gate?.complete(Unit)
            states.awaitItem().articles.items shouldBe LoadState.Empty
        }
    }

    @Test
    fun clickingAnArticle_opensIt() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(ArticleListUiEvent.ArticleClicked(41_033))
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenArticle(41_033)
        }
    }

    @Test
    fun theSettingsAction_opensSettings() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(ArticleListUiEvent.SettingsClicked)
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenSettings
        }
    }

    @Test
    fun theMenu_opensAndCloses_andAnItemClosesItAndOpensItsSample() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.MenuClicked)
        vm.state.value.menuOpen shouldBe true
        vm.onEvent(ArticleListUiEvent.MenuDismissed)
        vm.state.value.menuOpen shouldBe false

        vm.onEvent(ArticleListUiEvent.MenuClicked)
        vm.test {
            vm.onEvent(ArticleListUiEvent.FormSampleClicked)
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenFormSample
        }
        vm.state.value.menuOpen shouldBe false

        vm.onEvent(ArticleListUiEvent.MenuClicked)
        vm.test {
            vm.onEvent(ArticleListUiEvent.OnlineListClicked)
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenOnlineList
        }
        vm.state.value.menuOpen shouldBe false

        vm.onEvent(ArticleListUiEvent.MenuClicked)
        vm.test {
            vm.onEvent(ArticleListUiEvent.BackgroundTasksClicked)
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenBackgroundTasks
        }
        vm.state.value.menuOpen shouldBe false

        vm.onEvent(ArticleListUiEvent.MenuClicked)
        vm.test {
            vm.onEvent(ArticleListUiEvent.PublishersClicked)
            effects.awaitItem() shouldBe ArticleListUiEffect.OpenPublishers
        }
        vm.state.value.menuOpen shouldBe false
    }

    @Test
    fun typing_searchesTheServerOncePaused_andItsResultsReplaceTheFeed_untilCleared() = runViewModelTest {
        repository.articles.value = listOf(anArticle(id = 1, title = "Moon base"))
        repository.server += anArticle(id = 50, title = "Mars rover")
        val vm = viewModel()

        vm.onEvent(ArticleListUiEvent.SearchChanged("mars"))
        vm.state.value.search.isActive shouldBe true
        vm.state.value.search.results shouldBe LoadState.Loading
        repository.calls shouldBe listOf(REFRESH_IF_STALE)

        advanceTimeBy(SEARCH_DEBOUNCE)
        runCurrent()
        vm.resultIds shouldBe listOf(50L)
        vm.ids shouldBe listOf(1L)
        repository.calls shouldBe listOf(REFRESH_IF_STALE, "$SEARCH_ARTICLES mars 0")

        vm.onEvent(ArticleListUiEvent.SearchChanged(""))
        vm.state.value.search.isActive shouldBe false
        vm.ids shouldBe listOf(1L)
    }

    @Test
    fun theSearchResults_loadMorePages() = runViewModelTest {
        repository.server += (1L..3L).map { anArticle(id = it, title = "Mars $it") }
        repository.searchPageSize = 2
        val vm = viewModel()
        type(vm, "mars")

        vm.onEvent(ArticleListUiEvent.SearchLoadMore)

        vm.resultIds shouldBe listOf(1L, 2L, 3L)
        vm.state.value.search.endReached shouldBe true
        repository.calls.last() shouldBe "$SEARCH_ARTICLES mars 2"
    }

    @Test
    fun aFailedSearch_isItsErrorScreen_andRetrySearchesAgain() = runViewModelTest {
        repository.server += anArticle(id = 50, title = "Mars rover")
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)
        type(vm, "mars")
        vm.state.value.search.results shouldBe LoadState.Error(noInternet.error.toMessage())

        repository.nextResult = Result.Success(Unit)
        vm.onEvent(ArticleListUiEvent.RetrySearch)

        vm.resultIds shouldBe listOf(50L)
    }
}