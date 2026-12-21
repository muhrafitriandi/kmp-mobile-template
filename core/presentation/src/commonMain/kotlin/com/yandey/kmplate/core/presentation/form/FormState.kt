package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.presentation.text.UiText

/** Where a field's async check stands (ADR 0012). Only [Checking] blocks submit; [Unavailable] is never "invalid". */
@Immutable
sealed interface AsyncCheck {
    /** No async rule, or its sync rules fail, so there is nothing to check. */
    data object Idle : AsyncCheck

    /** Waiting out the debounce or running. The field shows a progress indicator and submit waits. */
    data object Checking : AsyncCheck

    /** The check finished; a failure became the field's [FieldState.error]. */
    data object Done : AsyncCheck

    /**
     * The check couldn't run (offline): shown as a hint, and the server decides on submit.
     *
     * @property message Why the check couldn't run.
     */
    data class Unavailable(val message: UiText) : AsyncCheck
}

/**
 * One field: the raw input, its current error (always computed, shown only per the form's [ErrorDisplay]) and the flags the policy
 * reads. Bind it to a design-system input with the adapters in `form/`.
 */
@Immutable
data class FieldState(
    /** The raw input of a text field. */
    val text: String = "",
    /** Whether a checkbox or switch is on. */
    val checked: Boolean = false,
    /** The current rule failure, or null. Hidden until [showError]. */
    val error: UiText? = null,
    /** Set by the reducers from the form's [ErrorDisplay], [touched], [dirty] and the first submit. */
    val showError: Boolean = false,
    /** The user left the field at least once. */
    val touched: Boolean = false,
    /** The user changed the value at least once. */
    val dirty: Boolean = false,
    /** Where the field's async check stands. */
    val async: AsyncCheck = AsyncCheck.Idle,
) {
    /** What the screen shows under the input. */
    val visibleError: UiText? get() = error.takeIf { showError }

    /** An async check is running: the field shows progress and submit waits. */
    val isValidating: Boolean get() = async == AsyncCheck.Checking
}

/**
 * A whole form in the screen's `UiState`. Change it only through the pure reducers (`onChange`, `onBlur`, `onSubmitAttempt`,
 * `withFieldErrors`), which re-validate the changed field and the fields that depend on it. Validity is derived, never stored.
 */
@Immutable
data class FormState<K : Enum<K>>(
    /** Every field, in declaration order. */
    val fields: Map<K, FieldState>,
    /** The user tried to submit at least once. */
    val submitAttempted: Boolean = false,
    /** The submit call is running: set by the ViewModel's `launchSingle(busy = …)`. */
    val submitting: Boolean = false,
) : FormValues<K> {
    /** The state of [key]'s field. */
    operator fun get(key: K): FieldState = checkNotNull(fields[key]) { "$key is not a field of this form" }

    override fun text(key: K): String = get(key).text

    override fun checked(key: K): Boolean = get(key).checked

    /** Every field passes its rules (async failures included). */
    val isValid: Boolean get() = fields.values.all { it.error == null }

    /** Valid, no async check running, and not already submitting: what the submit button's `enabled` reads. */
    val canSubmit: Boolean get() = isValid && fields.values.none { it.isValidating } && !submitting

    /** The user changed a field: leaving now would throw the edits away ([UnsavedChangesGuard]). */
    val edited: Boolean get() = fields.values.any { it.dirty }

    /** The first invalid field in declaration order: where the screen moves focus after a failed submit. */
    val firstInvalidField: K? get() = fields.entries.firstOrNull { it.value.error != null }?.key
}