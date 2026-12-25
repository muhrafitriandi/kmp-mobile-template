package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.AllFailed
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.common.validation.all
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.common.validation.matches
import com.yandey.kmplate.core.common.validation.rule
import com.yandey.kmplate.core.common.validation.then
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_after
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_before
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_long
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_small
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_young
import com.yandey.kmplate.core.presentation.text.LocalizedNumber
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

class ValidationMessagesTest {
    private enum class F { NAME }

    private enum class NameError : Error { TAKEN, RESERVED }

    @Test
    fun limits_areArguments_thatTheTextWritesInTheUsersLocale() {
        val christmas = LocalDate(2026, 12, 25)

        ValidationError.TooSmall(0.5).toUiText() shouldBe UiText.Resource(Res.string.common_validation_too_small, LocalizedNumber(0.5))
        ValidationError.TooLong(1000).toUiText() shouldBe UiText.Plural(Res.plurals.common_validation_too_long, 1000, LocalizedNumber(1000))
        ValidationError.NotBefore(christmas).toUiText() shouldBe UiText.Resource(Res.string.common_validation_not_before, christmas)
        ValidationError.NotAfter(christmas).toUiText() shouldBe UiText.Resource(Res.string.common_validation_not_after, christmas)
        ValidationError.TooYoung(18).toUiText() shouldBe UiText.Plural(Res.plurals.common_validation_too_young, 18, 18)
    }

    @Test
    fun theFormsOwnMessages_comeFirst_andEveryOtherErrorHasADefault() {
        val taken = UiText.Dynamic("Taken")
        val schema = FormSchema<F>(messages = { error -> taken.takeIf { error == NameError.TAKEN } })
        schema.text(F.NAME, Rules.length(min = 2) then Rules.rule(NameError.TAKEN) { it != "ada" } then Rules.rule(NameError.RESERVED) { it != "root" })
        val state = schema.initialState()

        state[F.NAME].error shouldBe ValidationError.TooShort(2).toUiText()
        state.onChange(schema, F.NAME, "ada")[F.NAME].error shouldBe taken
        state.onChange(schema, F.NAME, "root")[F.NAME].error shouldBe UiText.Resource(Res.string.common_validation_invalid)
    }

    @Test
    fun aChecklist_showsItsFirstFailure_throughTheFormsMessages() {
        val schema = FormSchema<F>()
        schema.text(F.NAME, all(Rules.length(min = 8), Rules.matches(Regex(".*[0-9].*"))))
        val state = schema.initialState().onChange(schema, F.NAME, "abcdefgh")

        state[F.NAME].error shouldBe ValidationError.InvalidFormat.toUiText()
        AllFailed(emptyList<Error>()).defaultMessage { it.defaultMessage { UiText.Dynamic("") } } shouldBe
            UiText.Resource(Res.string.common_validation_invalid)
    }
}