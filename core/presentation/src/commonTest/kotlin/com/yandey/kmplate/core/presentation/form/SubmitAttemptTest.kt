package com.yandey.kmplate.core.presentation.form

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
    fun aServerFieldError_landsOnTheMappedField_orIsLeftToTheCaller() {
        val state = schema.initialState()
        val fieldOf = { name: String -> F.USERNAME.takeIf { name == "username" } }

        state.withServerFieldError("username", "Already taken", fieldOf).shouldNotBeNull()[F.USERNAME].visibleError shouldBe
            UiText.Dynamic("Already taken")
        state.withServerFieldError("username", " ", fieldOf).shouldNotBeNull()[F.USERNAME].visibleError shouldBe
            UiText.Resource(Res.string.common_validation_invalid)
        state.withServerFieldError("email", "Bad", fieldOf).shouldBeNull()
        state.withServerFieldError(null, "Bad", fieldOf).shouldBeNull()
    }
}