package com.yandey.kmplate.core.database.sync

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildDatabase
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** The outbox's queue on a real in-memory `AppDatabase`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomPendingWriteStoreIntegrationTest {
    private fun withStore(block: suspend TestScope.(RoomPendingWriteStore) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(RoomPendingWriteStore(db.pendingWriteDao(), FakeDataCipher()))
        } finally {
            db.close()
        }
    }

    @Test
    fun writes_comeBackOldestFirst_perKind() = withStore { store ->
        store.add("profile", "first", "key-1")
        store.add("other", "theirs", "key-2")
        store.add("profile", "second", "key-3")

        store.pending("profile").getOrNull()?.map { it.payload to it.requestKey } shouldBe listOf("first" to "key-1", "second" to "key-3")
    }

    @Test
    fun aWriteWithAQueuedRequestKey_isNotQueuedTwice() = withStore { store ->
        store.add("profile", "first", "key-1") shouldBe Result.Success(Unit)
        store.add("profile", "again", "key-1") shouldBe Result.Success(Unit)

        store.pending("profile").getOrNull()?.map { it.payload } shouldBe listOf("first")
    }

    @Test
    fun attemptsAreCounted_andASentWriteIsRemoved() = withStore { store ->
        store.add("profile", "first", "key-1")
        val id = store.pending("profile").getOrNull()!!.single().id

        store.countAttempt(id)
        store.countAttempt(id)
        store.pending("profile").getOrNull()?.single()?.attempts shouldBe 2

        store.remove(id)
        store.pending("profile").getOrNull().orEmpty().shouldBeEmpty()
    }
}