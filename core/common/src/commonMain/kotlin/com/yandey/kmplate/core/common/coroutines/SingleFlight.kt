package com.yandey.kmplate.core.common.coroutines

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Concurrent callers of the same key share one call (kotlin-coroutines, "Single-flight"): the first caller runs `block`,
 * the others wait for its result. Nothing is cached: once the call ends, the next caller starts a new one.
 *
 * - A failure (thrown) reaches every waiting caller. Return a `Result` from `block` for expected failures.
 * - A cancelled caller only cancels itself. When the one running the call is cancelled, a waiting caller runs it again.
 */
public class SingleFlight<K, V> {
    private val mutex = Mutex()
    private val inFlight = mutableMapOf<K, CompletableDeferred<V>>()

    /** Runs [block] for [key], or waits for the call already running for it, and returns its value. */
    public suspend fun run(key: K, block: suspend () -> V): V {
        while (true) {
            var leader = false
            val call = mutex.withLock {
                inFlight.getOrPut(key) { CompletableDeferred<V>().also { leader = true } }
            }
            if (leader) return lead(key, call, block)
            try {
                return call.await()
            } catch (cancelled: CancellationException) {
                // Cancelled ourselves: stop. Otherwise the caller running the call was cancelled: loop and run it again.
                currentCoroutineContext().ensureActive()
                if (call.getCompletionExceptionOrNull() !is CancellationException) throw cancelled
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // Not handled: handed to the waiting callers, then rethrown (cancellation included).
    private suspend fun lead(key: K, call: CompletableDeferred<V>, block: suspend () -> V): V {
        try {
            val value = block()
            leave(key)
            call.complete(value)
            return value
        } catch (failure: Throwable) {
            leave(key)
            call.completeExceptionally(failure)
            throw failure
        }
    }

    // Leave the map before completing, so a caller arriving now starts a new call instead of reading this one.
    private suspend fun leave(key: K) = withContext(NonCancellable) { mutex.withLock { inFlight.remove(key) } }
}