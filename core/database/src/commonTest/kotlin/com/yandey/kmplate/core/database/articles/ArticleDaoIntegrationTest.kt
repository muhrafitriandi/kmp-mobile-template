package com.yandey.kmplate.core.database.articles

import androidx.room3.useWriterConnection
import app.cash.turbine.test
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildDatabase
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFails

/** `ArticleDao` on a real in-memory `AppDatabase`, on a device and the iOS simulator (not the host JVM: `*IntegrationTest`). */
@OptIn(ExperimentalCoroutinesApi::class)
class ArticleDaoIntegrationTest {
    private fun withDatabase(block: suspend TestScope.(AppDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun withDao(block: suspend TestScope.(ArticleDao) -> Unit) = withDatabase { block(it.articleDao()) }

    @Test
    fun replaceAll_dropsTheOldCache_andStoresThePageState() = withDao { dao ->
        dao.replaceAll(listOf(article(1, position = 0), article(2, position = 1)), state(nextOffset = 2))

        dao.replaceAll(listOf(article(3, position = 0)), state(nextOffset = 1, refreshedAt = 9))

        dao.observeAll().first().map { it.id } shouldBe listOf(3L)
        dao.pageState() shouldBe state(nextOffset = 1, refreshedAt = 9)
    }

    @Test
    fun aReplaceThatFails_keepsTheOldList_andItsPageState() = withDatabase { db ->
        val dao = db.articleDao()
        dao.replaceAll(listOf(article(1, position = 0)), state(nextOffset = 1))
        db.useWriterConnection { connection ->
            connection.usePrepared("CREATE TRIGGER refuse BEFORE INSERT ON articles WHEN NEW.id = 3 BEGIN SELECT RAISE(ABORT, 'refused'); END") { it.step() }
        }

        assertFails { dao.replaceAll(listOf(article(2, position = 0), article(3, position = 1)), state(nextOffset = 2)) }

        dao.observeAll().first().map { it.id } shouldBe listOf(1L)
        dao.pageState()?.nextOffset shouldBe 1
    }

    @Test
    fun appendPage_addsInServerOrder_andUpdatesAMovedArticleInPlace() = withDao { dao ->
        dao.replaceAll(listOf(article(1, position = 0), article(2, position = 1)), state(nextOffset = 2))

        dao.appendPage(listOf(article(2, position = 2, title = "moved"), article(3, position = 3)), state(nextOffset = null))

        dao.observeAll().first().map { it.id to it.title } shouldBe listOf(1L to "Article 1", 2L to "moved", 3L to "Article 3")
        dao.pageState()?.nextOffset.shouldBeNull()
    }

    @Test
    fun observers_seeEveryWrite() = withDao { dao ->
        dao.observeById(1).test {
            awaitItem().shouldBeNull()
            dao.replaceAll(listOf(article(1, position = 0, title = "👩‍🚀 Launch")), state(nextOffset = 1))
            awaitItem()?.title shouldBe "👩‍🚀 Launch"
        }
        dao.observePageState().first()?.nextOffset shouldBe 1
    }

    @Test
    fun aNewObserver_startsWithTheWriteThatJustReturned() = withDao { dao ->
        // What Observation.awaitLatest() relies on (KMP-4801).
        dao.observeAll().first().shouldBeEmpty()

        dao.replaceAll(listOf(article(1, position = 0)), state(nextOffset = 1))

        dao.observeAll().first().map { it.id } shouldBe listOf(1L)
    }

    @Test
    fun anArticleFetchedOnItsOwn_isCachedButNotListed_andSurvivesARefreshOfTheList() = withDao { dao ->
        dao.upsertOne(article(9, position = null, storedAt = 5))

        dao.replaceAll(listOf(article(1, position = 0)), state(nextOffset = 1))

        dao.observeAll().first().map { it.id } shouldBe listOf(1L)
        dao.observeById(9).first()?.title shouldBe "Article 9"
        dao.articleById(9)?.storedAtMillis shouldBe 5
    }

    @Test
    fun anArticleFetchedOnItsOwn_isDeletedByARefresh_onceItIsTooOld() = withDao { dao ->
        val refreshedAt = 1_700_000_000_000
        val limit = refreshedAt - ArticleDao.UNLISTED_FOR.inWholeMilliseconds
        dao.upsertOne(article(8, position = null, storedAt = limit - 1))
        dao.upsertOne(article(9, position = null, storedAt = limit))

        dao.replaceAll(emptyList(), state(nextOffset = null, refreshedAt = refreshedAt))

        dao.articleById(8).shouldBeNull()
        dao.articleById(9)?.id shouldBe 9
    }

    @Test
    fun anArticleFetchedOnItsOwn_isDeletedByTheNextOne_onceItIsTooOld_withoutTouchingTheList() = withDao { dao ->
        val now = 1_700_000_000_000
        val limit = now - ArticleDao.UNLISTED_FOR.inWholeMilliseconds
        dao.replaceAll(listOf(article(1, position = 0, storedAt = limit - 1)), state(nextOffset = 1, refreshedAt = limit - 1))
        dao.upsertOne(article(7, position = null, storedAt = limit - 1))
        dao.upsertOne(article(8, position = null, storedAt = limit))

        dao.upsertOne(article(9, position = null, storedAt = now))

        dao.articleById(7).shouldBeNull()
        dao.articleById(8)?.id shouldBe 8
        dao.articleById(9)?.id shouldBe 9
        dao.observeAll().first().map { it.id } shouldBe listOf(1L)
    }

    @Test
    fun aListedArticleFetchedOnItsOwn_keepsItsPlaceInTheList() = withDao { dao ->
        dao.replaceAll(listOf(article(1, position = 0), article(2, position = 1)), state(nextOffset = 2))

        dao.upsertOne(article(1, position = null, title = "updated", storedAt = 9))

        dao.observeAll().first().map { it.id to it.title } shouldBe listOf(1L to "updated", 2L to "Article 2")
        dao.articleById(1)?.storedAtMillis shouldBe 9
        dao.articleById(3).shouldBeNull()
    }

    @Test
    fun aNewDatabase_isEmpty() = withDao { dao ->
        dao.observeAll().first().shouldBeEmpty()
        dao.pageState().shouldBeNull()
    }
}

internal fun article(
    id: Long,
    position: Int?,
    title: String = "Article $id",
    storedAt: Long = 1,
) = ArticleEntity(
    id = id,
    title = title,
    summary = "Summary $id",
    imageUrl = null,
    siteName = "NASA",
    url = "https://example.com/$id",
    publishedAtMillis = 1_700_000_000_000 + id,
    position = position,
    storedAtMillis = storedAt,
)

private fun state(nextOffset: Int?, refreshedAt: Long = 1) = ArticlePageStateEntity(nextOffset = nextOffset, refreshedAtMillis = refreshedAt)