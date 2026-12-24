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

    private fun row(id: Long, title: String = "Row $id") = PublisherEntity(id = id, title = title, updatedAtMillis = 1_000)

    @Test
    fun upsertedRows_areObservedById_andASameIdReplacesTheRow() = withDao { dao ->
        dao.upsert(listOf(row(2), row(1)))
        dao.upsert(listOf(row(2, title = "Changed")))

        dao.observeAll().first() shouldBe listOf(row(1), row(2, title = "Changed"))
    }

    @Test
    fun deleteAll_leavesNoRow() = withDao { dao ->
        dao.upsert(listOf(row(1)))

        dao.deleteAll()

        dao.observeAll().first() shouldBe emptyList()
    }
}