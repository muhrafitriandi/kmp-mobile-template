package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.validation.AsyncValidation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How long a field waits for the user to stop typing before its async check runs. */
public val ASYNC_CHECK_DEBOUNCE: Duration = 400.milliseconds

/**
 * Runs this schema's async checks for the form inside a ViewModel's [state] (ADR 0012). Call it once, in `init`:
 *
 * ```
 * init {
 *     form.schema.runAsyncChecks(viewModelScope, state, form = { it.form }) { change -> updateState { copy(form = change(form)) } }
 * }
 * ```
 *
 * A check starts only when the field's sync rules pass (the reducers mark it [AsyncCheck.Checking]), waits [debounce], and is
 * cancelled when the value changes again, so only the latest value's result lands. An [AsyncValidation.Unavailable] result is
 * shown as a hint and never makes the field invalid. A result for a value the user has since changed is dropped.
 */
public fun <S, K : Enum<K>> FormSchema<K>.runAsyncChecks(
    scope: CoroutineScope,
    state: StateFlow<S>,
    form: (S) -> FormState<K>,
    debounce: Duration = ASYNC_CHECK_DEBOUNCE,
    update: ((FormState<K>) -> FormState<K>) -> Unit,
): Job = scope.launch {
    asyncKeys.forEach { key ->
        val check = checkNotNull(spec(key).asyncCheck)
        launch {
            state.map { form(it) }
                .distinctUntilChangedBy { it[key].isValidating to it[key].text }
                .collectLatest { snapshot ->
                    if (!snapshot[key].isValidating) return@collectLatest
                    delay(debounce)
                    val checkedText = snapshot[key].text
                    val result = check(snapshot) ?: return@collectLatest
                    update { current ->
                        // collectLatest already cancels a check whose input changed; this guard also covers a state that another
                        // thread changed between the check's return and this update (a mutation pass can't tell the two apart).
                        val stillCurrent = current[key].isValidating && current[key].text == checkedText
                        if (stillCurrent) current.withAsyncResult(this@runAsyncChecks, key, result) else current
                    }
                }
        }
    }
}

/** Puts a finished async check on its field: an invalid result becomes the field's error, an unavailable one a hint. */
internal fun <K : Enum<K>> FormState<K>.withAsyncResult(
    schema: FormSchema<K>,
    key: K,
    result: AsyncValidation<*>,
): FormState<K> {
    val field = get(key)
    val next = when (result) {
        AsyncValidation.Valid -> field.copy(async = AsyncCheck.Done)
        is AsyncValidation.Invalid -> field.copy(async = AsyncCheck.Done, error = schema.messageFor(result.error))
        is AsyncValidation.Unavailable -> field.copy(async = AsyncCheck.Unavailable(AsyncUnavailableMessage))
    }
    return copy(fields = fields + (key to next))
}