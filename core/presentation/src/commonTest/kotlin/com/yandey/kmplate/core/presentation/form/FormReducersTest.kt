package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.AsyncValidator
import com.yandey.kmplate.core.common.validation.Normalize
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.common.validation.Validator
import com.yandey.kmplate.core.common.validation.atLeast
import com.yandey.kmplate.core.common.validation.checked
import com.yandey.kmplate.core.common.validation.int
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.common.validation.required
import com.yandey.kmplate.core.common.validation.sameAs
import com.yandey.kmplate.core.common.validation.then
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.test.Test

/** The reducers are pure: every test is plain function calls, no coroutines and no Compose. */
class FormReducersTest {
    private enum class F { AGE, USERNAME, PASSWORD, CONFIRM, TERMS }

    private class TestForm(
        display: ErrorDisplay = ErrorDisplay.AfterSubmit,
        usernameRuns: () -> Unit = {},
    ) {
        val schema = FormSchema<F>(display)
        val age = schema.text(F.AGE, Normalize.trim() then Rules.required() then Rules.int() then Rules.atLeast(18))
        val username = schema.text(
            F.USERNAME,
            Validator<String, String, Nothing> {
                usernameRuns()
                Result.Success(it)
            } then Normalize.trim() then Rules.length(min = 8),
        )
        val password = schema.text(F.PASSWORD, Rules.required() then Rules.length(min = 8))
        val confirm = schema.crossField(F.CONFIRM, dependsOn = setOf(F.PASSWORD)) { form -> Rules.required() then Rules.sameAs(form.text(F.PASSWORD)) }
        val terms = schema.checkbox(F.TERMS, Rules.checked())
    }

    private val form = TestForm()

    private fun FormState<F>.filled(schema: FormSchema<F>) = onChange(schema, F.AGE, " 21 ")
        .onChange(schema, F.USERNAME, "  astronaut  ")
        .onChange(schema, F.PASSWORD, "secret123")
        .onChange(schema, F.CONFIRM, "secret123")
        .onCheckedChange(schema, F.TERMS, true)

    private val required = ValidationError.Required.toUiText()

    @Test
    fun aNewForm_isValidatedButShowsNoError_andCannotSubmit() {
        val state = form.schema.initialState()

        state[F.AGE].error shouldBe required
        state[F.AGE].visibleError.shouldBeNull()
        state.isValid shouldBe false
        state.canSubmit shouldBe false
        state.firstInvalidField shouldBe F.AGE
    }

    @Test
    fun aNewField_isEmptyUncheckedAndUntouched_withNoErrorShown() {
        FieldState() shouldBe FieldState(text = "", checked = false, error = null, showError = false, touched = false, dirty = false)
        form.schema.initialState()[F.TERMS].checked shouldBe false
        form.schema.initialState(checked = mapOf(F.TERMS to true))[F.TERMS].checked shouldBe true
    }

    @Test
    fun aForm_isEdited_onceTheUserChangesAnyField_andNotByLeavingOne() {
        val new = form.schema.initialState(text = mapOf(F.USERNAME to "prefilled"))
        new.edited shouldBe false
        new.onBlur(form.schema, F.AGE).edited shouldBe false

        new.onChange(form.schema, F.AGE, "1").edited shouldBe true
        new.onCheckedChange(form.schema, F.TERMS, true).edited shouldBe true
    }

    @Test
    fun tickingACheckbox_isAChangeByTheUser() {
        val state = form.schema.initialState().onCheckedChange(form.schema, F.TERMS, true)

        state[F.TERMS].checked shouldBe true
        state[F.TERMS].dirty shouldBe true
        state[F.TERMS].error.shouldBeNull()
    }

    @Test
    fun afterSubmit_errorsAppearOnTheFirstSubmit_thenLive() {
        val typed = form.schema.initialState().onChange(form.schema, F.AGE, "17").onBlur(form.schema, F.AGE)
        typed[F.AGE].visibleError.shouldBeNull()

        val submitted = typed.onSubmitAttempt(form.schema)
        submitted[F.AGE].visibleError shouldBe ValidationError.TooSmall(18).toUiText()
        submitted[F.USERNAME].visibleError shouldBe ValidationError.TooShort(8).toUiText() // untouched fields too

        val fixed = submitted.onChange(form.schema, F.AGE, "18")
        fixed[F.AGE].error.shouldBeNull()
        fixed.onChange(form.schema, F.AGE, "x")[F.AGE].visibleError shouldBe ValidationError.NotANumber.toUiText()
    }

    @Test
    fun afterBlur_showsAFieldsErrorOnceTheUserLeavesIt_only() {
        val blur = TestForm(ErrorDisplay.AfterBlur)
        val typed = blur.schema.initialState().onChange(blur.schema, F.USERNAME, "short")
        typed[F.USERNAME].visibleError.shouldBeNull()

        val left = typed.onBlur(blur.schema, F.USERNAME)
        left[F.USERNAME].visibleError shouldBe ValidationError.TooShort(8).toUiText()
        left[F.AGE].visibleError.shouldBeNull()
    }

