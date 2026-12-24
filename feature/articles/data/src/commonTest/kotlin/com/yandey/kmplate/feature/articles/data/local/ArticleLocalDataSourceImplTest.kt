package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.articles.data.mapper.toEntity
import com.yandey.kmplate.feature.articles.data.repository.ArticleRepositoryImpl
import com.yandey.kmplate.feature.articles.data.repository.FakeArticleRemoteDataSource
import com.yandey.kmplate.feature.articles.data.repository.dto
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ArticleLocalDataSourceImplTest {
    private val dao = FakeArticleDao()
    private val cipher = FakeDataCipher()
    private val local = ArticleLocalDataSourceImpl(dao, cipher)
    private val afterKeyLoss = ArticleLocalDataSourceImpl(dao, FakeDataCipher(key = 7))

    private val state = ArticlePageStateEntity(nextOffset = 20, refreshedAtMillis = 1)
    private val withImage = dto(1).toEntity(position = 0).copy(imageUrl = "https://example.com/1.png", storedAtMillis = 5)
    private val withoutImage = dto(2).toEntity(position = 1)

    @Test
    fun articles_areEncryptedInTheirRows_andReadBackAsTheyWere() = runTest {
        local.replaceAll(listOf(withImage), state)
        local.appendPage(listOf(withoutImage), state)
        local.saveArticle(dto(77).toEntity(position = null))

        dao.rows.value.map { it.id } shouldBe listOf(1L, 2L, 77L)
        dao.rows.value.flatMap { listOfNotNull(it.title, it.summary, it.imageUrl, it.siteName, it.url) }.forEach { cell ->
            withClue(cell) { cell shouldStartWith "enc1:" }
        }
        local.observeArticles().first() shouldBe listOf(withImage, withoutImage)
        local.observeArticle(77).first() shouldBe dto(77).toEntity(position = null)
    }

    @Test
    fun rowsFromBeforeTheEncryption_areStillRead_andTheNextRefreshEncryptsThem() = runTest {
        dao.replaceAll(listOf(withImage), state)

        local.observeArticles().first() shouldBe listOf(withImage)
        local.pageState() shouldBe Result.Success(state)

        local.replaceAll(listOf(withImage), state)
        dao.rows.value.single().title shouldStartWith "enc1:"
    }

    @Test
    fun aLostKey_makesTheCacheEmpty_andARefreshThatWouldBeSkippedDownloadsItAgain() = runTest {
        val remote = FakeArticleRemoteDataSource(total = 5)
        val clock = TestClock()
        ArticleRepositoryImpl(remote, local, clock).refresh()

        val repository = ArticleRepositoryImpl(remote, afterKeyLoss, clock)
        repository.observeArticles().first().shouldBeEmpty()
        repository.refreshIfStale() shouldBe Result.Success(Unit)

        repository.observeArticles().first().map { it.id } shouldBe (1L..5L).toList()
        remote.requestedOffsets shouldBe listOf(0, 0)
    }

    @Test
    fun anArticleOnItsOwn_whoseKeyIsLost_countsAsNotStored() = runTest {
        local.saveArticle(withImage.copy(position = null))

        local.storedAtMillis(1) shouldBe Result.Success(5L)
        afterKeyLoss.storedAtMillis(1) shouldBe Result.Success(null)
        afterKeyLoss.observeArticle(1).first() shouldBe null
    }

    @Test
    fun aKeyThatCantBeReadNow_failsReadsAndWrites_andKeepsTheRows() = runTest {
        local.replaceAll(listOf(withImage), state)
        val rows = dao.rows.value
        cipher.failure = DataError.Local.UNKNOWN
        val failure = Result.Failure(DataError.Local.UNKNOWN)

        local.pageState() shouldBe failure
        local.storedAtMillis(1) shouldBe failure
        local.replaceAll(listOf(withoutImage), state) shouldBe failure
        local.appendPage(listOf(withoutImage), state) shouldBe failure
        local.saveArticle(withoutImage) shouldBe failure
        dao.rows.value shouldBe rows

        cipher.failure = null
        local.observeArticles().first() shouldBe listOf(withImage)
    }
}