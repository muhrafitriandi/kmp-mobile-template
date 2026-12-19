package com.yandey.kmplate.core.presentation.message

import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/**
 * The app's one queue of [UserMessage]s (one instance, bound by the app), shown one at a time by [UserMessageHost] at the
 * app root. Because it outlives every screen, a message sent just before navigating appears on the next screen, and no
 * screen re-implements a `ShowMessage` effect.
 *
 * Duplicates collapse: a message equal to one already queued (or on screen) joins it instead of queuing again, and both
 * callers get the same result. Thread-safe.
 */
class UserMessageController {
    private class Entry(val message: UserMessage) {
        val result = CompletableDeferred<MessageResult>()
    }

    private val queue = MutableStateFlow<List<Entry>>(emptyList())

    /** The message to show now, or null. Read by [UserMessageHost]. */
    val current: Flow<UserMessage?> = queue.map { it.firstOrNull()?.message }.distinctUntilChanged()

    /** Queues [message] and returns at once: for a message whose action nobody waits for. */
    fun post(message: UserMessage) {
        enqueue(message)
    }

    /** Queues [text] as a plain [UserMessage] (no action, short) and returns at once: the common case, a failure or a confirmation. */
    fun post(text: UiText) {
        enqueue(UserMessage(text))
    }

    /**
     * Queues [message] and suspends until it is dismissed or its action is tapped. Cancelling the caller (its ViewModel is
     * cleared) doesn't remove the message: it is still shown, and its result goes to nobody.
     */
    suspend fun show(message: UserMessage): MessageResult = enqueue(message).result.await()

    /** Called by [UserMessageHost] when the shown [message] ends; the next one, if any, becomes [current]. */
    fun onResult(message: UserMessage, result: MessageResult) {
        var finished: Entry? = null
        queue.update { entries ->
            val head = entries.firstOrNull()?.takeIf { it.message == message } ?: return@update entries
            finished = head
            entries.drop(1)
        }
        finished?.result?.complete(result)
    }

    private fun enqueue(message: UserMessage): Entry {
        val candidate = Entry(message)
        val entries = queue.updateAndGet { entries -> if (entries.any { it.message == message }) entries else entries + candidate }
        return entries.first { it.message == message }
    }
}