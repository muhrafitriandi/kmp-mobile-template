package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid
import com.yandey.kmplate.core.presentation.text.UiText

/** The outcome of [attemptSubmit]: the form to put in state, and either the values to submit or the field to focus. */
@Immutable
sealed interface SubmitAttempt<K : Enum<K>> {
    /** The form with every error now visible. */
    val state: FormState<K>

    /** Everything passes: hand [values] to the use case, inside `launchSingle(busy = …)`. */
    data class Ready<K : Enum<K>>(
        override val state: FormState<K>,
        val values: ValidForm<K>,
    ) : SubmitAttempt<K>

    /**
     * Something blocks the submit: focus [firstInvalidField] (the screen scrolls to it). It is null when no field is invalid but
     * an async check is still running or a submit is already in flight.
     */
    data class Blocked<K : Enum<K>>(
        override val state: FormState<K>,
        val firstInvalidField: K?,
    ) : SubmitAttempt<K>
}

/**
 * The submit flow in one call: shows every error ([onSubmitAttempt]), then returns the parsed values or the field to focus.
 *
 * ```
 * when (val attempt = state.value.form.attemptSubmit(form.schema)) {
 *     is SubmitAttempt.Blocked -> { updateState { copy(form = attempt.state) }; attempt.firstInvalidField?.let { sendEffect(Focus(it)) } }
 *     is SubmitAttempt.Ready -> { updateState { copy(form = attempt.state) }; launchSingle(SUBMIT, busy = …) { save(attempt.values[form.age]) } }
 * }
 * ```
 */
fun <K : Enum<K>> FormState<K>.attemptSubmit(schema: FormSchema<K>): SubmitAttempt<K> {
    val attempted = onSubmitAttempt(schema)
    val values = attempted.validatedValues(schema)
    return if (values != null && !submitting) SubmitAttempt.Ready(attempted, values) else SubmitAttempt.Blocked(attempted, attempted.firstInvalidField)
}

/**
 * Puts a server-side field error (a `DataError.Api` with a `field`, promoted by the feature) on the field [fieldOf] maps it to,
 * with the backend's user-facing [message] or the generic one. Returns null when the field isn't one of this form's: show the
 * error as a message instead.
 */
fun <K : Enum<K>> FormState<K>.withServerFieldError(
    field: String?,
    message: String?,
    fieldOf: (String) -> K?,
): FormState<K>? {
    val key = field?.let(fieldOf) ?: return null
    val text = message?.takeIf { it.isNotBlank() }?.let(UiText::Dynamic) ?: UiText.Resource(Res.string.common_validation_invalid)
    return withFieldErrors(mapOf(key to text))
}