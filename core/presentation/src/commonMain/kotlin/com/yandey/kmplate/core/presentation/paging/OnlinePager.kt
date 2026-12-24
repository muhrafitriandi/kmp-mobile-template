package com.yandey.kmplate.core.presentation.paging

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.state.loadStateOf
import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * A list paged straight from the server, in a screen's UiState and run by [OnlinePager]. Its flags fit [PagedLazyColumn].
 *
 * @property items The pages loaded so far: loading until the first one arrives, then content, empty or an error.
 * @property isRefreshing Page one is loading again over [items]: the pull indicator.
 * @property isLoadingMore The next page is loading.
 * @property endReached The server has no more pages.
 * @property loadMoreError A further page failed to load: the items stay, and their footer offers a retry.
 */
@Immutable
data class OnlinePagingState<Item>(
    val items: LoadState<List<Item>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val loadMoreError: UiText? = null,
)

/**
 * Pages a list straight from the server for a ViewModel whose UiState holds an [OnlinePagingState]. Nothing is stored: the
 * pages live as long as the ViewModel (they survive a rotation, not a closed screen or process death), and offline there
 * is nothing to show. For a list that should open offline, use `OfflineFirstPager`.
 *
 * - Page one and a further page never load together: [refresh] cancels a running [loadMore], and [loadMore] waits its turn.
 * - An item the server moved to a later page while the user scrolled isn't listed twice ([itemKey]).
 * - A failed [refresh] keeps the items shown and tells [onRefreshFailed]; with none shown it is the error state.
 *
 * Call the functions on the main thread (from `onEvent`).
 *
 * @param firstKey the key of page one
 * @param state reads the current [OnlinePagingState]
 * @param update changes it in the ViewModel's state
 * @param itemKey what identifies an item, as for the list's `key`
 * @param toMessage the error's mapper, for the error state, the load-more footer and [onRefreshFailed]
 * @param onRefreshFailed shows the message over the items, usually `UserMessageController::post`
 * @param fetch the page that starts at a key
 */
class OnlinePager<Key : Any, Item, E : Error>(
    private val scope: CoroutineScope,
    private val firstKey: Key,
    private val state: () -> OnlinePagingState<Item>,
    private val update: ((OnlinePagingState<Item>) -> OnlinePagingState<Item>) -> Unit,
    private val itemKey: (Item) -> Any,
    private val toMessage: (E) -> UiText,
    private val onRefreshFailed: (UiText) -> Unit,
    private val fetch: suspend (key: Key) -> Result<Page<Key, Item>, E>,
) {
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var nextKey: Key? = null

    /** Loads page one: the first load, the error state's retry and the pull. Ignored while it already runs. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        loadMoreJob?.cancel()
        update { current ->
            val hasItems = current.items is LoadState.Content
            current.copy(items = if (hasItems) current.items else LoadState.Loading, isRefreshing = hasItems, isLoadingMore = false)
        }
        refreshJob = scope.launch {
            when (val result = fetch(firstKey)) {
                is Result.Success -> showFirstPage(result.data)
                is Result.Failure -> showRefreshError(toMessage(result.error))
            }
        }
    }

    /** Loads the next page, unless a load runs or there is none. Also the footer's retry. */
    fun loadMore() {
        val key = nextKey
        if (key == null || refreshJob?.isActive == true || loadMoreJob?.isActive == true) return
        update { it.copy(isLoadingMore = true, loadMoreError = null) }
        loadMoreJob = scope.launch {
            val result = fetch(key)
            ensureActive() // a refresh cancelled this page, and it returned without suspending again
            when (result) {
                is Result.Success -> append(result.data, key)
                is Result.Failure -> update { it.copy(isLoadingMore = false, loadMoreError = toMessage(result.error)) }
            }
        }
    }

    private fun showFirstPage(page: Page<Key, Item>) {
        nextKey = page.nextKeyAfter(firstKey)
        update { OnlinePagingState(items = loadStateOf(page.items.distinctBy(itemKey)) { it.isEmpty() }, endReached = nextKey == null) }
    }

    private fun showRefreshError(message: UiText) {
        val hasItems = state().items is LoadState.Content
        update { it.copy(items = if (hasItems) it.items else LoadState.Error(message), isRefreshing = false) }
        if (hasItems) onRefreshFailed(message)
    }

    private fun append(page: Page<Key, Item>, key: Key) {
        nextKey = page.nextKeyAfter(key)
        update { current ->
            val items = (current.items.contentOrNull().orEmpty() + page.items).distinctBy(itemKey)
            current.copy(items = LoadState.Content(items), isLoadingMore = false, endReached = nextKey == null)
        }
    }

    // A page that points at itself ends the list: paging can't loop on a bad server.
    private fun Page<Key, Item>.nextKeyAfter(key: Key): Key? = nextKey.takeIf { it != key }
}