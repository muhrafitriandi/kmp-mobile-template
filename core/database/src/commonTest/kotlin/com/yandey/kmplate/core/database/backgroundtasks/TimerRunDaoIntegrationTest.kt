package com.yandey.kmplate.core.database.backgroundtasks

// sample:file backgroundtasks

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildAppDatabase
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** `TimerRunDao` on a real in-memory `AppDatabase`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimerRunDaoIntegrationTest {
    private fun withDao(block: suspend TestScope.(TimerRunDao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db.timerRunDao())
        } finally {
            db.close()
        }
    }

    private fun attempt(runId: String, attempt: Int = 1) = TimerRunEntity(
        runId = runId,
        attempt = attempt,
        totalSeconds = 60,
        elapsedSeconds = 0,
        startedAtMillis = 1_000,
        lastBeatAtMillis = 1_000,
        ended = null,
    )

    @Test
    fun aBeatCountsTheSecond_andAnEndSaysHow() = withDao { dao ->
        dao.start(attempt("run-1"))

        dao.beat("run-1", elapsedSeconds = 1, atMillis = 2_000) shouldBe 1
        dao.end("run-1", "finished") shouldBe 1

        val run = dao.observe().first()!!
        run.elapsedSeconds shouldBe 1
        run.lastBeatAtMillis shouldBe 2_000
        run.ended shouldBe "finished"
    }

    @Test
    fun aNewAttemptReplacesTheOldOne_whoseLateWritesMatchNothing() = withDao { dao ->
        dao.start(attempt("run-1"))
        dao.start(attempt("run-2", attempt = 2))

        dao.beat("run-1", elapsedSeconds = 30, atMillis = 31_000) shouldBe 0
        dao.end("run-1", "cancelled") shouldBe 0

        val run = dao.observe().first()!!
        run.attempt shouldBe 2
        run.elapsedSeconds shouldBe 0
        run.ended.shouldBeNull()
    }

    @Test
    fun deleteAll_forgetsTheTimer() = withDao { dao ->
        dao.start(attempt("run-1"))

        dao.deleteAll()

        dao.observe().first().shouldBeNull()
    }
}