package com.yandey.kmplate.feature.publishers.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.publishers.data.local.PublisherLocalDataSourceImpl
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The repository with its real store. `OfflineFirstItemTest` covers the refresh rules themselves; this is how publishers use them. */
class PublisherRepositoryImplTest {
    private val remote = FakePublisherRemoteDataSource()
    private val clock = TestClock()
    private val repository = PublisherRepositoryImpl(remote, PublisherLocalDataSourceImpl(FakePublisherDao()), clock)

    private suspend fun stored() = repository.observePublishers().first().map { it.name }

    @Test
    fun theFirstOpening_downloadsTheList_andTheNextOneADayLater() = runTest {
        repository.refreshIfStale() shouldBe Result.Success(Unit)
        stored() shouldBe listOf("NASA", "ESA")

        clock.advanceBy(23.hours)
        repository.refreshIfStale()
        remote.requests shouldBe 1

        clock.advanceBy(1.hours)
        repository.refreshIfStale()
        remote.requests shouldBe 2
    }

    @Test
    fun offline_theStoredListStays() = runTest {
        repository.refresh()
        clock.advanceBy(2.days)
        remote.failWith = DataError.Network.NO_INTERNET

        repository.refreshIfStale() shouldBe Result.Failure(PublishersError.Data(DataError.Network.NO_INTERNET))

        stored() shouldBe listOf("NASA", "ESA")
    }

    @Test
    fun aRefresh_dropsThePublishersTheServerNoLongerLists() = runTest {
        repository.refresh()
        remote.names = listOf("ESA", "SpaceNews")

        repository.refresh()

        stored() shouldBe listOf("ESA", "SpaceNews")
    }

    @Test
    fun twoRefreshesAtOnce_shareOneRequest() = runTest {
        remote.gate = CompletableDeferred()
        val first = async { repository.refresh() }
        val second = async { repository.refresh() }
        runCurrent()

        remote.gate?.complete(Unit)

        first.await() shouldBe Result.Success(Unit)
        second.await() shouldBe Result.Success(Unit)
        remote.requests shouldBe 1
    }
}