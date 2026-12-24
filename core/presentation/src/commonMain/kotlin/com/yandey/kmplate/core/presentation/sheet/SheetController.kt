package com.yandey.kmplate.core.presentation.sheet

import com.yandey.kmplate.core.presentation.message.ResultQueue
import kotlinx.coroutines.flow.Flow

/**
 * The app's one queue of [SheetMessage]s (one instance, bound by the app), shown one at a time by [SheetHost] at the app
 * root, the way `UserMessageController` does it for short messages. A sheet interrupts the user: use it for something they
 * must read or decide, and a user message for everything else.
 *
 * An equal message that is already queued or on screen isn't shown twice; every caller gets its result.
 */
class SheetController {
    private val queue = ResultQueue<SheetMessage, SheetResult>()

    /** The sheet to show now, or null. */
    val current: Flow<SheetMessage?> = queue.current

    /** The same for [SheetHost], which must also notice an equal sheet shown again. */
    internal val head = queue.head

    /** Queues [message] and returns at once: for a sheet that only informs. */
    fun post(message: SheetMessage): Unit = queue.add(message)

    /**
     * Queues [message] and suspends until the user taps a button or dismisses it. Cancelling the caller (its ViewModel is
     * cleared) doesn't remove the sheet: it is still shown, and its result goes to nobody.
     */
    suspend fun show(message: SheetMessage): SheetResult = queue.show(message)

    /** Called by [SheetHost] when the shown [message] ends; the next one, if any, becomes [current]. */
    fun onResult(message: SheetMessage, result: SheetResult): Unit = queue.finish(message, result)
}