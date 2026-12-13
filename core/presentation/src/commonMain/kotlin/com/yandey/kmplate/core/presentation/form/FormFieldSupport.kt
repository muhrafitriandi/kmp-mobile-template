package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_checking
import com.yandey.kmplate.core.presentation.text.asString
import org.jetbrains.compose.resources.stringResource

/** The line under a field: its visible error, else the async check's progress or hint, else the screen's own [helper] text. */
@Composable
internal fun FieldState.supportingText(helper: String?): String? = visibleError?.asString() ?: when (val check = async) {
    AsyncCheck.Checking -> stringResource(Res.string.common_validation_checking)
    is AsyncCheck.Unavailable -> check.message.asString()
    AsyncCheck.Idle, AsyncCheck.Done -> null
} ?: helper

/**
 * What every adapter adds to the input: focus from [FormFocus], the user leaving the field reported as [onBlur] (which marks it
 * touched), and the visible [error] announced by screen readers. A plain `Modifier` chain built in a composable, not `composed`.
 */
@Composable
internal fun fieldModifier(
    modifier: Modifier,
    focusRequester: FocusRequester?,
    error: String?,
    onBlur: () -> Unit,
): Modifier {
    val currentOnBlur by rememberUpdatedState(onBlur)
    val tracker = remember { FocusTracker() }
    return modifier
        .then(if (focusRequester == null) Modifier else Modifier.focusRequester(focusRequester))
        .onFocusChanged { state ->
            when {
                state.hasFocus -> tracker.hadFocus = true

                tracker.hadFocus -> {
                    tracker.hadFocus = false
                    currentOnBlur()
                }
            }
        }
        .semantics { if (error != null) error(error) }
}

/** Whether the field had focus, so losing it counts as leaving it (a field that never had focus isn't "blurred"). */
private class FocusTracker {
    var hadFocus = false
}