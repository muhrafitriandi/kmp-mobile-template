package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** What the in-memory store changes; `PagerTest` covers the rules both pagers share. */
class OnlinePagerTest {
    private val offsets = OffsetSource(total = 45, pageSize = 20)
    private val pager = Pager.online(firstKey = 0, itemKey = { item: Int -> item }, remote = offsets)

    private suspend fun <Item> Pager<Item, *>.items() = data.first().items

    @Test
    fun beforeTheFirstLoad_thereIsNothing_andTheEndIsNotReached() = runTest {
        pager.data.first() shouldBe PagedData(emptyList(), endReached = false)
    }

    @Test
    fun pagesAreAppended_untilTheEnd_andARefreshStartsOver() = runTest {
        pager.refresh()
        pager.loadNextPage()
        pager.loadNextPage()
        pager.loadNextPage()
        pager.data.first() shouldBe PagedData((1..45).toList(), endReached = true)
        offsets.requestedKeys shouldBe listOf(0, 20, 40)

        pager.refresh()

        pager.data.first() shouldBe PagedData((1..20).toList(), endReached = false)
    }

    @Test
    fun refreshIfStale_loadsOnce_andAgainOnlyAfterAFailure() = runTest {
        offsets.failure = DataError.Network.NO_INTERNET
        pager.refreshIfStale() shouldBe Result.Failure(DataError.Network.NO_INTERNET)
        offsets.failure = null

        pager.refreshIfStale() shouldBe Result.Success(Unit)
        pager.refreshIfStale() shouldBe Result.Success(Unit)

        offsets.requestedKeys shouldBe listOf(0, 0)
    }

    @Test
    fun aFailedLoad_keepsTheLoadedPages() = runTest {
        pager.refresh()
        offsets.failure = DataError.Network.NO_INTERNET

        pager.loadNextPage() shouldBe Result.Failure(DataError.Network.NO_INTERNET)
        pager.refresh() shouldBe Result.Failure(DataError.Network.NO_INTERNET)

        pager.items() shouldBe (1..20).toList()
    }

    @Test
    fun anItemTheServerMovedToTheNextPage_isListedOnce() = runTest {
        val pages = mapOf(0 to Page<Int, String>(listOf("a", "b"), nextKey = 2), 2 to Page<Int, String>(listOf("b", "c"), nextKey = null))
        val moving = Pager.online(firstKey = 0, itemKey = { item: String -> item }) { key -> Result.Success(pages.getValue(key)) }

        moving.refresh()
        moving.loadNextPage()

        moving.items() shouldBe listOf("a", "b", "c")
    }

    @Test
    fun twoPagers_shareNothing() = runTest {
        pager.refresh()

        Pager.online(firstKey = 0, itemKey = { item: Int -> item }, remote = offsets).items() shouldBe emptyList()
    }

    private data class Failed(val cause: DataError) : Error

    @Test
    fun map_filterAndMapError_changeWhatIsSeen_notWhatIsLoaded() = runTest {
        val mapped = pager.filter { it % 10 == 0 }.map { "no. $it" }.mapError(::Failed)

        mapped.refresh() shouldBe Result.Success(Unit)
        mapped.data.first() shouldBe PagedData(listOf("no. 10", "no. 20"), endReached = false)
        offsets.failure = DataError.Network.NO_INTERNET

        mapped.loadNextPage() shouldBe Result.Failure(Failed(DataError.Network.NO_INTERNET))
        mapped.refresh() shouldBe Result.Failure(Failed(DataError.Network.NO_INTERNET))
        mapped.refreshIfStale() shouldBe Result.Success(Unit)
        pager.items() shouldBe (1..20).toList()
    }
}