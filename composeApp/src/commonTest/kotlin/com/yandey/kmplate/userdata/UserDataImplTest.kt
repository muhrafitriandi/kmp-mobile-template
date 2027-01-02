package com.yandey.kmplate.userdata

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class UserDataImplTest {
    private val steps = mutableListOf<String>()
    private val tasks = FakeBackgroundScheduler()
    private val crashReporter = FakeCrashReporter()

    private val scheduler = object : BackgroundScheduler by tasks {
        override suspend fun cancelAll(): EmptyResult<ScheduleError> {
            steps += "cancel tasks"
            return tasks.cancelAll()
        }
    }

    private val backgroundWork = object : BackgroundWork {
        override fun start() = error("Only once per process")

        override suspend fun schedulePeriodic() {
            steps += "schedule periodic"
        }
    }

    private fun store(name: String, clear: suspend () -> EmptyResult<DataError.Local> = { Result.Success(Unit) }) = object : UserDataStore {
        override val name = name

        override suspend fun clear(): EmptyResult<DataError.Local> = clear().also { steps += name }
    }

    private fun TestScope.userData(vararg stores: UserDataStore) =
        UserDataImpl(stores.toList(), scheduler, backgroundWork, ApplicationScope(backgroundScope), crashReporter, Logger)

    @Test
    fun tasksStopFirst_andPeriodicOnesReturnLast_soNoneStoresSomethingInBetween() = runTest {
        userData(store("a"), store("b")).removeAll() shouldBe Result.Success(Unit)

        steps shouldContainExactly listOf("cancel tasks", "a", "b", "schedule periodic")
    }

    @Test
    fun aStoreThatFails_isReported_andTheOthersAreStillEmptied() = runTest {
        val full = Result.Failure(DataError.Local.DISK_FULL)

        userData(store("a") { full }, store("b")).removeAll() shouldBe full

        steps shouldContainExactly listOf("cancel tasks", "a", "b", "schedule periodic")
    }

    @Test
    fun crashReports_noLongerNameTheUser() = runTest {
        crashReporter.setUserId("user-1")

        userData(store("a")).removeAll()

        crashReporter.userId.shouldBeNull()
    }

    @Test
    fun tasksThatCannotBeCancelled_areAFailure_andTheRestIsStillEmptied() = runTest {
        tasks.failWith = ScheduleError.Unavailable

        userData(store("a")).removeAll() shouldBe Result.Failure(DataError.Local.UNKNOWN)

        steps shouldContainExactly listOf("cancel tasks", "a", "schedule periodic")
    }

    @Test
    fun leavingTheScreen_doesNotStopIt() = runTest {
        val slow = CompletableDeferred<Unit>()
        val userData = userData(
            store("a") {
                slow.await()
                Result.Success(Unit)
            },
            store("b"),
        )
        val screen = launch { userData.removeAll() }
        runCurrent()

        screen.cancelAndJoin()
        slow.complete(Unit)
        runCurrent()

        steps shouldContainExactly listOf("cancel tasks", "a", "b", "schedule periodic")
    }
}