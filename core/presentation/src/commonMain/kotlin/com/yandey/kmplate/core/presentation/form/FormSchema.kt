package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.AsyncValidator
import com.yandey.kmplate.core.common.validation.Validator
import com.yandey.kmplate.core.presentation.text.UiText

/** When a field's error becomes visible. Before the first submit, a field the user hasn't touched never shows one. */
public enum class ErrorDisplay {
    /** After the first submit attempt, then live. The default. */
    AfterSubmit,

    /** Once the user leaves the field (or submits), then live. Use it when submit stays disabled until the form is valid. */
    AfterBlur,

    /** As soon as the user types in the field. */
    Live,
}

/**
 * A typed handle to one field of a [FormSchema]: `form.validatedValues(schema)?.get(age)` is an `Int`, no cast.
 *
 * @property key The field it reads.
 */
public class Field<K : Enum<K>, out O> internal constructor(public val key: K)

/** Read access to a form's current raw values, for a cross-field rule. [FormState] implements it. */
public interface FormValues<K : Enum<K>> {
    /** The raw text of [key]'s field. */
    public fun text(key: K): String

    /** Whether [key]'s checkbox or switch is on. */
    public fun checked(key: K): Boolean
}

/**
 * Declares a form: one entry per field of the screen's field enum [K], each with the rule that validates and parses it (ADR 0012,
 * kmp-form-validation). Declare it once, as `val`s of a class, and keep the [Field] handles for the typed output:
 *
 * ```
 * class ProfileForm(rules: ProfileRules) {
 *     val schema = FormSchema<ProfileField>(ErrorDisplay.AfterBlur)
 *     val age = schema.text(ProfileField.AGE, rules.age)
 *     val password = schema.text(ProfileField.PASSWORD, rules.password)
 *     val confirm = schema.crossField(ProfileField.CONFIRM, dependsOn = setOf(ProfileField.PASSWORD)) { form ->
 *         Rules.required() then Rules.sameAs(form.text(ProfileField.PASSWORD))
 *     }
 * }
 * ```
 *
 * The schema is frozen by its first use ([initialState]); declaring a field after that, twice, or depending on an undeclared field
 * throws. [messages] maps the form's own business errors to text; every [com.yandey.kmplate.core.common.validation.ValidationError]
 * already has a default message.
 */
public class FormSchema<K : Enum<K>>(
    /** When a field's error becomes visible. */
    public val errorDisplay: ErrorDisplay = ErrorDisplay.AfterSubmit,
    private val messages: (Error) -> UiText? = { null },
) {
    private val specs = LinkedHashMap<K, FieldSpec<K>>()
    private var dependents: Map<K, Set<K>> = emptyMap()
    private var frozen = false

    /** A text field validated by [rule]. [async] runs on the parsed value once [rule] passes (the orchestration is in `form/`). */
    public fun <O> text(
        key: K,
        rule: Validator<String, O, Error>,
        async: AsyncValidator<O, Error>? = null,
    ): Field<K, O> {
        val asyncCheck: (suspend (FormValues<K>) -> AsyncValidation<Error>?)? = if (async == null) {
            null
        } else {
            { values ->
                when (val parsed = rule.validate(values.text(key))) {
                    is Result.Success -> async.validate(parsed.data)
                    is Result.Failure -> null
                }
            }
        }
        return register(FieldSpec(key, FieldKind.Text, emptySet(), validate = { values -> rule.validate(values.text(key)) }, asyncCheck))
    }

    /** A checkbox validated by [rule] (`Rules.checked()` for terms that must be accepted). */
    public fun <O> checkbox(key: K, rule: Validator<Boolean, O, Error>): Field<K, O> = register(
        FieldSpec(key, FieldKind.Checkbox, emptySet(), validate = { values -> rule.validate(values.checked(key)) }, asyncCheck = null),
    )

    /** A text field whose rule reads other fields: re-validated whenever one of [dependsOn] changes (a password confirmation). */
    public fun <O> crossField(
        key: K,
        dependsOn: Set<K>,
        rule: (FormValues<K>) -> Validator<String, O, Error>,
    ): Field<K, O> {
        require(dependsOn.isNotEmpty() && key !in dependsOn) { "crossField $key needs other fields to depend on" }
        return register(
            FieldSpec(key, FieldKind.Text, dependsOn, validate = { values -> rule(values).validate(values.text(key)) }, asyncCheck = null),
        )
    }

    /** The state of a new form: every field validated (errors hidden), so `canSubmit` is false until every rule passes. */
    public fun initialState(text: Map<K, String> = emptyMap(), checked: Map<K, Boolean> = emptyMap()): FormState<K> {
        freeze()
        val fields = specs.keys.associateWith { key -> FieldState(text = text[key].orEmpty(), checked = checked[key] ?: false) }
        return FormState(fields).revalidate(this, specs.keys)
    }

    internal val keys: Set<K> get() = specs.keys

    /** The fields with an async check, in declaration order. */
    internal val asyncKeys: List<K> get() = specs.values.filter { it.asyncCheck != null }.map { it.key }

    internal fun spec(key: K): FieldSpec<K> = checkNotNull(specs[key]) { "$key is not a field of this form" }

    /** [key] and every field whose rule reads it, directly or through another field. */
    internal fun affectedBy(key: K): Set<K> {
        val result = linkedSetOf(key)
        val queue = ArrayDeque(listOf(key))
        while (queue.isNotEmpty()) dependents[queue.removeFirst()].orEmpty().forEach { if (result.add(it)) queue.addLast(it) }
        return result
    }

    /** The text for [error]: the form's own message for it, or the default one. */
    public fun messageFor(error: Error): UiText = messages(error) ?: error.defaultMessage(::messageFor)

    private fun <O> register(spec: FieldSpec<K>): Field<K, O> {
        check(!frozen) { "declare every field before the form is first used" }
        require(spec.key !in specs) { "${spec.key} is declared twice" }
        specs[spec.key] = spec
        return Field(spec.key)
    }

    private fun freeze() {
        if (frozen) return
        specs.values.forEach { spec -> spec.dependsOn.forEach { require(it in specs) { "${spec.key} depends on $it, which isn't declared" } } }
        dependents = specs.values.flatMap { spec -> spec.dependsOn.map { it to spec.key } }.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
        frozen = true
    }
}

internal enum class FieldKind { Text, Checkbox }

internal class FieldSpec<K : Enum<K>>(
    val key: K,
    val kind: FieldKind,
    val dependsOn: Set<K>,
    val validate: (FormValues<K>) -> Result<Any?, Error>,
    /** Null when the field has no async check. Returns null when the sync rules fail, so the check doesn't run. */
    val asyncCheck: (suspend (FormValues<K>) -> AsyncValidation<Error>?)?,
)