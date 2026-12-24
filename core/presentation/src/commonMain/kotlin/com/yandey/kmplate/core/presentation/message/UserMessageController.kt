package com.yandey.kmplate.core.presentation.message

import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.flow.Flow

/**
 * The app's one queue of [UserMessage]s (one instance, bound by the app), shown one at a time by [UserMessageHost] at the
 * app root. Because it outlives every screen, a message sent just before navigating appears on the next screen, and no
 * screen re-implements a `ShowMessage` effect.
 *
 * Duplicates collapse: a message equal to one already queued (or on screen) joins it instead of queuing again, and both
 * callers get the same result. Thread-safe.
 */
class UserMessageController {
    private val queue = ResultQueue<UserMessage, MessageResult>()

    /** The message to show now, or null. */
    val current: Flow<UserMessage?> = queue.current

    /** The same for [UserMessageHost], which must also notice an equal message shown again. */
    internal val head = queue.head

    /** Queues [message] and returns at once: for a message whose action nobody waits for. */
    fun post(message: UserMessage): Unit = queue.add(message)

    /** Queues [text] as a plain [UserMessage] (no action, short) and returns at once: the common case, a failure or a confirmation. */
    fun post(text: UiText): Unit = queue.add(UserMessage(text))

    /**
     * Queues [message] and suspends until it is dismissed or its action is tapped. Cancelling the caller (its ViewModel is
     * cleared) doesn't remove the message: it is still shown, and its result goes to nobody.
     */
    suspend fun show(message: UserMessage): MessageResult = queue.show(message)

    /** Called by [UserMessageHost] when the shown [message] ends; the next one, if any, becomes [current]. */
    fun onResult(message: UserMessage, result: MessageResult): Unit = queue.finish(message, result)
}