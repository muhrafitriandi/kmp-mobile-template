package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class MutableClock(var now: Instant = Instant.parse("2026-12-12T10:00:00Z")) : Clock {
    override fun now() = now

    fun advanceBy(duration: Duration) {
        now += duration
    }
}

/** An in-memory store: the list and the state change together, like the transaction of a real store. */
internal class FakePageStore<Key : Any, Item> : LocalPageStore<Key, Item> {
    val items = MutableStateFlow<List<Item>>(emptyList())
    val state = MutableStateFlow<PageState<Key>?>(null)
    var failure: DataError.Local? = null

    override fun observeItems(): Flow<List<Item>> = items

    override fun observePageState(): Flow<PageState<Key>?> = state

    override suspend fun pageState(): Result<PageState<Key>?, DataError.Local> = failure?.let { Result.Failure(it) } ?: Result.Success(state.value)

    override suspend fun replaceAll(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local> = write(items, state)

    override suspend fun append(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local> = write(this.items.value + items, state)

    private fun write(all: List<Item>, newState: PageState<Key>): EmptyResult<DataError.Local> {
        failure?.let { return Result.Failure(it) }
        items.value = all
        state.value = newState
        return Result.Success(Unit)
    }
}

/** Offset keys over the numbers 1..[total], like the Spaceflight News API. */
internal class OffsetSource(
    private val total: Int,
    private val pageSize: Int,
) : RemotePageSource<Int, Int> {
    val requestedKeys = mutableListOf<Int>()
    var failure: DataError.Remote? = null

    /** When set, every fetch waits for it: lets a test hold a request in flight. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun fetch(key: Int): Result<Page<Int, Int>, DataError.Remote> {
        requestedKeys += key
        gate?.await()
        failure?.let { return Result.Failure(it) }
        val items = (key + 1..minOf(key + pageSize, total)).toList()
        return Result.Success(Page(items, nextKey = (key + items.size).takeIf { it < total }))
    }
}

/** Cursor keys: each page names the next one, in [pages] order; the cursor of page one is "first". */
internal class CursorSource(private val pages: Map<String, Page<String, String>>) : RemotePageSource<String, String> {
    val requestedKeys = mutableListOf<String>()

    override suspend fun fetch(key: String): Result<Page<String, String>, DataError.Remote> {
        requestedKeys += key
        return pages[key]?.let { Result.Success(it) } ?: Result.Failure(DataError.Network.NOT_FOUND)
    }
}