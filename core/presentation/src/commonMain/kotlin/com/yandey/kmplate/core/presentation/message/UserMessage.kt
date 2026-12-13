package com.yandey.kmplate.core.presentation.message

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.presentation.text.UiText

/** How long a [UserMessage] stays, like the design system's `MessageBar` durations. */
public enum class MessageDuration { Short, Long, Indefinite }

/**
 * A short message over the current screen (a snackbar): a failure of secondary work over content (ADR 0011), or a
 * confirmation. Two equal messages are one: showing one that is already queued doesn't show it twice.
 *
 * @property text The message.
 * @property actionLabel The button, e.g. "Retry"; `show` returns [MessageResult.ActionPerformed] when it is tapped.
 * @property duration How long it stays: short without an action, long with one, by default.
 */
@Immutable
public data class UserMessage(
    val text: UiText,
    val actionLabel: UiText? = null,
    val duration: MessageDuration = if (actionLabel == null) MessageDuration.Short else MessageDuration.Long,
)

/** How a shown message ended: dismissed or timed out, or its action tapped. */
public enum class MessageResult { Dismissed, ActionPerformed }