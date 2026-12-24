package com.yandey.kmplate.core.database.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** What the store does with an encrypted payload; the queries are `RoomPendingWriteStoreIntegrationTest`'s. */
class RoomPendingWriteStoreTest {
    private class InMemoryDao : PendingWriteDao {
        val rows = mutableListOf<PendingWriteEntity>()

        override suspend fun insert(write: PendingWriteEntity) {
            rows += write.copy(id = rows.size + 1L)
        }

        override suspend fun pending(kind: String) = rows.filter { it.kind == kind }

        override suspend fun countAttempt(id: Long) = Unit

        override suspend fun delete(id: Long) {
            rows.removeAll { it.id == id }
        }
    }

    private val dao = InMemoryDao()

    private suspend fun RoomPendingWriteStore.payloads() = pending("profile").getOrNull()?.map { it.payload }

    @Test
    fun thePayload_isEncryptedInTheTable_andPlainForTheOutbox() = runTest {
        val store = RoomPendingWriteStore(dao, FakeDataCipher())

        store.add("profile", "ada@example.com", "key-1") shouldBe Result.Success(Unit)

        dao.rows.single().payload shouldNotContain "ada"
        store.payloads() shouldBe listOf("ada@example.com")
    }

    @Test
    fun aWriteQueuedBeforeTheEncryption_isStillSent() = runTest {
        dao.insert(PendingWriteEntity(kind = "profile", payload = "{}", requestKey = "key-1"))

        RoomPendingWriteStore(dao, FakeDataCipher()).payloads() shouldBe listOf("{}")
    }

    @Test
    fun aWriteWhoseKeyIsLost_isDroppedAndReported_andTheOthersAreSent() = runTest {
        RoomPendingWriteStore(dao, FakeDataCipher(key = 7)).add("profile", "lost", "key-1")
        val store = RoomPendingWriteStore(dao, FakeDataCipher())
        store.add("profile", "kept", "key-2")

        val reported = unexpectedFailuresDuring { store.payloads() shouldBe listOf("kept") }

        reported.map { it.message } shouldBe listOf("A pending profile write can't be decrypted")
        dao.rows.map { it.requestKey } shouldBe listOf("key-2")
    }

    @Test
    fun withoutAKeyRightNow_nothingIsDropped() = runTest {
        val cipher = FakeDataCipher()
        val store = RoomPendingWriteStore(dao, cipher)
        store.add("profile", "kept", "key-1")

        cipher.failure = DataError.Local.UNKNOWN
        store.pending("profile") shouldBe Result.Failure(DataError.Local.UNKNOWN)
        store.add("profile", "other", "key-2") shouldBe Result.Failure(DataError.Local.UNKNOWN)

        dao.rows.size shouldBe 1
    }
}