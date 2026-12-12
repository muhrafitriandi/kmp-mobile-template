package com.yandey.kmplate.core.testing.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.AsyncValidator
import kotlinx.coroutines.CompletableDeferred

/**
 * An [AsyncValidator] for form tests: answers [result], records every input in [calls], and with [hold] set waits until the test
 * completes it, so the "checking" state can be asserted while the check runs.
 */
class FakeAsyncValidator<I, E : Error>(var result: AsyncValidation<E> = AsyncValidation.Valid) : AsyncValidator<I, E> {
    val calls = mutableListOf<I>()

    var hold: CompletableDeferred<Unit>? = null

    override suspend fun validate(input: I): AsyncValidation<E> {
        calls += input
        hold?.await()
        return result
    }
}