package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.cache.isFresh
import com.yandey.kmplate.core.common.coroutines.SingleFlight
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrElse
import com.yandey.kmplate.core.common.result.getOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Every [Pager]: the [local] store is what the UI observes, and the [remote] source only fills it. The store is the only
 * difference between an offline-first pager and an online one, so the rules below hold for both.
 *
 * - Refresh and load-more run one at a time, so a load-more can't append to a list a refresh is replacing.
 * - Concurrent [refresh] calls (two screens, a double pull) share one request.
 * - [refreshIfStale] trusts page one for [cacheTtl] after it was loaded, measured with the injected [clock].
 * - A page with no items, or one whose next key is the key just loaded, ends the list: paging can't loop on a bad server.
 */
internal class StoredPager<Key : Any, Item>(
    private val remote: RemotePageSource<Key, Item>,
    private val local: LocalPageStore<Key, Item>,
    private val firstKey: Key,
    private val cacheTtl: Duration,
    private val clock: Clock,
) : Pager<Item, DataError> {
    private val mutex = Mutex()
    private val refreshFlight = SingleFlight<Unit, EmptyResult<DataError>>()

    override val data: Flow<PagedData<Item>> = combine(local.observeItems(), local.observePageState()) { items, state ->
        PagedData(items, endReached = state != null && state.nextKey == null)
    }.distinctUntilChanged()

    override suspend fun refresh(): EmptyResult<DataError> = refreshFlight.run(Unit) { mutex.withLock { loadFirstPage() } }

    override suspend fun refreshIfStale(): EmptyResult<DataError> = mutex.withLock {
        if (isFresh(local.pageState().getOrNull()?.refreshedAt, cacheTtl, clock)) Result.Success(Unit) else loadFirstPage()
    }

    override suspend fun loadNextPage(): EmptyResult<DataError> = mutex.withLock {
        val state = local.pageState().getOrElse { return@withLock Result.Failure(it) } ?: return@withLock loadFirstPage()
        val key = state.nextKey ?: return@withLock Result.Success(Unit)
        remote.fetch(key).flatMap { page -> local.append(page.items, state.copy(nextKey = page.nextKeyAfter(key))) }
    }

    private suspend fun loadFirstPage(): EmptyResult<DataError> = remote.fetch(firstKey).flatMap { page ->
        local.replaceAll(page.items, PageState(nextKey = page.nextKeyAfter(firstKey), refreshedAt = clock.now()))
    }

    private fun Page<Key, Item>.nextKeyAfter(key: Key): Key? = nextKey.takeIf { items.isNotEmpty() && it != key }
}