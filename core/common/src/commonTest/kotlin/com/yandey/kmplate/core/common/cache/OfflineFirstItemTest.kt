package com.yandey.kmplate.core.common.cache

import com.yandey.kmplate.core.common.paging.MutableClock
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstItemTest {
    private val clock = MutableClock()
    private val remote = FakeItemSource()
    private val store = FakeItemStore()
    private val item = OfflineFirstItem(remote, store, cacheTtl = 15.minutes, clock = clock)

    @Test
    fun anItemNeverStored_isLoadedAndStoredWithTheTime() = runTest {
        item.refreshIfStale(7) shouldBe Result.Success(Unit)

        store.items shouldBe mapOf(7 to ("item 7" to clock.now))
        remote.requested shouldBe listOf(7)
    }

    @Test
    fun aFreshItem_makesNoCall_untilItsTtlHasPassed() = runTest {
        item.refresh(7)
        clock.advanceBy(14.minutes + 59.seconds)
        item.refreshIfStale(7)
        remote.requested shouldBe listOf(7)

        clock.advanceBy(1.seconds)
        item.refreshIfStale(7)
        remote.requested shouldBe listOf(7, 7)
    }

    @Test
    fun anItemStoredInTheFuture_isStale_soAClockThatWentBackCantKeepItForever() = runTest {
        store.items[7] = "item 7" to clock.now + 1.minutes

        item.refreshIfStale(7)

        remote.requested shouldBe listOf(7)
    }

    @Test
    fun refresh_asksTheServerEvenForAFreshItem() = runTest {
        item.refresh(7)
        item.refresh(7)

        remote.requested shouldBe listOf(7, 7)
    }

    @Test
    fun aFailedRequest_keepsTheStoredItem_andReturnsTheError() = runTest {
        store.items[7] = "old 7" to Instant.DISTANT_PAST
        remote.failure = DataError.Network.NOT_FOUND

        item.refreshIfStale(7) shouldBe Result.Failure(DataError.Network.NOT_FOUND)

        store.items[7]?.first shouldBe "old 7"
    }

    @Test
    fun aStoreThatCantBeRead_failsWithoutACall() = runTest {
        store.readFailure = DataError.Local.UNKNOWN

        item.refreshIfStale(7) shouldBe Result.Failure(DataError.Local.UNKNOWN)

        remote.requested shouldBe emptyList()
    }

    @Test
    fun concurrentRefreshesOfOneKey_shareOneRequest_otherKeysDont() = runTest {
        remote.gate = CompletableDeferred()
        val first = async { item.refresh(7) }
        val second = async { item.refreshIfStale(7) }
        val other = async { item.refresh(8) }
        runCurrent()
        remote.gate?.complete(Unit)

        listOf(first.await(), second.await(), other.await()) shouldBe List(3) { Result.Success(Unit) }
        remote.requested.sorted() shouldBe listOf(7, 8)
    }
}

private class FakeItemSource : RemoteItemSource<Int, String> {
    val requested = mutableListOf<Int>()
    var failure: DataError.Remote? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun fetch(key: Int): Result<String, DataError.Remote> {
        requested += key
        gate?.await()
        return failure?.let { Result.Failure(it) } ?: Result.Success("item $key")
    }
}

private class FakeItemStore : LocalItemStore<Int, String> {
    val items = mutableMapOf<Int, Pair<String, Instant>>()
    var readFailure: DataError.Local? = null

    override suspend fun storedAt(key: Int): Result<Instant?, DataError.Local> = readFailure?.let { Result.Failure(it) } ?: Result.Success(items[key]?.second)

    override suspend fun save(item: String, storedAt: Instant): EmptyResult<DataError.Local> {
        items[item.removePrefix("item ").toInt()] = item to storedAt
        return Result.Success(Unit)
    }
}