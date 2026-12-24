package com.yandey.kmplate.core.presentation.search

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * Random typing, pauses, page loads and retries against a server that answers after a random time (ADR 0028), in virtual
 * time. Whatever the order, once things settle only the last query's results are shown, its pages in order.
 */
class PagedSearchPropertyTest {
    private val actions: Arb<Action> = Arb.choice(
        Arb.element("", " ", "  ", "moon", " moon ", "mars", "mars ", "none", "fail").map { Action.Type(it) },
        Arb.long(0L..2 * SEARCH_DEBOUNCE.inWholeMilliseconds).map { Action.Wait(it) },
        Arb.constant(Action.LoadMore),
        Arb.constant(Action.Retry),
    )

    @Test
    fun whateverTheUserDoes_theLastQuerysResultsLand_withItsPagesInOrder() = runTest {
        checkAll(Arb.list(actions, 1..30), Arb.list(Arb.int(0..500), 1..10)) { script, answerTimes ->
            val run = SearchRun(this@runTest, answerTimes)
            script.forEach { run.perform(it) }
            run.settle()

            val state = run.state.value
            val query = state.query.trim()
            state.query shouldBe script.filterIsInstance<Action.Type>().lastOrNull()?.query.orEmpty()
            state.isSearching shouldBe false
            state.isLoadingMore shouldBe false
            run.requests.forEach { (asked, _) -> (asked.isNotEmpty() && asked == asked.trim()) shouldBe true }
            when {
                query.isEmpty() -> state shouldBe SearchState(query = state.query)

                query == "fail" -> state.results shouldBe LoadState.Error(OFFLINE)

                query == "none" -> state.results shouldBe LoadState.Empty

                else -> {
                    val shown = (state.results as LoadState.Content).value
                    shown.size shouldBeIn listOf(2, 4, 5)
                    shown shouldBe List(shown.size) { "$query $it" }
                    state.endReached shouldBe (shown.size == 5)
                }
            }
        }
    }

    private sealed interface Action {
        data class Type(val query: String) : Action

        data class Wait(val millis: Long) : Action

        data object LoadMore : Action

        data object Retry : Action
    }

    /** One user's session: every query has 5 results, 2 per page; "none" has none; "fail" fails. */
    private class SearchRun(
        private val test: TestScope,
        private val answerTimes: List<Int>,
    ) {
        val state = MutableStateFlow(SearchState<String>())
        val requests = mutableListOf<Pair<String, Int>>()

        private val search = PagedSearch<Int, String, DataError>(
            scope = test.backgroundScope,
            firstKey = 0,
            state = { state.value },
            update = { change -> state.update(change) },
            itemKey = { it },
            toMessage = { OFFLINE },
        ) { query, offset ->
            requests += query to offset
            delay(answerTimes[requests.size % answerTimes.size].milliseconds)
            when (query) {
                "fail" -> Result.Failure(DataError.Network.NO_INTERNET)

                "none" -> Result.Success(Page(emptyList(), nextKey = null))

                else -> {
                    val items = (offset until minOf(offset + 2, 5)).map { "$query $it" }
                    Result.Success(Page(items, nextKey = (offset + 2).takeIf { it < 5 }))
                }
            }
        }

        fun perform(action: Action) {
            when (action) {
                is Action.Type -> search.onQueryChange(action.query)
                is Action.Wait -> test.advanceTimeBy(action.millis.milliseconds)
                Action.LoadMore -> search.loadMore()
                Action.Retry -> search.retry()
            }
            test.runCurrent()
        }

        // advanceUntilIdle doesn't run backgroundScope work: far past every debounce and answer, then everything due.
        fun settle() {
            test.advanceTimeBy(1.minutes)
            test.runCurrent()
        }
    }

    private companion object {
        val OFFLINE = UiText.Dynamic("Offline")
    }
}