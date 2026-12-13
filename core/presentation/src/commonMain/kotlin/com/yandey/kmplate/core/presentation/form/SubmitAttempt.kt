package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid
import com.yandey.kmplate.core.presentation.generated.resources.error_unknown
import com.yandey.kmplate.core.presentation.text.UiText

/** The outcome of [attemptSubmit]: the form to put in state, and either the values to submit or the field to focus. */
@Immutable
public sealed interface SubmitAttempt<K : Enum<K>> {
    /** The form with every error now visible. */
    public val state: FormState<K>

    /**
     * Everything passes: hand [values] to the use case, inside `launchSingle(busy = …)`.
     *
     * @property values The parsed values to submit.
     */
    public data class Ready<K : Enum<K>>(
        override val state: FormState<K>,
        val values: ValidForm<K>,
    ) : SubmitAttempt<K>

    /**
     * Something blocks the submit: focus [firstInvalidField] (the screen scrolls to it). It is null when no field is invalid but
     * an async check is still running or a submit is already in flight.
     *
     * @property firstInvalidField The field to focus, or null.
     */
    public data class Blocked<K : Enum<K>>(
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
public fun <K : Enum<K>> FormState<K>.attemptSubmit(schema: FormSchema<K>): SubmitAttempt<K> {
    val attempted = onSubmitAttempt(schema)
    val values = attempted.validatedValues(schema)
    return if (values != null && !submitting) SubmitAttempt.Ready(attempted, values) else SubmitAttempt.Blocked(attempted, attempted.firstInvalidField)
}

/**
 * What [withServerFieldErrors] did: [state] has the errors that name one of this form's fields, [firstField] is the first of
 * them in form order (focus it), and [unmatched] are the ones that name no field here (show them as a message).
 *
 * @property state The form with the server's errors on their fields.
 * @property firstField The first field with an error: where focus goes, or null.
 * @property unmatched Errors naming no field of this form.
 */
public data class ServerFieldErrors<K : Enum<K>>(
    val state: FormState<K>,
    val firstField: K?,
    val unmatched: List<DataError.Api.FieldError>,
) {
    /** The [unmatched] errors as one message (the backend's texts, or the generic error when none has text); null when none. */
    val unmatchedMessage: UiText?
        get() = if (unmatched.isEmpty()) null else joined(unmatched.mapNotNull { it.message }) ?: UiText.Resource(Res.string.error_unknown)
}

/**
 * Puts a backend's field errors (`DataError.Api.fieldErrors`, carried by the feature's error) on the fields [fieldOf] maps
 * them to, each with the backend's own text, shown as it is: the API writes it for users. Two errors on one field are joined
 * with a newline; an error without text gets the generic message. Each error gives way to the rules when its field changes.
 */
public fun <K : Enum<K>> FormState<K>.withServerFieldErrors(errors: List<DataError.Api.FieldError>, fieldOf: (String) -> K?): ServerFieldErrors<K> {
    val matched = errors.mapNotNull { error -> fieldOf(error.field)?.let { it to error.message } }
    val texts = matched.groupBy({ it.first }, { it.second }).mapValues { (_, messages) -> serverText(messages.filterNotNull()) }
    return ServerFieldErrors(
        state = withFieldErrors(texts),
        firstField = fields.keys.firstOrNull { it in texts },
        unmatched = errors.filter { fieldOf(it.field) == null },
    )
}

private fun serverText(messages: List<String>): UiText = joined(messages) ?: UiText.Resource(Res.string.common_validation_invalid)

private fun joined(messages: List<String>): UiText? = messages.filter { it.isNotBlank() }.joinToString("\n").ifEmpty { null }?.let(UiText::Dynamic)