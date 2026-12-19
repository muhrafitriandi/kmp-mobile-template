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

/** `TaskEventDao` on a real in-memory `AppDatabase`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskEventDaoIntegrationTest {
    private fun withDao(block: suspend TestScope.(TaskEventDao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db.taskEventDao())
        } finally {
            db.close()
        }
    }

    private fun event(
        task: String,
        kind: String,
        at: Long,
    ) = TaskEventEntity(task = task, kind = kind, atMillis = at)

    @Test
    fun aTasksNewestEventsComeFirst_upToTheLimit_withoutOtherTasks() = withDao { dao ->
        listOf("scheduled", "started", "succeeded").forEachIndexed { i, kind -> dao.insert(event("Once", kind, at = i.toLong())) }
        dao.insert(event("Broken", "failed", at = 9))

        dao.observeLatest("Once", limit = 2).first().map { it.kind } shouldBe listOf("succeeded", "started")
    }

    @Test
    fun theOptionalColumnsAreKept() = withDao { dao ->
        dao.insert(TaskEventEntity(task = "Flaky", kind = "retrying", attempt = 2, amount = 20, detail = "x", atMillis = 5))

        val saved = dao.observeLatest("Flaky", limit = 1).first().single()

        listOf(saved.attempt, saved.amount, saved.detail) shouldBe listOf(2, 20L, "x")
    }

    @Test
    fun deleteOlderThan_keepsRecentEvents_andSaysHowManyWent() = withDao { dao ->
        dao.insert(event("Once", "old", at = 10))
        dao.insert(event("Broken", "old", at = 20))
        dao.insert(event("Once", "new", at = 100))

        dao.deleteOlderThan(50) shouldBe 2
        dao.observeLatest("Once", limit = 10).first().map { it.kind } shouldBe listOf("new")
    }

    @Test
    fun deleteAll_forgetsEveryTask() = withDao { dao ->
        dao.insert(event("Once", "started", at = 1))
        dao.insert(event("Broken", "started", at = 1))

        dao.deleteAll()

        dao.observeLatest("Once", limit = 10).first().shouldBeEmpty()
        dao.observeLatest("Broken", limit = 10).first().shouldBeEmpty()
    }
}