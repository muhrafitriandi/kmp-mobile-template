package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.AsyncValidator
import com.yandey.kmplate.core.common.validation.Normalize
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.int
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.common.validation.then
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid
import com.yandey.kmplate.core.presentation.generated.resources.error_unknown
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

class SubmitAttemptTest {
    private enum class F { AGE, USERNAME }

    private val schema = FormSchema<F>()
    private val age = schema.text(F.AGE, Normalize.trim() then Rules.int())
    private val username = schema.text(F.USERNAME, Rules.length(min = 3))

    @Test
    fun aValidForm_isReady_withTheParsedValues_andEveryErrorShown() {
        val attempt = schema.initialState().onChange(schema, F.AGE, " 30 ").onChange(schema, F.USERNAME, "ada").attemptSubmit(schema)

        val ready = attempt.shouldBeInstanceOf<SubmitAttempt.Ready<F>>()
        ready.values[age] shouldBe 30
        ready.values[username] shouldBe "ada"
        ready.state.submitAttempted shouldBe true
    }

    @Test
    fun anInvalidForm_isBlocked_andNamesTheFirstInvalidFieldToFocus() {
        val attempt = schema.initialState().onChange(schema, F.AGE, "30").attemptSubmit(schema)

        val blocked = attempt.shouldBeInstanceOf<SubmitAttempt.Blocked<F>>()
        blocked.firstInvalidField shouldBe F.USERNAME
        blocked.state[F.USERNAME].visibleError.shouldNotBeNull()
    }

    @Test
    fun aRunningCheck_orAnInFlightSubmit_blocksWithoutAFieldToFocus() {
        val withCheck = FormSchema<F>().apply { text(F.USERNAME, Rules.length(min = 1), async = AsyncValidator<String, Error> { AsyncValidation.Valid }) }
        val checking = withCheck.initialState().onChange(withCheck, F.USERNAME, "a").attemptSubmit(withCheck)
        checking.shouldBeInstanceOf<SubmitAttempt.Blocked<F>>().firstInvalidField.shouldBeNull()

        val valid = schema.initialState().onChange(schema, F.AGE, "1").onChange(schema, F.USERNAME, "ada")
        valid.copy(submitting = true).attemptSubmit(schema).shouldBeInstanceOf<SubmitAttempt.Blocked<F>>().firstInvalidField.shouldBeNull()
    }

    @Test
    fun serverFieldErrors_landOnTheirFields_withTheApisText_andTheRestIsLeftToTheCaller() {
        val fieldOf = { name: String -> mapOf("age" to F.AGE, "username" to F.USERNAME)[name] }
        val errors = listOf(
            DataError.Api.FieldError("username", "Already taken"),
            DataError.Api.FieldError("age", "Must be 18 or over"),
            DataError.Api.FieldError("username", "Reserved word"),
            DataError.Api.FieldError("nickname", "Too rude"),
        )

        val result = schema.initialState().withServerFieldErrors(errors, fieldOf)

        result.state[F.USERNAME].visibleError shouldBe UiText.Dynamic("Already taken\nReserved word")
        result.state[F.AGE].visibleError shouldBe UiText.Dynamic("Must be 18 or over")
        result.firstField shouldBe F.AGE
        result.unmatched shouldBe listOf(DataError.Api.FieldError("nickname", "Too rude"))
        result.unmatchedMessage shouldBe UiText.Dynamic("Too rude")
    }

    @Test
    fun aServerFieldError_withoutText_getsTheGenericMessage_andChangingTheFieldClearsIt() {
        val fieldOf = { name: String -> F.USERNAME.takeIf { name == "username" } }
        val state = schema.initialState().onChange(schema, F.USERNAME, "ada")

        val result = state.withServerFieldErrors(listOf(DataError.Api.FieldError("username", " ")), fieldOf)

        result.state[F.USERNAME].visibleError shouldBe UiText.Resource(Res.string.common_validation_invalid)
        result.state.onChange(schema, F.USERNAME, "grace")[F.USERNAME].error.shouldBeNull()
        state.withServerFieldErrors(listOf(DataError.Api.FieldError("nickname")), fieldOf).unmatchedMessage shouldBe
            UiText.Resource(Res.string.error_unknown)
    }

    @Test
    fun noServerFieldErrors_changeNothing() {
        val state = schema.initialState()

        val result = state.withServerFieldErrors(emptyList()) { F.USERNAME }

        result shouldBe ServerFieldErrors(state, firstField = null, unmatched = emptyList())
        result.unmatchedMessage.shouldBeNull()
    }
}