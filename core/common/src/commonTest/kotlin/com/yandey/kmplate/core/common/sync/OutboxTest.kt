package com.yandey.kmplate.core.common.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class OutboxTest {
    private val store = InMemoryStore()
    private val outbox = Outbox(KIND, store)
    private val sender = RecordingSender()

    @Test
    fun sendPending_sendsEachWriteInOrder_withItsOwnRequestKey_andEmptiesTheQueue() = runTest {
        outbox.add("first", requestKey = "key-1")
        outbox.add("second", requestKey = "key-2")

        outbox.sendPending(sender) shouldBe Result.Success(Unit)

        sender.sent shouldBe listOf("first" to "key-1", "second" to "key-2")
        store.writes.shouldBeEmpty()
    }

    @Test
    fun aFailureARetryCanFix_stopsTheRun_andKeepsTheWriteAndTheOnesAfterIt_inOrder() = runTest {
        outbox.add("first", requestKey = "key-1")
        outbox.add("second", requestKey = "key-2")
        sender.results["first"] = Result.Failure(DataError.Network.NO_INTERNET)

        outbox.sendPending(sender) shouldBe Result.Failure(DataError.Network.NO_INTERNET)

        sender.sent shouldBe listOf("first" to "key-1")
        store.writes.map { it.payload to it.attempts } shouldBe listOf("first" to 1, "second" to 0)
    }

    @Test
    fun aRetry_sendsTheSameRequestKeyAgain() = runTest {
        outbox.add("first", requestKey = "key-1")
        sender.results["first"] = Result.Failure(DataError.Network.REQUEST_TIMEOUT)
        outbox.sendPending(sender)

        sender.results.clear()
        outbox.sendPending(sender) shouldBe Result.Success(Unit)

        sender.sent shouldBe listOf("first" to "key-1", "first" to "key-1")
        store.writes.shouldBeEmpty()
    }

    @Test
    fun aRefusal_isDroppedAndReported_andTheNextWritesAreStillSent() = runTest {
        val refused = DataError.Api(code = "VALIDATION_ERROR")
        outbox.add("first", requestKey = "key-1")
        outbox.add("second", requestKey = "key-2")
        sender.results["first"] = Result.Failure(refused)

        outbox.sendPending(sender) shouldBe Result.Success(Unit)

        sender.rejected shouldBe listOf("first" to refused)
        sender.sent shouldBe listOf("first" to "key-1", "second" to "key-2")
        store.writes.shouldBeEmpty()
    }

    @Test
    fun onlyThisKindIsSent() = runTest {
        store.add("other.kind", "theirs", "key-9")
        outbox.add("mine", requestKey = "key-1")

        outbox.sendPending(sender)

        sender.sent shouldBe listOf("mine" to "key-1")
        store.writes.map { it.payload } shouldBe listOf("theirs")
    }

    @Test
    fun aStoreThatFails_stopsTheRun_beforeAnythingIsSent() = runTest {
        outbox.add("first", requestKey = "key-1")
        store.failWith = DataError.Local.DISK_FULL

        outbox.sendPending(sender) shouldBe Result.Failure(DataError.Local.DISK_FULL)

        sender.sent.shouldBeEmpty()
    }

    @Test
    fun newRequestKey_isDifferentEveryTime() {
        newRequestKey() shouldNotBe newRequestKey()
    }

    private class RecordingSender : PendingWriteSender {
        val sent = mutableListOf<Pair<String, String>>()
        val rejected = mutableListOf<Pair<String, DataError>>()
        val results = mutableMapOf<String, EmptyResult<DataError>>()

        override suspend fun send(payload: String, requestKey: String): EmptyResult<DataError> {
            sent += payload to requestKey
            return results[payload] ?: Result.Success(Unit)
        }

        override suspend fun onRejected(payload: String, error: DataError) {
            rejected += payload to error
        }
    }

    // core:testing's FakePendingWriteStore depends on this module, so the test keeps its own.
    private class InMemoryStore : PendingWriteStore {
        val writes = mutableListOf<PendingWrite>()
        var failWith: DataError.Local? = null
        private var lastId = 0L

        override suspend fun add(
            kind: String,
            payload: String,
            requestKey: String,
        ): EmptyResult<DataError.Local> {
            writes += PendingWrite(++lastId, kind, payload, requestKey, attempts = 0)
            return Result.Success(Unit)
        }

        override suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local> =
            failWith?.let { Result.Failure(it) } ?: Result.Success(writes.filter { it.kind == kind })

        override suspend fun countAttempt(id: Long): EmptyResult<DataError.Local> {
            val index = writes.indexOfFirst { it.id == id }
            if (index >= 0) writes[index] = writes[index].copy(attempts = writes[index].attempts + 1)
            return Result.Success(Unit)
        }

        override suspend fun remove(id: Long): EmptyResult<DataError.Local> {
            writes.removeAll { it.id == id }
            return Result.Success(Unit)
        }
    }

    private companion object {
        const val KIND = "test.kind"
    }
}