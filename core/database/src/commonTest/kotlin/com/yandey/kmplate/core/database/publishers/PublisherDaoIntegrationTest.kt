package com.yandey.kmplate.core.database.publishers

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildDatabase
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** `PublisherDao` on a real in-memory `AppDatabase`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class PublisherDaoIntegrationTest {
    private fun withDao(block: suspend TestScope.(PublisherDao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db.publisherDao())
        } finally {
            db.close()
        }
    }

    private fun rows(vararg names: String, storedAt: Long = 1_000) = names.map { PublisherEntity(it, storedAt) }

    @Test
    fun rows_areObservedByName_whateverTheirCase() = withDao { dao ->
        dao.replaceAll(rows("SpaceNews", "arXiv", "NASA"))

        dao.observeAll().first().map { it.name } shouldBe listOf("arXiv", "NASA", "SpaceNews")
    }

    @Test
    fun aReplace_dropsThePublishersTheServerNoLongerLists_andADuplicateIsOneRow() = withDao { dao ->
        dao.replaceAll(rows("NASA", "Closed"))

        dao.replaceAll(rows("NASA", "ESA", "ESA", storedAt = 2_000))

        dao.observeAll().first() shouldBe rows("ESA", "NASA", storedAt = 2_000)
    }

    @Test
    fun theStoredTime_isNullWhileNothingIsStored() = withDao { dao ->
        dao.storedAtMillis() shouldBe null

        dao.replaceAll(rows("NASA", "ESA"))

        dao.storedAtMillis() shouldBe 1_000
    }
}