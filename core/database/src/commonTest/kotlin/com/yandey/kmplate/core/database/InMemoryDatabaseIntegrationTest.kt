package com.yandey.kmplate.core.database

import app.cash.turbine.test
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** Proves the `core:testing` in-memory builder on a device and the iOS simulator (not the host JVM: `*IntegrationTest`). */
@OptIn(ExperimentalCoroutinesApi::class)
class InMemoryDatabaseIntegrationTest {
    private fun TestScope.createDatabase(): TestDatabase = inMemoryDatabaseBuilder<TestDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))

    @Test
    fun aWriteReachesAnObserver() = runTest {
        val db = createDatabase()
        try {
            db.noteDao().observeAll().test {
                awaitItem().shouldBeEmpty()
                db.noteDao().insert(NoteEntity(id = 1, text = "👨‍👩‍👧‍👦 family"))
                awaitItem() shouldBe listOf(NoteEntity(id = 1, text = "👨‍👩‍👧‍👦 family"))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun eachBuilderStartsFromAnEmptyDatabase() = runTest {
        val first = createDatabase()
        first.noteDao().insert(NoteEntity(id = 1, text = "only in the first database"))
        first.close()

        val second = createDatabase()
        try {
            second.noteDao().observeAll().first().shouldBeEmpty()
        } finally {
            second.close()
        }
    }
}