    @Test
    fun live_showsAnErrorAsTheUserTypes_butNeverOnAnUntouchedField() {
        val live = TestForm(ErrorDisplay.Live)
        val typed = live.schema.initialState().onChange(live.schema, F.AGE, "1")
        typed[F.AGE].visibleError shouldBe ValidationError.TooSmall(18).toUiText()
        typed[F.PASSWORD].visibleError.shouldBeNull()
    }

    @Test
    fun changingThePassword_revalidatesItsConfirmation() {
        val matching = form.schema.initialState().filled(form.schema)
        matching[F.CONFIRM].error.shouldBeNull()

        val changed = matching.onChange(form.schema, F.PASSWORD, "different1")
        changed[F.CONFIRM].error shouldBe ValidationError.MustMatch.toUiText()
        changed.canSubmit shouldBe false
    }

    @Test
    fun aChange_revalidatesOnlyThatFieldAndItsDependents() {
        var usernameRuns = 0
        val counting = TestForm(usernameRuns = { usernameRuns++ })
        val state = counting.schema.initialState()
        val afterInit = usernameRuns

        state.onChange(counting.schema, F.AGE, "30").onChange(counting.schema, F.PASSWORD, "secret123")

        usernameRuns shouldBe afterInit
    }

    @Test
    fun theSameText_isNoChange() {
        val state = form.schema.initialState().onChange(form.schema, F.AGE, "20")
        state.onChange(form.schema, F.AGE, "20") shouldBeSameInstanceAs state
        state.onBlur(form.schema, F.AGE).onBlur(form.schema, F.AGE)[F.AGE].touched shouldBe true
    }

    @Test
    fun validatedValues_areTheParsedOutputs_onlyWhenEverythingPasses() {
        val state = form.schema.initialState()
        state.validatedValues(form.schema).shouldBeNull()

        val values = state.filled(form.schema).validatedValues(form.schema).shouldNotBeNull()
        values[form.age] shouldBe 21 // an Int, parsed from " 21 "
        values[form.username] shouldBe "astronaut" // trimmed by the rule
        values[form.terms] shouldBe true
        state.filled(form.schema).canSubmit shouldBe true
    }

    @Test
    fun submitting_blocksASecondSubmit() {
        val state = form.schema.initialState().filled(form.schema).copy(submitting = true)
        state.canSubmit shouldBe false
        state.isValid shouldBe true
    }

    @Test
    fun serverFieldErrors_showAtOnce_andGiveWayToTheRulesOnTheNextChange() {
        val taken = UiText.Dynamic("Taken")
        val state = form.schema.initialState().filled(form.schema).withFieldErrors(mapOf(F.USERNAME to taken))

        state[F.USERNAME].visibleError shouldBe taken
        state.canSubmit shouldBe false
        state.firstInvalidField shouldBe F.USERNAME
        state.onChange(form.schema, F.USERNAME, "astronaut2")[F.USERNAME].error.shouldBeNull()
    }

    @Test
    fun anAsyncField_isCheckingOnceItsSyncRulesPass_andBlocksSubmitMeanwhile() {
        val schema = FormSchema<F>()
        val username = schema.text(F.USERNAME, Rules.length(min = 3), async = AsyncValidator<String, Error> { AsyncValidation.Valid })
        val tooShort = schema.initialState()
        tooShort[F.USERNAME].async shouldBe AsyncCheck.Idle

        val checking = tooShort.onChange(schema, F.USERNAME, "abc")
        checking[F.USERNAME].isValidating shouldBe true
        checking.isValid shouldBe true
        checking.canSubmit shouldBe false
        checking.validatedValues(schema).shouldBeNull()
        username.key shouldBe F.USERNAME
    }

    @Test
    fun aFieldOfTheWrongKind_isRefused() {
        val state = form.schema.initialState()
        shouldThrow<IllegalArgumentException> { state.onChange(form.schema, F.TERMS, "yes") }
        shouldThrow<IllegalArgumentException> { state.onCheckedChange(form.schema, F.AGE, true) }
    }

    @Test
    fun aSchema_refusesMistakesInItsDeclaration() {
        val used = FormSchema<F>().apply { text(F.AGE, Rules.required()) }
        used.initialState()
        shouldThrow<IllegalStateException> { used.text(F.USERNAME, Rules.required()) }

        val twice = FormSchema<F>().apply { text(F.AGE, Rules.required()) }
        shouldThrow<IllegalArgumentException> { twice.text(F.AGE, Rules.required()) }

        val dangling = FormSchema<F>().apply { crossField(F.CONFIRM, setOf(F.PASSWORD)) { Rules.required() } }
        shouldThrow<IllegalArgumentException> { dangling.initialState() }
        shouldThrow<IllegalArgumentException> { FormSchema<F>().crossField(F.CONFIRM, emptySet()) { Rules.required() } }
    }

    @Test
    fun initialValues_areValidatedLikeTypedOnes() {
        val state = form.schema.initialState(text = mapOf(F.AGE to "40"), checked = mapOf(F.TERMS to true))
        state[F.AGE].error.shouldBeNull()
        state[F.AGE].dirty shouldBe false
        state[F.TERMS].checked shouldBe true
    }
}