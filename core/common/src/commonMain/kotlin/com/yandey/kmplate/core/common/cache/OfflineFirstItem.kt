package com.yandey.kmplate.core.common.cache

import com.yandey.kmplate.core.common.coroutines.SingleFlight
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrElse
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * One offline-first item (kmp-data-layer, "Offline-first single item"), the counterpart of `Pager.offlineFirst` for a
 * detail screen: the [local] store is the source of truth that the UI observes, and the [remote] source only fills it.
 * It owns no data and needs neither Room nor Ktor; a feature's repository holds one and maps its [DataError]s.
 *
 * - [refreshIfStale] asks the server only when the item isn't stored, or was stored [cacheTtl] ago or longer (measured
 *   with the injected [clock]). A deep link to an item that was never listed works this way.
 * - Concurrent refreshes of one key (two screens, a retry tapped twice) share one request.
 * - A failed request changes nothing stored: a cached item stays, so the screen keeps showing it.
 *
 * Hold it in a `@Single` repository, so every caller shares the single-flight.
 */
class OfflineFirstItem<Key : Any, Item>(
    private val remote: RemoteItemSource<Key, Item>,
    private val local: LocalItemStore<Key, Item>,
    private val cacheTtl: Duration,
    private val clock: Clock,
) {
    private val flight = SingleFlight<Key, EmptyResult<DataError>>()

    /** Loads [key] from the server and stores it, whatever is stored. */
    suspend fun refresh(key: Key): EmptyResult<DataError> = flight.run(key) {
        remote.fetch(key).flatMap { item -> local.save(item, storedAt = clock.now()) }
    }

    /** [refresh], but only when [key] isn't stored or is older than the cache TTL. */
    suspend fun refreshIfStale(key: Key): EmptyResult<DataError> {
        val storedAt = local.storedAt(key).getOrElse { return Result.Failure(it) }
        return if (isFresh(storedAt, cacheTtl, clock)) Result.Success(Unit) else refresh(key)
    }
}

/** The server side of an [OfflineFirstItem]: usually a feature's remote data source, mapped to the stored item. */
fun interface RemoteItemSource<Key : Any, Item> {
    /** The item [key]; a missing one is the source's not-found error (`DataError.Network.NOT_FOUND` for HTTP 404). */
    suspend fun fetch(key: Key): Result<Item, DataError.Remote>
}

/** The device side of an [OfflineFirstItem]: usually a feature's local data source, the one the UI observes. */
interface LocalItemStore<Key : Any, Item> {
    /** When the item [key] was last stored from the server; null when it isn't stored. */
    suspend fun storedAt(key: Key): Result<Instant?, DataError.Local>

    /** Inserts [item], or replaces the stored one, and records [storedAt] with it. */
    suspend fun save(item: Item, storedAt: Instant): EmptyResult<DataError.Local>
}