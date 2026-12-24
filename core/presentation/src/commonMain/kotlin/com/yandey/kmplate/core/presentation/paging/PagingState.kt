package com.yandey.kmplate.core.presentation.paging

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.common.paging.PagedData
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.state.withLocalRows
import com.yandey.kmplate.core.presentation.state.withRefresh
import com.yandey.kmplate.core.presentation.text.UiText

/**
 * A paged list in a screen's UiState, kept up to date by [PagedList]. The items are the main content (ADR 0011); refresh
 * and load more are flags over them, never a state of their own. The flags fit [PagedLazyColumn].
 *
 * @property items The items of every loaded page: loading until there are some, then content, empty or an error.
 * @property isRefreshing A refresh runs, the user's or the screen's own. Over items nothing shows it: see [isPullRefreshing].
 * @property isPullRefreshing The user pulled the list down, and that refresh still runs: the only one with an indicator.
 * @property isLoadingMore The next page is loading.
 * @property endReached The server has no more pages.
 * @property loadMoreError A further page failed to load: the items stay, and their footer offers a retry.
 */
@Immutable
data class PagingState<Item>(
    val items: LoadState<List<Item>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val isPullRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val loadMoreError: UiText? = null,
) {
    /** Another page exists: something is listed and the end isn't reached. */
    val hasMore: Boolean get() = !items.contentOrNull().isNullOrEmpty() && !endReached

    /** The stored pages aren't read yet and nothing downloads: there is nothing to draw, for a moment. */
    val isReadingCache: Boolean get() = items == LoadState.Loading && !isRefreshing
}

/** The pager's items arrived: they replace whatever was shown; none leave the decision to the refresh. */
internal fun <Item> PagingState<Item>.withData(data: PagedData<Item>): PagingState<Item> = copy(
    items = items.withLocalRows(data.items, refreshing = isRefreshing),
    endReached = data.endReached,
)

/** A refresh starts (loading unless items are shown) or ends after its items were read (nothing arrived: empty). */
internal fun <Item> PagingState<Item>.refreshing(busy: Boolean): PagingState<Item> = copy(
    items = items.withRefresh(busy),
    isRefreshing = busy,
    isPullRefreshing = isPullRefreshing && busy,
    loadMoreError = loadMoreError.takeUnless { busy },
)

/** The user asked for a refresh: over items the pull indicator shows until it ends; without any, the skeleton does. */
internal fun <Item> PagingState<Item>.refreshRequested(): PagingState<Item> = copy(isPullRefreshing = items is LoadState.Content)