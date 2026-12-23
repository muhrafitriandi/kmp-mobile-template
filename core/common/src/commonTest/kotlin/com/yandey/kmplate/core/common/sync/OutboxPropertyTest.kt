package com.yandey.kmplate.core.common.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.isTransient
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * Random answers from the server for a queue of writes (ADR 0028): the retry order holds whatever the server says, and every
 * write ends up sent or refused exactly once.
 */
class OutboxPropertyTest {
    private val answers: Arb<EmptyResult<DataError>> = Arb.choice(
        Arb.constant(Result.Success(Unit)),
        Arb.enum<DataError.Network>().map { Result.Failure(it) },
        Arb.constant(Result.Failure(DataError.Api(code = "VALIDATION_ERROR"))),
    )

    @Test
    fun oneRun_sendsInOrder_untilTheFirstFailureARetryCanFix_andKeepsThatWriteAndTheRest() = runTest {
        checkAll(Arb.list(answers, 1..10)) { answered ->
            val store = InMemoryPendingWriteStore()
            val outbox = Outbox(KIND, store)
            val payloads = answered.indices.map { "write-$it" }
            payloads.forEach { outbox.add(it, requestKey = "key-$it") }
            val sender = ScriptedSender(payloads.zip(answered) { payload, answer -> payload to listOf(answer) }.toMap())
            val stop = answered.indexOfFirst { it.isRetryable() }.takeIf { it >= 0 }

            val result = outbox.sendPending(sender)

            val tried = if (stop == null) answered.size else stop + 1
            sender.sent shouldBe payloads.take(tried).map { it to "key-$it" }
            sender.rejected shouldBe payloads.take(tried).filterIndexed { i, _ -> answered[i].isRefusal() }
            result shouldBe if (stop == null) Result.Success(Unit) else answered[stop]
            val left = payloads.drop(stop ?: answered.size)
            store.writes.map { it.payload to it.attempts } shouldBe left.mapIndexed { i, payload -> payload to if (i == 0) 1 else 0 }
        }
    }

    @Test
    fun runsUntilTheQueueIsEmpty_neverGoBackToAnEarlierWrite_andFinishEachOneOnce() = runTest {
        // Each write gets a few answers a retry can fix, then a last one: sent or refused.
        val retryable = Arb.enum<DataError.Network>().filter { it.isTransient }.map { Result.Failure(it) }
        val script = Arb.bind(Arb.list(retryable, 0..3), answers.filter { !it.isRetryable() }) { retries, last -> retries + last }
        checkAll(Arb.list(script, 1..8)) { scripts ->
            val store = InMemoryPendingWriteStore()
            val outbox = Outbox(KIND, store)
            val payloads = scripts.indices.map { "write-$it" }
            payloads.forEach { outbox.add(it, requestKey = "key-$it") }
            val sender = ScriptedSender(payloads.zip(scripts).toMap())

            repeat(scripts.sumOf { it.size }) { outbox.sendPending(sender) }

            store.writes.shouldBeEmpty()
            val order = sender.sent.map { (payload, _) -> payloads.indexOf(payload) }
            order shouldBe order.sorted()
            payloads.forEachIndexed { i, payload -> sender.sent.count { it.first == payload } shouldBe scripts[i].size }
            sender.rejected shouldBe payloads.filterIndexed { i, _ -> scripts[i].last().isRefusal() }
        }
    }

    private fun EmptyResult<DataError>.isRetryable() = this is Result.Failure && error.isTransient

    private fun EmptyResult<DataError>.isRefusal() = this is Result.Failure && !error.isTransient

    /** Answers each payload's sends with its script, in turn; a payload sent after its script ran out fails the test. */
    private class ScriptedSender(scripts: Map<String, List<EmptyResult<DataError>>>) : PendingWriteSender {
        private val left = scripts.mapValues { ArrayDeque(it.value) }
        val sent = mutableListOf<Pair<String, String>>()
        val rejected = mutableListOf<String>()

        override suspend fun send(payload: String, requestKey: String): EmptyResult<DataError> {
            sent += payload to requestKey
            return left.getValue(payload).removeFirst()
        }

        override suspend fun onRejected(payload: String, error: DataError) {
            rejected += payload
        }
    }

    private companion object {
        const val KIND = "test.kind"
    }
}