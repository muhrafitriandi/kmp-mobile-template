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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Offline-first paging (kmp-data-layer, "Offline-first pagination"): the [local] store is the source of truth and the
 * [remote] source only fills it. The pager owns no data and needs neither Room nor Ktor; a feature's repository holds
 * one and maps its [DataError]s to the feature's error type.
 *
 * - Refresh and load-more run one at a time, so a load-more can't append to a list a refresh is replacing.
 * - Concurrent [refresh] calls (two screens, a double pull) share one request.
 * - [refreshIfStale] trusts page one for [cacheTtl] after it was loaded, measured with the injected [clock].
 * - A page with no items, or one whose next key is the key just loaded, ends the list: paging can't loop on a bad server.
 *
 * Hold it in a `@Single` repository: the lock only works while every caller shares one pager.
 */
public class OfflineFirstPager<Key : Any, Item>(
    private val remote: RemotePageSource<Key, Item>,
    private val local: LocalPageStore<Key, Item>,
    private val firstKey: Key,
    private val pageSize: Int,
    private val cacheTtl: Duration,
    private val clock: Clock,
) {
    init {
        require(pageSize > 0) { "pageSize must be positive, was $pageSize" }
    }

    private val mutex = Mutex()
    private val refreshFlight = SingleFlight<Unit, EmptyResult<DataError>>()

    /** True once the last page is stored; false before the first refresh. */
    public fun observeEndReached(): Flow<Boolean> = local.observePageState().map { it != null && it.nextKey == null }.distinctUntilChanged()

    /** Loads page one and replaces everything stored. */
    public suspend fun refresh(): EmptyResult<DataError> = refreshFlight.run(Unit) { mutex.withLock { loadFirstPage() } }

    /** Loads page one only when it is older than the cache TTL or was never loaded. */
    public suspend fun refreshIfStale(): EmptyResult<DataError> = mutex.withLock {
        if (isFresh(local.pageState().getOrNull()?.refreshedAt, cacheTtl, clock)) Result.Success(Unit) else loadFirstPage()
    }

    /** Appends the page at the stored key. Loads page one when nothing is stored yet; makes no call at the end. */
    public suspend fun loadNextPage(): EmptyResult<DataError> = mutex.withLock {
        val state = local.pageState().getOrElse { return@withLock Result.Failure(it) } ?: return@withLock loadFirstPage()
        val key = state.nextKey ?: return@withLock Result.Success(Unit)
        remote.fetch(key, pageSize).flatMap { page -> local.append(page.items, state.copy(nextKey = page.nextKeyAfter(key))) }
    }

    private suspend fun loadFirstPage(): EmptyResult<DataError> = remote.fetch(firstKey, pageSize).flatMap { page ->
        local.replaceAll(page.items, PageState(nextKey = page.nextKeyAfter(firstKey), refreshedAt = clock.now()))
    }

    private fun Page<Key, Item>.nextKeyAfter(key: Key): Key? = nextKey.takeIf { items.isNotEmpty() && it != key }
}