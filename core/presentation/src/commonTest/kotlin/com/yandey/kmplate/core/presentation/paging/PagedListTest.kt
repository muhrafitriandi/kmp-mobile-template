package com.yandey.kmplate.core.presentation.paging

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test

/** `bindPager` over a real online pager: 5 items, 2 per page. `ArticleListViewModelTest` covers the offline-first screen. */
class PagedListTest {
    private val offline = UiText.Dynamic("Offline")
    private val messages = mutableListOf<UiText>()
    private val requested = mutableListOf<Int>()
    private var total = 5
    private var failure: DataError.Remote? = null
    private var gate: CompletableDeferred<Unit>? = null

    private val pager = Pager.online(firstKey = 0, itemKey = { item: Int -> item }) { key ->
        requested += key
        gate?.await()
        failure?.let { Result.Failure(it) } ?: Result.Success(Page((key until minOf(key + 2, total)).toList(), nextKey = (key + 2).takeIf { it < total }))
    }

    private inner class ListViewModel : MviViewModel<PagingState<Int>, Nothing, Nothing>(PagingState()) {
        val list = bindPager(pager, toMessage = { offline }, onRefreshFailed = { messages += it }) { it }
        val shown get() = state.value

        override fun onEvent(event: Nothing) = Unit
    }

    @Test
    fun opening_showsLoading_thenPageOne_andScrollingAddsPages_untilTheEnd() = runViewModelTest {
        gate = CompletableDeferred()
        val vm = ListViewModel()
        vm.shown shouldBe PagingState(isRefreshing = true)
        gate?.complete(Unit)
        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1)))

        vm.list.loadMore()
        vm.list.loadMore()
        vm.list.loadMore()

        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1, 2, 3, 4)), endReached = true)
        requested shouldBe listOf(0, 2, 4)
    }

    @Test
    fun comingBack_keepsTheLoadedPages_withoutARequest() = runViewModelTest {
        val vm = ListViewModel()
        vm.list.loadMore()

        vm.list.refreshIfStale()

        vm.shown.items shouldBe LoadState.Content(listOf(0, 1, 2, 3))
        requested shouldBe listOf(0, 2)
    }

    @Test
    fun nothingOnTheServer_isEmpty() = runViewModelTest {
        total = 0

        ListViewModel().shown shouldBe PagingState(LoadState.Empty, endReached = true)
    }

    @Test
    fun aFailedOpening_fillsTheScreen_andRetryLoads() = runViewModelTest {
        failure = DataError.Network.NO_INTERNET
        val vm = ListViewModel()
        vm.shown shouldBe PagingState(LoadState.Error(offline))
        messages.shouldBeEmpty()

        failure = null
        vm.list.refresh()

        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1)))
    }

    @Test
    fun aFailedPull_isAMessage_andTheItemsStay() = runViewModelTest {
        val vm = ListViewModel()
        gate = CompletableDeferred()
        failure = DataError.Network.NO_INTERNET

        vm.list.refresh()
        vm.shown.isPullRefreshing shouldBe true
        gate?.complete(Unit)

        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1)))
        messages shouldBe listOf(offline)
    }

    @Test
    fun aFailedPage_showsItsFooterError_andLoadMoreRetries() = runViewModelTest {
        val vm = ListViewModel()
        failure = DataError.Network.NO_INTERNET
        vm.list.loadMore()
        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1)), loadMoreError = offline)
        messages.shouldBeEmpty()

        failure = null
        vm.list.loadMore()

        vm.shown shouldBe PagingState(LoadState.Content(listOf(0, 1, 2, 3)))
    }

    @Test
    fun loadMore_isIgnored_whileARefreshOrAnotherPageLoads() = runViewModelTest {
        val vm = ListViewModel()
        gate = CompletableDeferred()
        vm.list.loadMore()
        vm.list.loadMore()
        gate?.complete(Unit)
        requested shouldBe listOf(0, 2)

        gate = CompletableDeferred()
        vm.list.refresh()
        vm.list.refresh()
        vm.list.loadMore()
        gate?.complete(Unit)

        requested shouldBe listOf(0, 2, 0)
        vm.shown.items shouldBe LoadState.Content(listOf(0, 1))
    }
}