package com.yandey.kmplate.core.presentation.search

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.state.loadStateOf
import com.yandey.kmplate.core.presentation.state.withRefresh
import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * How long a search waits for the user to stop typing before it asks the server. Typing on a phone leaves 200 to 400 ms between
 * two letters: a shorter wait sends a request for many of them, and each is cancelled by the next letter.
 */
val SEARCH_DEBOUNCE: Duration = 500.milliseconds

/**
 * A search in a screen's UiState, run by [PagedSearch] (kmp-presentation-mvi, "Search").
 *
 * @property query What the user typed, as typed: the search field shows it.
 * @property results The results of [query]: loading until its first page arrives, then content, empty or an error.
 *   While a new query loads, the previous query's results stay shown.
 * @property isSearching A search for [query] is waiting for typing to pause or running.
 * @property isLoadingMore The next page of results is loading.
 * @property endReached The server has no more results for [query].
 * @property loadMoreError A further page failed to load: the results stay, and their footer offers a retry.
 */
@Immutable
data class SearchState<Item>(
    val query: String = "",
    val results: LoadState<List<Item>> = LoadState.Loading,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val loadMoreError: UiText? = null,
) {
    /** Something is typed: the screen shows [results] in place of its usual content. */
    val isActive: Boolean get() = query.isNotBlank()

    /** Another page of results exists. */
    val hasMore: Boolean get() = !results.contentOrNull().isNullOrEmpty() && !endReached
}

/**
 * Runs a paged server search for a ViewModel whose UiState holds a [SearchState]. Create it in the ViewModel and pass the
 * screen's events on to [onQueryChange], [loadMore] and [retry]:
 *
 * ```
 * private val search = PagedSearch(
 *     scope = viewModelScope,
 *     firstKey = 0,
 *     state = { state.value.search },
 *     update = { change -> updateState { copy(search = change(search)) } },
 *     itemKey = { it.id },
 *     toMessage = { it.toMessage() },
 * ) { query, offset -> searchArticles(query, offset).map { page -> page.mapItems { it.toUiModel() } } }
 * ```
 *
 * A query is searched [debounce] after the last keystroke. A new query cancels the search or page load still running
 * for the old one (a network log shows it as "Canceled"), so only the latest query's results land, and the old results stay shown until then. A blank query asks
 * nothing and clears the results. A result the server moved to a later page, because a new one was published meanwhile, is
 * listed once: a lazy list crashes on two items with the same key. Results aren't cached: [fetch] is a plain server call. Call the functions on the main
 * thread (from `onEvent`).
 *
 * @param firstKey the key of the first page of every query
 * @param state reads the current [SearchState]
 * @param update changes it in the ViewModel's state
 * @param itemKey what identifies a result, as for the list's `key`
 * @param toMessage the error's mapper, for the error screen and the load-more footer
 * @param debounce how long typing has to pause; longer for a search that is slow or costs money
 * @param fetch the page of results for a trimmed, non-blank query that starts at a key
 */
class PagedSearch<Key : Any, Item, E : Error>(
    private val scope: CoroutineScope,
    private val firstKey: Key,
    private val state: () -> SearchState<Item>,
    private val update: ((SearchState<Item>) -> SearchState<Item>) -> Unit,
    private val itemKey: (Item) -> Any,
    private val toMessage: (E) -> UiText,
    private val debounce: Duration = SEARCH_DEBOUNCE,
    private val fetch: suspend (query: String, key: Key) -> Result<Page<Key, Item>, E>,
) {
    // The running search or page load; only one runs at a time, and a new query cancels it.
    private var job: Job? = null
    private var nextKey: Key? = null

    /** The user typed: the field shows [query] now, and its search starts once typing pauses. */
    fun onQueryChange(query: String) {
        val searched = state().query.trim()
        update { it.copy(query = query) }
        // Only spaces around the same words: the same search, which keeps running or keeps its results.
        if (query.trim() != searched) search(query.trim(), wait = debounce)
    }

    /** Searches the current query again, right away: the error screen's retry. */
    fun retry() {
        search(state().query.trim(), wait = Duration.ZERO)
    }

    /** Loads the next page of results, unless a search or a page load runs or there is none. Also the footer's retry. */
    fun loadMore() {
        val key = nextKey
        if (job?.isActive == true || key == null || !state().hasMore) return
        val query = state().query.trim()
        update { it.copy(isLoadingMore = true, loadMoreError = null) }
        job = scope.launch {
            val result = fetch(query, key)
            if (query != state().query.trim()) return@launch
            when (result) {
                is Result.Success -> {
                    nextKey = result.data.nextKey
                    update { current ->
                        val results = (current.results.contentOrNull().orEmpty() + result.data.items).distinctBy(itemKey)
                        current.copy(results = LoadState.Content(results), endReached = nextKey == null, isLoadingMore = false)
                    }
                }

                is Result.Failure -> update { it.copy(loadMoreError = toMessage(result.error), isLoadingMore = false) }
            }
        }
    }

    // The flags are set here, never in a `finally`: a cancelled job's cleanup would run after the next search has started.
    private fun search(query: String, wait: Duration) {
        job?.cancel()
        nextKey = null
        if (query.isEmpty()) {
            job = null
            update { SearchState(query = it.query) }
            return
        }
        // The previous query's results stay while this one loads; with none shown, the skeleton.
        update { it.copy(results = it.results.withRefresh(busy = true), isSearching = true, isLoadingMore = false, loadMoreError = null) }
        job = scope.launch {
            delay(wait)
            val result = fetch(query, firstKey)
            // Cancellation already stops an outdated search; this also drops a result that returned without suspending again.
            if (query != state().query.trim()) return@launch
            when (result) {
                is Result.Success -> {
                    nextKey = result.data.nextKey
                    update {
                        it.copy(results = loadStateOf(result.data.items.distinctBy(itemKey)) { items -> items.isEmpty() }, endReached = nextKey == null, isSearching = false)
                    }
                }

                // The results shown belong to another query, so a failure is the error screen, not a message over them.
                is Result.Failure -> update { it.copy(results = LoadState.Error(toMessage(result.error)), isSearching = false) }
            }
        }
    }
}