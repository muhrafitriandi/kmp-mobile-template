package com.yandey.kmplate.core.common.coroutines

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SingleFlightTest {
    private val flight = SingleFlight<String, Int>()
    private var calls = 0
    private var gate = CompletableDeferred<Unit>()

    private suspend fun slowCall(result: Int = 1): Int {
        calls++
        gate.await()
        return result
    }

    @Test
    fun concurrentCallers_ofTheSameKey_shareOneCall() = runTest {
        val callers = List(5) { async { flight.run("feed") { slowCall(result = 42) } } }
        runCurrent()
        gate.complete(Unit)

        callers.awaitAll() shouldBe List(5) { 42 }
        calls shouldBe 1
    }

    @Test
    fun differentKeys_runSeparately() = runTest {
        val first = async { flight.run("a") { slowCall(1) } }
        val second = async { flight.run("b") { slowCall(2) } }
        runCurrent()
        gate.complete(Unit)

        listOf(first.await(), second.await()) shouldBe listOf(1, 2)
        calls shouldBe 2
    }

    @Test
    fun aFinishedCall_isNotCached_theNextCallerRunsAgain() = runTest {
        gate.complete(Unit)

        flight.run("feed") { slowCall(1) } shouldBe 1
        flight.run("feed") { slowCall(2) } shouldBe 2
        calls shouldBe 2
    }

    @Test
    fun aFailure_reachesEveryWaitingCaller_andIsNotCached() = runTest {
        val callers = List(3) {
            async { shouldThrow<IllegalStateException> { flight.run("feed") { slowCall().also { error("boom") } } } }
        }
        runCurrent()
        gate.complete(Unit)

        callers.awaitAll().map { it.message } shouldBe List(3) { "boom" }
        calls shouldBe 1
        flight.run("feed") { slowCall(7) } shouldBe 7
    }

    @Test
    fun aCancelledWaiter_doesNotCancelTheCall() = runTest {
        val leader = async { flight.run("feed") { slowCall(3) } }
        val waiter = async { flight.run("feed") { slowCall(4) } }
        runCurrent()

        waiter.cancel()
        gate.complete(Unit)

        leader.await() shouldBe 3
        waiter.isCancelled shouldBe true
        calls shouldBe 1
    }

    @Test
    fun whenTheRunningCallerIsCancelled_aWaiterRunsTheCallAgain() = runTest {
        val leader = async { flight.run("feed") { slowCall(5) } }
        runCurrent()
        val waiter = async { flight.run("feed") { slowCall(6) } }
        runCurrent()

        leader.cancel()
        runCurrent()
        gate.complete(Unit)

        waiter.await() shouldBe 6
        leader.isCancelled shouldBe true
        calls shouldBe 2
    }
}