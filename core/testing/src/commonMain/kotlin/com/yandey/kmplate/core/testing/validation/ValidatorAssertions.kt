package com.yandey.kmplate.core.testing.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.Validator
import io.kotest.assertions.fail
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

/** Asserts that [input] passes, and returns the parsed value for the next assertion: `age.assertValid(" 21 ") shouldBe 21`. */
fun <I, O> Validator<I, O, *>.assertValid(input: I): O = when (val result = validate(input)) {
    is Result.Success -> result.data
    is Result.Failure -> fail("expected [$input] to be valid, but it failed with ${result.error}")
}

/** Asserts that [input] fails, and returns the error: `username.assertInvalid("short") shouldBe TooShort(8)`. */
fun <I, E : Error> Validator<I, *, E>.assertInvalid(input: I): E = when (val result = validate(input)) {
    is Result.Success -> fail("expected [$input] to be invalid, but it passed as ${result.data}")
    is Result.Failure -> result.error
}

/** Table style: every row's input passes and parses to the row's output. Each failure names its input. */
fun <I, O> Validator<I, O, *>.shouldAccept(vararg rows: Pair<I, O>) = rows.forEach { (input, output) ->
    withClue("input=[$input]") { assertValid(input) shouldBe output }
}

/** Table style: every row's input fails with the row's error. Each failure names its input. */
fun <I, E : Error> Validator<I, *, E>.shouldReject(vararg rows: Pair<I, E>) = rows.forEach { (input, error) ->
    withClue("input=[$input]") { assertInvalid(input) shouldBe error }
}

/** Table style: every input fails, whatever the error: `username.shouldRejectAll(AdversarialInputs.blank)`. */
fun <I> Validator<I, *, *>.shouldRejectAll(inputs: Iterable<I>) = inputs.forEach { input ->
    withClue("input=[$input]") { validate(input) as? Result.Failure ?: fail("expected [$input] to be invalid") }
}