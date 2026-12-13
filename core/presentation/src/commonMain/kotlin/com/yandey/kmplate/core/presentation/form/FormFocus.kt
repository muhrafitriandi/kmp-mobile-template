package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester

/**
 * One `FocusRequester` per field of a form, for moving focus to `SubmitAttempt.Blocked.firstInvalidField`. A focused text field
 * scrolls itself into view. Lay the form out in a `Column` with `verticalScroll`, not a lazy list: a field that isn't composed
 * can't take focus.
 */
@Stable
public class FormFocus<K : Enum<K>> internal constructor() {
    private val requesters = mutableMapOf<K, FocusRequester>()

    /** Pass it to the field's adapter. */
    public fun requester(key: K): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    /** Moves focus to [key]'s field. Call it from the screen's effect handler. */
    public fun focus(key: K): Boolean = requester(key).requestFocus()
}

/** A [FormFocus] for the form's field enum [K], kept across recompositions. */
@Composable
public fun <K : Enum<K>> rememberFormFocus(): FormFocus<K> = remember { FormFocus() }