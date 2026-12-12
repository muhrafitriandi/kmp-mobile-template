package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstPagerTest {
    private val clock = MutableClock()
    private val offsets = OffsetSource(total = 45)
    private val store = FakePageStore<Int, Int>()
    private val pager = OfflineFirstPager(offsets, store, firstKey = 0, pageSize = 20, cacheTtl = 15.minutes, clock = clock)

    @Test
    fun offsetKeys_refreshThenLoadMore_appendUntilTheEnd_thenMakeNoCall() = runTest {
        pager.refresh() shouldBe Result.Success(Unit)
        pager.observeEndReached().first() shouldBe false

        pager.loadNextPage() shouldBe Result.Success(Unit)
        pager.loadNextPage() shouldBe Result.Success(Unit)
        pager.loadNextPage() shouldBe Result.Success(Unit)

        store.items.value shouldBe (1..45).toList()
        offsets.requestedKeys shouldBe listOf(0, 20, 40)
        pager.observeEndReached().first() shouldBe true
    }

    @Test
    fun cursorKeys_followTheCursorTheServerReturns() = runTest {
        val cursors = CursorSource(
            mapOf(
                "first" to Page(listOf("a", "b"), nextKey = "x7"),
                "x7" to Page(listOf("c", "d"), nextKey = "q2"),
                "q2" to Page(listOf("e"), nextKey = null),
            ),
        )
        val cursorStore = FakePageStore<String, String>()
        val cursorPager = OfflineFirstPager(cursors, cursorStore, firstKey = "first", pageSize = 2, cacheTtl = 15.minutes, clock = clock)

        cursorPager.refresh()
        cursorPager.loadNextPage()
        cursorPager.loadNextPage()
        cursorPager.loadNextPage()

        cursorStore.items.value shouldBe listOf("a", "b", "c", "d", "e")
        cursors.requestedKeys shouldBe listOf("first", "x7", "q2")
        cursorPager.observeEndReached().first() shouldBe true
    }

    @Test
    fun refresh_replacesEverything_andStampsTheTime_whileLoadMoreKeepsTheStamp() = runTest {
        store.items.value = listOf(99)

        pager.refresh()
        val refreshedAt = clock.now()
        clock.advanceBy(1.minutes)
        pager.loadNextPage()

        store.items.value shouldBe (1..40).toList()
        store.state.value shouldBe PageState(nextKey = 40, refreshedAt = refreshedAt)
    }

    @Test
    fun loadNextPage_beforeAnyRefresh_loadsPageOne() = runTest {
        pager.loadNextPage()

        store.items.value shouldBe (1..20).toList()
        offsets.requestedKeys shouldBe listOf(0)
    }

    @Test
    fun refreshIfStale_loadsWhenNeverLoaded_skipsWhileFresh_andLoadsOnceTheTtlPasses() = runTest {
        pager.refreshIfStale()
        clock.advanceBy(14.minutes + 59.seconds)
        pager.refreshIfStale()
        clock.advanceBy(1.seconds)
        pager.refreshIfStale()

        offsets.requestedKeys shouldBe listOf(0, 0)
    }

    @Test
    fun concurrentRefreshes_shareOneRequest() = runTest {
        offsets.gate = CompletableDeferred()
        val first = async { pager.refresh() }
        val second = async { pager.refresh() }
        runCurrent()

        offsets.gate?.complete(Unit)

        first.await() shouldBe Result.Success(Unit)
        second.await() shouldBe Result.Success(Unit)
        offsets.requestedKeys shouldBe listOf(0)
    }

    @Test
    fun loadMore_waitsForARunningRefresh_andAppendsAfterTheNewPageOne() = runTest {
        pager.refresh()
        pager.loadNextPage()
        offsets.gate = CompletableDeferred()
        val refresh = async { pager.refresh() }
        runCurrent()
        val loadMore = async { pager.loadNextPage() }
        runCurrent()

        offsets.requestedKeys shouldBe listOf(0, 20, 0) // the load-more has not asked yet
        offsets.gate?.complete(Unit)
        refresh.await()
        loadMore.await()

        offsets.requestedKeys shouldBe listOf(0, 20, 0, 20)
        store.items.value shouldBe (1..40).toList()
    }

    @Test
    fun aRemoteFailure_isReturned_andLeavesTheStoreAsItWas() = runTest {
        pager.refresh()
        offsets.failure = DataError.Network.NO_INTERNET

        pager.loadNextPage() shouldBe Result.Failure(DataError.Network.NO_INTERNET)
        pager.refresh() shouldBe Result.Failure(DataError.Network.NO_INTERNET)

        store.items.value shouldBe (1..20).toList()
        store.state.value?.nextKey shouldBe 20
    }

    @Test
    fun aStoreFailure_isReturned_withoutCallingTheServerForMore() = runTest {
        pager.refresh()
        store.failure = DataError.Local.DISK_FULL

        pager.loadNextPage() shouldBe Result.Failure(DataError.Local.DISK_FULL)
        pager.refresh() shouldBe Result.Failure(DataError.Local.DISK_FULL)

        offsets.requestedKeys shouldBe listOf(0, 0)
    }

    @Test
    fun anEmptyPage_orACursorThatRepeats_endsTheList_soPagingCannotLoop() = runTest {
        val cursors = CursorSource(
            mapOf(
                "first" to Page(listOf("a"), nextKey = "same"),
                "same" to Page(listOf("b"), nextKey = "same"),
            ),
        )
        val cursorStore = FakePageStore<String, String>()
        val cursorPager = OfflineFirstPager(cursors, cursorStore, firstKey = "first", pageSize = 1, cacheTtl = 15.minutes, clock = clock)
        val empty = CursorSource(mapOf("first" to Page(emptyList(), nextKey = "more")))
        val emptyPager = OfflineFirstPager(empty, FakePageStore(), firstKey = "first", pageSize = 1, cacheTtl = 15.minutes, clock = clock)

        cursorPager.refresh()
        cursorPager.loadNextPage()
        cursorPager.loadNextPage()
        emptyPager.refresh()
        emptyPager.loadNextPage()

        cursorStore.items.value shouldBe listOf("a", "b")
        cursors.requestedKeys shouldBe listOf("first", "same")
        empty.requestedKeys shouldBe listOf("first")
        emptyPager.observeEndReached().first() shouldBe true
    }

    @Test
    fun aPageSizeBelowOne_isRejected() {
        shouldThrow<IllegalArgumentException> {
            OfflineFirstPager(offsets, store, firstKey = 0, pageSize = 0, cacheTtl = 15.minutes, clock = clock)
        }
    }
}