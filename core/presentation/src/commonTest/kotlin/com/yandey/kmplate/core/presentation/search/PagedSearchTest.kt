package com.yandey.kmplate.core.presentation.search

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Virtual time: the debounce, the cancellation and which result lands are asserted exactly, with no real waiting. */
class PagedSearchTest {
    private val offline = UiText.Dynamic("Offline")
    private val state = MutableStateFlow(SearchState<String>())
    private val requests = mutableListOf<Pair<String, Int>>()

    // Every query has 5 results, 2 per page; "none" has none; a query in `failing` fails; a query in `slow` waits for its gate.
    private val failing = mutableSetOf<String>()
    private val slow = mutableMapOf<String, CompletableDeferred<Unit>>()

    // How many new results were published at the top since the search began: they push the others to later offsets.
    private var published = 0

    private fun TestScope.search(debounce: Duration = SEARCH_DEBOUNCE) = PagedSearch<Int, String, DataError>(
        scope = backgroundScope,
        firstKey = 0,
        state = { state.value },
        update = { change -> state.update(change) },
        itemKey = { it },
        toMessage = { offline },
        debounce = debounce,
    ) { query, offset ->
        requests += query to offset
        slow[query]?.await()
        when {
            query in failing -> Result.Failure(DataError.Network.NO_INTERNET)

            query == "none" -> Result.Success(Page(emptyList(), nextKey = null))

            else -> {
                val items = (offset until minOf(offset + 2, 5)).map { "$query ${it - published}" }
                Result.Success(Page(items, nextKey = (offset + 2).takeIf { it < 5 }))
            }
        }
    }

    // advanceUntilIdle doesn't run backgroundScope work: past the debounce, then everything due.
    private fun TestScope.settle() {
        advanceTimeBy(SEARCH_DEBOUNCE)
        runCurrent()
    }

    @Test
    fun typing_searchesOnlyTheLastQuery_onceTypingPauses() = runTest {
        val search = search()
        search.onQueryChange("m")
        advanceTimeBy(SEARCH_DEBOUNCE / 2)
        search.onQueryChange("ma")
        advanceTimeBy(SEARCH_DEBOUNCE / 2)
        search.onQueryChange("mars")

        state.value.query shouldBe "mars"
        state.value.isSearching shouldBe true
        state.value.results shouldBe LoadState.Loading
        requests.shouldBeEmpty()

        settle()
        requests shouldContainExactly listOf("mars" to 0)
        state.value.results shouldBe LoadState.Content(listOf("mars 0", "mars 1"))
        state.value.isSearching shouldBe false
        state.value.endReached shouldBe false
    }

    @Test
    fun typingAtTheSpeedOfAPhone_asksOnce() = runTest {
        val search = search()
        "qwerty".indices.forEach { end ->
            search.onQueryChange("qwerty".take(end + 1))
            advanceTimeBy(SLOWEST_USUAL_LETTER)
        }

        settle()
        requests shouldContainExactly listOf("qwerty" to 0)
    }

    @Test
    fun aSearch_canSetItsOwnPause() = runTest {
        val search = search(debounce = 2.seconds)
        search.onQueryChange("mars")

        advanceTimeBy(2.seconds)
        requests.shouldBeEmpty()
        runCurrent()

        requests shouldContainExactly listOf("mars" to 0)
    }

    @Test
    fun aNewQuery_keepsThePreviousResults_untilItsOwnArrive() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()

        search.onQueryChange("mars")
        state.value.results shouldBe LoadState.Content(listOf("moon 0", "moon 1"))
        state.value.isSearching shouldBe true

        settle()
        state.value.results shouldBe LoadState.Content(listOf("mars 0", "mars 1"))
    }

    @Test
    fun aNewQuery_cancelsTheRunningSearch_soOnlyTheLatestResultLands() = runTest {
        val search = search()
        slow["moon"] = CompletableDeferred()
        search.onQueryChange("moon")
        advanceTimeBy(SEARCH_DEBOUNCE)
        runCurrent()
        requests shouldContainExactly listOf("moon" to 0)

        search.onQueryChange("mars")
        settle()
        slow.getValue("moon").complete(Unit)
        settle()

        state.value.results shouldBe LoadState.Content(listOf("mars 0", "mars 1"))
        state.value.isSearching shouldBe false
    }

    @Test
    fun aBlankQuery_clearsTheResults_andAsksNothing() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()

        search.onQueryChange("  ")
        settle()

        state.value shouldBe SearchState(query = "  ")
        state.value.isActive shouldBe false
        requests shouldContainExactly listOf("moon" to 0)
    }

    @Test
    fun spacesAroundTheSameWords_areTheSameSearch() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()

        search.onQueryChange(" moon ")
        settle()

        state.value.query shouldBe " moon "
        requests shouldContainExactly listOf("moon" to 0)
    }

    @Test
    fun noResults_isEmpty() = runTest {
        val search = search()
        search.onQueryChange("none")
        settle()

        state.value.results shouldBe LoadState.Empty
        state.value.hasMore shouldBe false
    }

    @Test
    fun aFailure_isTheErrorScreen_andRetrySearchesAgainRightAway() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()
        failing += "mars"
        search.onQueryChange("mars")
        settle()
        state.value.results shouldBe LoadState.Error(offline)

        failing.clear()
        search.retry()
        state.value.results shouldBe LoadState.Loading
        runCurrent()

        state.value.results shouldBe LoadState.Content(listOf("mars 0", "mars 1"))
    }

    @Test
    fun loadMore_appendsThePages_untilTheEnd() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()

        search.loadMore()
        state.value.isLoadingMore shouldBe true
        settle()
        search.loadMore()
        settle()
        search.loadMore()
        settle()

        state.value.results shouldBe LoadState.Content((0 until 5).map { "moon $it" })
        state.value.endReached shouldBe true
        state.value.isLoadingMore shouldBe false
        requests shouldContainExactly listOf("moon" to 0, "moon" to 2, "moon" to 4)
    }

    @Test
    fun aResultPushedToTheNextPageByANewOne_isListedOnce() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()

        published = 1 // page two now starts with "moon 1" again
        search.loadMore()
        settle()

        state.value.results shouldBe LoadState.Content(listOf("moon 0", "moon 1", "moon 2"))
        state.value.hasMore shouldBe true
    }

    @Test
    fun loadMore_isIgnored_whileASearchRuns() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()
        search.onQueryChange("mars")

        search.loadMore()
        settle()

        requests shouldContainExactly listOf("moon" to 0, "mars" to 0)
        state.value.isLoadingMore shouldBe false
    }

    @Test
    fun aFailedPage_keepsTheResults_andANewQueryClearsItsError() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()
        failing += "moon"

        search.loadMore()
        settle()
        state.value.results shouldBe LoadState.Content(listOf("moon 0", "moon 1"))
        state.value.loadMoreError shouldBe offline

        search.onQueryChange("mars")
        state.value.loadMoreError.shouldBeNull()
    }

    @Test
    fun aNewQuery_cancelsARunningPageLoad() = runTest {
        val search = search()
        search.onQueryChange("moon")
        settle()
        slow["moon"] = CompletableDeferred()
        search.loadMore()
        runCurrent()

        search.onQueryChange("mars")
        state.value.isLoadingMore shouldBe false
        slow.getValue("moon").complete(Unit)
        settle()

        state.value.results shouldBe LoadState.Content(listOf("mars 0", "mars 1"))
    }

    private companion object {
        val SLOWEST_USUAL_LETTER = 400.milliseconds
    }
}