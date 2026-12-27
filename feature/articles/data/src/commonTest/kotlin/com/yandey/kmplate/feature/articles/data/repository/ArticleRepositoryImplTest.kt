package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.articles.data.mapper.toEntity
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleRepositoryImplTest {
    private val remote = FakeArticleRemoteDataSource(total = 45)
    private val local = FakeArticleLocalDataSource()
    private val clock = TestClock()
    private val repository = ArticleRepositoryImpl(remote, local, clock)

    private val pager = repository.pagedArticles()

    private suspend fun ids() = pager.data.first().items.map { it.id }

    @Test
    fun refresh_replacesTheCache_withTheFirstPage() = runTest {
        local.articles.value = listOf(dto(99).toEntity(position = 0))

        pager.refresh() shouldBe Result.Success(Unit)

        ids() shouldBe (1L..20L).toList()
        local.state.value?.nextOffset shouldBe 20
        local.state.value?.refreshedAtMillis shouldBe clock.now().toEpochMilliseconds()
        pager.data.first().endReached shouldBe false
    }

    @Test
    fun loadNextPage_appendsFromTheStoredOffset_untilTheEnd() = runTest {
        pager.refresh()

        pager.loadNextPage()
        pager.loadNextPage()

        ids() shouldBe (1L..45L).toList()
        remote.requestedOffsets shouldBe listOf(0, 20, 40)
        pager.data.first().endReached shouldBe true
    }

    @Test
    fun loadNextPage_atTheEnd_makesNoNetworkCall() = runTest {
        FakeArticleRemoteDataSource(total = 5).let { small ->
            val repo = ArticleRepositoryImpl(small, local, clock)
            repo.pagedArticles().refresh()
            repo.pagedArticles().loadNextPage() shouldBe Result.Success(Unit)
            small.requestedOffsets shouldBe listOf(0)
        }
    }

    @Test
    fun loadNextPage_beforeAnyRefresh_loadsTheFirstPage() = runTest {
        pager.loadNextPage()

        ids() shouldBe (1L..20L).toList()
        remote.requestedOffsets shouldBe listOf(0)
    }

    @Test
    fun refreshIfStale_skipsTheNetwork_whileTheCacheIsFresh() = runTest {
        pager.refresh()
        clock.advanceBy(14.minutes + 59.seconds)

        pager.refreshIfStale() shouldBe Result.Success(Unit)

        remote.requestedOffsets shouldBe listOf(0)
    }

    @Test
    fun refreshIfStale_reloads_anOldEmptyOrFutureCache() = runTest {
        pager.refreshIfStale() // empty
        clock.advanceBy(15.minutes) // old
        pager.refreshIfStale()
        clock.advanceBy((-2).hours) // device clock moved back: refreshedAt is in the future
        pager.refreshIfStale()

        remote.requestedOffsets shouldBe listOf(0, 0, 0)
    }

    @Test
    fun aFailedFetch_keepsTheCache_andReportsTheError() = runTest {
        pager.refresh()
        remote.failWith = DataError.Network.NO_INTERNET

        pager.refresh() shouldBe Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))
        pager.loadNextPage() shouldBe Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))

        ids() shouldBe (1L..20L).toList()
        local.state.value?.nextOffset shouldBe 20
    }

    @Test
    fun aFailedWrite_isReported_asALocalError() = runTest {
        local.failWith = DataError.Local.DISK_FULL

        pager.refresh() shouldBe Result.Failure(ArticlesError.Data(DataError.Local.DISK_FULL))
        pager.loadNextPage() shouldBe Result.Failure(ArticlesError.Data(DataError.Local.DISK_FULL))
        local.articles.value.shouldBeEmpty()
    }

    @Test
    fun concurrentRefreshes_shareOneRequest_andANewRefreshAfterwardsFetchesAgain() = runTest {
        remote.gate = CompletableDeferred()

        val first = async { pager.refresh() }
        val second = async { pager.refresh() }
        runCurrent()
        remote.gate?.complete(Unit)

        first.await() shouldBe Result.Success(Unit)
        second.await() shouldBe Result.Success(Unit)
        remote.requestedOffsets shouldBe listOf(0)
        pager.refresh()
        remote.requestedOffsets shouldBe listOf(0, 0)
    }

    @Test
    fun refreshAndLoadMore_runOneAtATime() = runTest {
        pager.refresh()
        remote.gate = CompletableDeferred()

        val refresh = async { pager.refresh() }
        val more = async { pager.loadNextPage() }
        runCurrent()
        remote.gate?.complete(Unit)
        refresh.await()
        more.await()

        remote.maxRunning shouldBe 1
        // The load-more waited for the refresh, so it continued from the refreshed page 1.
        remote.requestedOffsets shouldBe listOf(0, 0, 20)
        ids() shouldBe (1L..40L).toList()
    }

    @Test
    fun anArticleThatIsNotCached_isFetchedOnItsOwn_andCachedWithoutJoiningTheList() = runTest {
        pager.refresh()

        repository.refreshArticleIfStale(77) shouldBe Result.Success(Unit)

        repository.observeArticle(77).first()?.title shouldBe "Article 77"
        ids() shouldBe (1L..20L).toList()
        remote.requestedIds shouldBe listOf(77L)
        local.articles.value.first { it.id == 77L }.storedAtMillis shouldBe clock.now().toEpochMilliseconds()
    }

    @Test
    fun aListedArticle_isAsFreshAsTheList_soOpeningItMakesNoCall_untilTheListIsOld() = runTest {
        pager.refresh()

        repository.refreshArticleIfStale(3)
        remote.requestedIds shouldBe emptyList()

        clock.advanceBy(15.minutes)
        repository.refreshArticleIfStale(3)
        remote.requestedIds shouldBe listOf(3L)
        ids() shouldBe (1L..20L).toList() // refreshed in place: still listed
    }

    @Test
    fun anArticleTheServerDoesntHave_isNotFound_andAFailureKeepsACachedOne() = runTest {
        repository.refreshArticleIfStale(404) shouldBe Result.Failure(ArticlesError.NotFound)

        pager.refresh()
        clock.advanceBy(1.hours)
        remote.failWith = DataError.Network.NO_INTERNET
        repository.refreshArticleIfStale(3) shouldBe Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))
        repository.observeArticle(3).first()?.title shouldBe "Article 3"
    }

    @Test
    fun aSearch_pagesTheMatchingArticles_straightFromTheServer_withoutTouchingTheCache() = runTest {
        // Titles "Article 1" to "Article 45": "4" matches 4, 14, 24, 34 and 40 to 45.
        val first = repository.searchArticles("4", offset = 0).shouldBeInstanceOf<Result.Success<Page<Int, Article>>>().data
        first.items.map { it.id } shouldBe listOf(4L, 14, 24, 34, 40, 41, 42, 43, 44, 45)
        first.nextKey shouldBe null
        remote.requestedSearches shouldBe listOf("4")

        val second = repository.searchArticles("Article", offset = 40).shouldBeInstanceOf<Result.Success<Page<Int, Article>>>().data
        second.items.map { it.id } shouldBe (41L..45L).toList()
        second.nextKey shouldBe null

        local.articles.value.shouldBeEmpty()
        local.state.value shouldBe null
    }

    @Test
    fun aSearchThatFails_isADataError() = runTest {
        remote.failWith = DataError.Network.NO_INTERNET

        repository.searchArticles("mars", offset = 0) shouldBe Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))
    }

    @Test
    fun observeArticle_followsTheCache() = runTest {
        repository.observeArticle(3).first() shouldBe null
        pager.refresh()
        repository.observeArticle(3).first()?.title shouldBe "Article 3"
    }

    @Test
    fun theOnlineList_comesStraightFromTheServer_andStoresNothing() = runTest {
        val online = repository.onlineArticles()

        online.refresh()
        online.loadNextPage()

        online.data.first().items.map { it.id } shouldBe (1L..40L).toList()
        remote.requestedSearches shouldBe listOf(null, null)
        local.articles.value.shouldBeEmpty()
        local.state.value shouldBe null
        repository.onlineArticles().data.first().items.shouldBeEmpty() // another screen starts on its own
    }

    @Test
    fun aPicture_isAFile_andItsFailureIsTheFeaturesError() = runTest {
        repository.downloadPicture("https://example.com/a.jpg") {}.getOrNull()?.name shouldBe "a.jpg"
        remote.failWith = DataError.Network.NOT_FOUND

        repository.downloadPicture("https://example.com/a.jpg") {} shouldBe Result.Failure(ArticlesError.Data(DataError.Network.NOT_FOUND))
    }
}