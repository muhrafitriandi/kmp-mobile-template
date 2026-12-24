package com.yandey.kmplate.core.presentation.message

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/**
 * Items shown to the user one at a time, each with a result for its caller: the queue behind `UserMessageController` and
 * `SheetController`. An item equal to one already queued (or on screen) joins it, and both callers get the same result.
 * Thread-safe.
 */
internal class ResultQueue<T : Any, R> {
    /** One request to show [item]. Compared by identity: an equal item shown again later is another entry. */
    class Entry<T, R>(val item: T) {
        val result = CompletableDeferred<R>()
    }

    private val entries = MutableStateFlow<List<Entry<T, R>>>(emptyList())

    /**
     * What to show now, or null. A host shows this and not only [current]: when the same item is shown again at once (a
     * retry that failed immediately), [current] doesn't change, and a host that waits for a change would show nothing.
     */
    val head: Flow<Entry<T, R>?> = entries.map { it.firstOrNull() }.distinctUntilChanged()

    /** The item to show now, or null. */
    val current: Flow<T?> = head.map { it?.item }.distinctUntilChanged()

    /** Queues [item] and returns at once. */
    fun add(item: T) {
        enqueue(item)
    }

    /** Queues [item] and suspends until [finish]. A cancelled caller leaves the item in the queue. */
    suspend fun show(item: T): R = enqueue(item).result.await()

    /** Ends [item] with [result] if it is the one on screen; the next one, if any, becomes [current]. */
    fun finish(item: T, result: R) {
        var finished: Entry<T, R>? = null
        entries.update { queued ->
            val head = queued.firstOrNull()?.takeIf { it.item == item } ?: return@update queued
            finished = head
            queued.drop(1)
        }
        finished?.result?.complete(result)
    }

    private fun enqueue(item: T): Entry<T, R> {
        val candidate = Entry<T, R>(item)
        val queued = entries.updateAndGet { queued -> if (queued.any { it.item == item }) queued else queued + candidate }
        return queued.first { it.item == item }
    }
}