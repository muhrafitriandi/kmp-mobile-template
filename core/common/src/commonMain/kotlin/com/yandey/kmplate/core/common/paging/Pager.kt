package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.mapError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A list that loads page by page (kmp-data-layer, "Paging"). A repository makes one with [offlineFirst] or [online] and
 * maps it to the domain ([map], [mapError]); a ViewModel shows it with `bindPager`. Only the repository knows which it is.
 *
 * | | [offlineFirst] | [online] |
 * | --- | --- | --- |
 * | Pages are kept | in the feature's store (Room) | in memory |
 * | Opened offline | the stored list | an error with retry |
 * | The repository | holds one and hands it to every caller | makes a new one for every caller |
 */
interface Pager<Item, E : Error> {
    /** The pages loaded so far, then every change. Starts with what is there now, which may be nothing; never fails. */
    val data: Flow<PagedData<Item>>

    /** Loads page one again; it replaces every loaded page. */
    suspend fun refresh(): EmptyResult<E>

    /** [refresh], but only when nothing was loaded yet or, offline-first, when page one is older than the cache lifetime. */
    suspend fun refreshIfStale(): EmptyResult<E>

    /** Appends the next page. Loads page one when nothing was loaded yet; makes no call at the end. */
    suspend fun loadNextPage(): EmptyResult<E>

    /** The two kinds of pager. */
    companion object {
        /**
         * Pages are stored on the device through [local], which the UI observes; the server only fills it. Hold one in a
         * `@Single` repository: refresh and load-more run one at a time only while every caller shares the pager.
         *
         * @param firstKey the key of page one
         * @param cacheTtl how long page one counts as fresh
         */
        fun <Key : Any, Item> offlineFirst(
            remote: RemotePageSource<Key, Item>,
            local: LocalPageStore<Key, Item>,
            firstKey: Key,
            cacheTtl: Duration,
            clock: Clock,
        ): Pager<Item, DataError> = StoredPager(remote, local, firstKey, cacheTtl, clock)

        /**
         * Pages are kept in memory for as long as the pager is, so make a new one for every screen: the pages go away
         * with its ViewModel. Loaded pages never get old by themselves; only a refresh replaces them.
         *
         * @param firstKey the key of page one
         * @param itemKey what identifies an item, as for the list's `key`: one the server moved to a later page is listed once
         */
        fun <Key : Any, Item> online(
            firstKey: Key,
            itemKey: (Item) -> Any,
            remote: RemotePageSource<Key, Item>,
        ): Pager<Item, DataError> = StoredPager(remote, InMemoryPageStore(itemKey), firstKey, cacheTtl = Duration.INFINITE, clock = StoppedClock)
    }
}

/**
 * What a [Pager] has loaded.
 *
 * @property items The items of every loaded page, in order.
 * @property endReached The last page is loaded; false before the first one is.
 */
data class PagedData<Item>(
    val items: List<Item>,
    val endReached: Boolean,
)

/** The same pages with each item mapped, e.g. stored rows to domain models. */
fun <Item, R, E : Error> Pager<Item, E>.map(transform: (Item) -> R): Pager<R, E> = MappedPager(this, { items -> items.map(transform) }, { it })

/** The same pages without the items [predicate] rejects. */
fun <Item, E : Error> Pager<Item, E>.filter(predicate: (Item) -> Boolean): Pager<Item, E> = MappedPager(this, { items -> items.filter(predicate) }, { it })

/** The same pages with the error of a failed load mapped, e.g. to the feature's error type. */
fun <Item, E : Error, F : Error> Pager<Item, E>.mapError(transform: (E) -> F): Pager<Item, F> = MappedPager(this, { it }, transform)

private class MappedPager<T, R, E : Error, F : Error>(
    private val source: Pager<T, E>,
    transformItems: (List<T>) -> List<R>,
    private val transformError: (E) -> F,
) : Pager<R, F> {
    override val data: Flow<PagedData<R>> = source.data.map { PagedData(transformItems(it.items), it.endReached) }.distinctUntilChanged()

    override suspend fun refresh(): EmptyResult<F> = source.refresh().mapError(transformError)

    override suspend fun refreshIfStale(): EmptyResult<F> = source.refreshIfStale().mapError(transformError)

    override suspend fun loadNextPage(): EmptyResult<F> = source.loadNextPage().mapError(transformError)
}

/** An online pager has no cache lifetime, so it needs no real time. */
private object StoppedClock : Clock {
    override fun now(): Instant = Instant.fromEpochSeconds(0)
}