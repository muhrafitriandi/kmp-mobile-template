package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.text.UiText

// Pure reducers over FormState (ADR 0012): no coroutines, no Compose. A ViewModel calls them inside updateState { }.

/** The user typed in a text field: it and its dependents are re-validated. */
public fun <K : Enum<K>> FormState<K>.onChange(
    schema: FormSchema<K>,
    key: K,
    text: String,
): FormState<K> {
    require(schema.spec(key).kind == FieldKind.Text) { "$key is not a text field" }
    if (text == get(key).text) return this
    return update(key) { it.copy(text = text, dirty = true) }.revalidate(schema, schema.affectedBy(key))
}

/** The user toggled a checkbox: it and its dependents are re-validated. */
public fun <K : Enum<K>> FormState<K>.onCheckedChange(
    schema: FormSchema<K>,
    key: K,
    checked: Boolean,
): FormState<K> {
    require(schema.spec(key).kind == FieldKind.Checkbox) { "$key is not a checkbox" }
    if (checked == get(key).checked) return this
    return update(key) { it.copy(checked = checked, dirty = true) }.revalidate(schema, schema.affectedBy(key))
}

/** The user left a field: it counts as touched, which [ErrorDisplay.AfterBlur] and [ErrorDisplay.Live] read. */
public fun <K : Enum<K>> FormState<K>.onBlur(schema: FormSchema<K>, key: K): FormState<K> =
    if (get(key).touched) this else update(key) { it.copy(touched = true) }.withDisplay(schema)

/** The user asked to submit: every error becomes visible, and stays live from now on. Then call [validatedValues]. */
public fun <K : Enum<K>> FormState<K>.onSubmitAttempt(schema: FormSchema<K>): FormState<K> = copy(submitAttempted = true).withDisplay(schema)

/**
 * Errors the server returned for fields (a `DataError.Api` whose `field` maps to [K]). Each is shown at once and replaced by the
 * rules' result as soon as the user changes that field.
 */
public fun <K : Enum<K>> FormState<K>.withFieldErrors(errors: Map<K, UiText>): FormState<K> =
    copy(fields = fields.mapValues { (key, field) -> errors[key]?.let { field.copy(error = it, showError = true) } ?: field })

/**
 * The typed, parsed values, or null while any field is invalid or still checking. What the ViewModel passes to the use case:
 * `values[form.age]` is the `Int` the age rule returned, never the raw text again.
 */
public fun <K : Enum<K>> FormState<K>.validatedValues(schema: FormSchema<K>): ValidForm<K>? {
    if (!isValid || fields.values.any { it.isValidating }) return null
    val results = schema.keys.associateWith { key -> schema.spec(key).validate(this) }
    return if (results.values.all { it is Result.Success }) ValidForm(results.mapValues { (_, result) -> (result as Result.Success).data }) else null
}

/** A form's parsed values, read through its typed [Field] handles. */
public class ValidForm<K : Enum<K>> internal constructor(private val outputs: Map<K, Any?>) {
    /** The parsed value of [field]. */
    @Suppress("UNCHECKED_CAST") // Field<K, O> is only created by FormSchema with the rule whose output is stored under its key.
    public operator fun <O> get(field: Field<K, O>): O = outputs.getValue(field.key) as O
}

/** Runs the sync rules of [keys] against the current values, and marks an async check as needed where they pass. */
internal fun <K : Enum<K>> FormState<K>.revalidate(schema: FormSchema<K>, keys: Collection<K>): FormState<K> {
    val next = fields.toMutableMap()
    keys.forEach { key ->
        val spec = schema.spec(key)
        val result = spec.validate(this)
        next[key] = next.getValue(key).copy(
            error = (result as? Result.Failure)?.error?.let(schema::messageFor),
            async = if (result is Result.Success && spec.asyncCheck != null) AsyncCheck.Checking else AsyncCheck.Idle,
        )
    }
    return copy(fields = next).withDisplay(schema)
}

private fun <K : Enum<K>> FormState<K>.update(key: K, transform: (FieldState) -> FieldState): FormState<K> = copy(fields = fields + (key to transform(get(key))))

/** The one place the [ErrorDisplay] policy is applied. */
private fun <K : Enum<K>> FormState<K>.withDisplay(schema: FormSchema<K>): FormState<K> = copy(
    fields = fields.mapValues { (_, field) ->
        val show = submitAttempted || when (schema.errorDisplay) {
            ErrorDisplay.AfterSubmit -> false
            ErrorDisplay.AfterBlur -> field.touched
            ErrorDisplay.Live -> field.touched || field.dirty
        }
        if (show == field.showError) field else field.copy(showError = show)
    },
)