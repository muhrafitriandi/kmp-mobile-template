package com.yandey.kmplate.core.presentation.paging

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnlinePagerTest {
    private val offline = UiText.Dynamic("Offline")
    private val state = MutableStateFlow(OnlinePagingState<Int>())
    private val messages = mutableListOf<UiText>()
    private val requests = mutableListOf<Int>()

    // The server: 5 items, 2 per page. A gate holds every call; `fails` answers with no internet.
    private var server = (1..5).toList()
    private var fails = false
    private var gate: CompletableDeferred<Unit>? = null

    private val items: List<Int> get() = state.value.items.contentOrNull().orEmpty()

    private fun TestScope.pager(nextKey: (Int) -> Int? = { (it + 2).takeIf { next -> next < server.size } }) = OnlinePager<Int, Int, DataError>(
        scope = backgroundScope,
        firstKey = 0,
        state = { state.value },
        update = { change -> state.update(change) },
        itemKey = { it },
        toMessage = { offline },
        onRefreshFailed = { messages += it },
    ) { offset ->
        requests += offset
        gate?.await()
        if (fails) Result.Failure(DataError.Network.NO_INTERNET) else Result.Success(Page(server.drop(offset).take(2), nextKey(offset)))
    }

    private fun TestScope.loaded(pages: Int = 1): OnlinePager<Int, Int, DataError> = pager().also { pager ->
        pager.refresh()
        runCurrent()
        repeat(pages - 1) {
            pager.loadMore()
            runCurrent()
        }
    }

    @Test
    fun pagesAreAppended_untilTheEnd_andThenNothingIsAsked() = runTest {
        val pager = loaded()
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2)))

        repeat(3) {
            pager.loadMore()
            runCurrent()
        }

        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2, 3, 4, 5)), endReached = true)
        requests shouldBe listOf(0, 2, 4)
    }

    @Test
    fun theFirstLoad_isLoading_thenEmptyWithoutItems_andAnErrorOffline_thatARefreshRetries() = runTest {
        fails = true
        val pager = pager()
        pager.refresh()
        state.value shouldBe OnlinePagingState()
        runCurrent()
        state.value shouldBe OnlinePagingState(LoadState.Error(offline))
        messages.shouldBeEmpty()

        fails = false
        server = emptyList()
        pager.refresh()
        state.value.items shouldBe LoadState.Loading
        runCurrent()
        state.value shouldBe OnlinePagingState(LoadState.Empty, endReached = true)
    }

    @Test
    fun aRefresh_startsAgainFromPageOne_overTheItemsShown() = runTest {
        val pager = loaded(pages = 2)
        server = listOf(9, 8, 7)

        pager.refresh()
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2, 3, 4)), isRefreshing = true)
        runCurrent()
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(9, 8)))

        pager.loadMore()
        runCurrent()
        items shouldBe listOf(9, 8, 7)
    }

    @Test
    fun aFailedRefresh_keepsTheItems_andTheirNextPage_andSaysSo() = runTest {
        val pager = loaded()
        fails = true
        pager.refresh()
        runCurrent()

        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2)))
        messages shouldBe listOf(offline)

        fails = false
        pager.loadMore()
        runCurrent()
        items shouldBe listOf(1, 2, 3, 4)
    }

    @Test
    fun aFailedPage_keepsTheItems_andTheRetryAsksForTheSamePage() = runTest {
        val pager = loaded()
        fails = true
        pager.loadMore()
        runCurrent()
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2)), loadMoreError = offline)

        fails = false
        pager.loadMore()
        state.value.loadMoreError shouldBe null
        runCurrent()
        items shouldBe listOf(1, 2, 3, 4)
        requests shouldBe listOf(0, 2, 2)
    }

    @Test
    fun anItemPushedToTheNextPageByANewOne_isListedOnce() = runTest {
        val pager = loaded()
        server = listOf(100) + server // published while the user reads page one: the next page starts with item 2 again

        pager.loadMore()
        runCurrent()

        items shouldBe listOf(1, 2, 3)
    }

    @Test
    fun oneLoadAtATime_repeatedCallsAreIgnored() = runTest {
        val pager = loaded()
        gate = CompletableDeferred()
        repeat(2) { pager.loadMore() }
        runCurrent()
        requests shouldBe listOf(0, 2)

        // The refresh replaces the list the page belongs to: that page never lands.
        repeat(2) { pager.refresh() }
        pager.loadMore()
        runCurrent()
        requests shouldBe listOf(0, 2, 0)
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2)), isRefreshing = true)

        gate?.complete(Unit)
        runCurrent()
        state.value shouldBe OnlinePagingState(LoadState.Content(listOf(1, 2)))
    }

    @Test
    fun aServerThatRepeatsTheSamePage_endsTheList() = runTest {
        val pager = pager(nextKey = { it })
        pager.refresh()
        runCurrent()

        state.value.endReached shouldBe true
        pager.loadMore()
        runCurrent()
        requests shouldBe listOf(0)
    }
}