package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * One page from the server: the [items] to store and the key of the page after it, null on the last page.
 *
 * [Key] is the page-key strategy of the API: an `Int` offset, an `Int` page number or a `String` cursor. The
 * [RemotePageSource] works out [nextKey] from the response, so the pager never does arithmetic on keys.
 *
 * @property items The items, mapped for storage.
 * @property nextKey The key of the next page, or null on the last page.
 */
data class Page<Key : Any, Item>(
    val items: List<Item>,
    val nextKey: Key?,
)

/** The same page with each item mapped, e.g. a domain page of search results to UI models. */
inline fun <Key : Any, Item, R> Page<Key, Item>.mapItems(transform: (Item) -> R): Page<Key, R> = Page(items.map(transform), nextKey)

/**
 * The stored paging position: where the next page starts (null when the end is reached) and when page one was last loaded.
 *
 * @property nextKey Where the next page starts, or null at the end.
 * @property refreshedAt When page one was last loaded.
 */
data class PageState<Key : Any>(
    val nextKey: Key?,
    val refreshedAt: Instant,
)

/** The server side of a [Pager]: usually a feature's remote data source, mapped to the items the pager keeps. */
fun interface RemotePageSource<Key : Any, Item> {
    /** The page that starts at [key]. How many items it has is up to the source. */
    suspend fun fetch(key: Key): Result<Page<Key, Item>, DataError.Remote>
}

/**
 * The device side of an offline-first [Pager]: usually a feature's local data source. The items are what the UI observes,
 * so the store is the single source of truth. [replaceAll] and [append] write the items and the [PageState] in one
 * transaction: a crash between the two would leave a key that points past (or before) the stored list.
 */
interface LocalPageStore<Key : Any, Item> {
    /** Every stored item, in order. */
    fun observeItems(): Flow<List<Item>>

    /** The stored [PageState]; null before the first successful refresh. */
    fun observePageState(): Flow<PageState<Key>?>

    /** Null before the first successful refresh. */
    suspend fun pageState(): Result<PageState<Key>?, DataError.Local>

    /** Page one of a refresh: the stored items become exactly [items], with [state]. */
    suspend fun replaceAll(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local>

    /** A further page: [items] go after the stored ones, with [state]. */
    suspend fun append(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local>
}