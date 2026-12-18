package com.yandey.kmplate.core.database.backgroundtasks

// sample:file backgroundtasks

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildAppDatabase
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

/** `TaskRunLogDao` on a real in-memory `AppDatabase`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskRunLogDaoIntegrationTest {
    private fun withDao(block: suspend TestScope.(TaskRunLogDao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db.taskRunLogDao())
        } finally {
            db.close()
        }
    }

    private fun run(task: String, at: Long) = TaskRunLogEntity(task = task, attempt = 1, outcome = "succeeded", finishedAtMillis = at)

    @Test
    fun theNewestRunsComeFirst_upToTheLimit() = withDao { dao ->
        listOf("a", "b", "c").forEachIndexed { i, task -> dao.insert(run(task, at = i.toLong())) }

        dao.observeLatest(limit = 2).first().map { it.task } shouldBe listOf("c", "b")
    }

    @Test
    fun deleteOlderThan_keepsRecentRuns() = withDao { dao ->
        dao.insert(run("old", at = 10))
        dao.insert(run("new", at = 100))

        dao.deleteOlderThan(50) shouldBe 1
        dao.observeLatest(limit = 10).first().map { it.task } shouldBe listOf("new")
    }

    @Test
    fun deleteAll_emptiesTheLog() = withDao { dao ->
        dao.insert(run("a", at = 1))

        dao.deleteAll()

        dao.observeLatest(limit = 10).first().shouldBeEmpty()
    }
}