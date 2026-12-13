package com.yandey.kmplate.core.presentation.form

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.required
import com.yandey.kmplate.core.designsystem.money.Currency
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_required
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** The phone, currency, code and password adapters: what the user types reaches the field as the form's text, and errors are shown. */
@OptIn(ExperimentalTestApi::class)
class FormInputAdaptersUiTest {
    private enum class F { PHONE, AMOUNT, CODE, PASSWORD }

    private val schema = FormSchema<F>(ErrorDisplay.AfterSubmit).apply {
        text(F.PHONE, Rules.required())
        text(F.AMOUNT, Rules.required())
        text(F.CODE, Rules.required())
        text(F.PASSWORD, Rules.required())
    }
    private val form = mutableStateOf(schema.initialState())

    private fun ComposeUiTest.show() {
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    FormPhoneField(
                        field = form.value[F.PHONE],
                        onValueChange = { form.value = form.value.onChange(schema, F.PHONE, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.PHONE) },
                        onCountryClick = {},
                        label = "Phone",
                    )
                    FormCurrencyField(
                        field = form.value[F.AMOUNT],
                        onValueChange = { form.value = form.value.onChange(schema, F.AMOUNT, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.AMOUNT) },
                        currency = Currency.USD,
                        label = "Amount",
                    )
                    FormCodeInput(
                        field = form.value[F.CODE],
                        onValueChange = { form.value = form.value.onChange(schema, F.CODE, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.CODE) },
                        length = 4,
                    )
                    FormPasswordField(
                        field = form.value[F.PASSWORD],
                        onValueChange = { form.value = form.value.onChange(schema, F.PASSWORD, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.PASSWORD) },
                        visible = false,
                        onVisibilityChange = {},
                        label = "Password",
                    )
                }
            }
        }
    }

    @Test
    fun typing_reachesEachFieldAsTheFormsText() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNode(hasSetTextAction() and hasText("Phone")).performTextInput("8123")
        onNode(hasSetTextAction() and hasText("Amount")).performTextInput("12")
        onAllNodes(hasSetTextAction())[2].performTextInput("4821")
        onNode(hasSetTextAction() and hasText("Password")).performTextInput("s3cret")

        form.value[F.PHONE].text shouldBe "8123"
        form.value[F.AMOUNT].text shouldBe "1200" // minor units: 12.00 USD
        form.value[F.CODE].text shouldBe "4821"
        form.value[F.PASSWORD].text shouldBe "s3cret"
    }

    @Test
    fun afterASubmitAttempt_thePhoneCurrencyAndPasswordFieldsShowTheirErrors() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        form.value = form.value.onSubmitAttempt(schema)

        val required = getString(Res.string.common_validation_required)
        onAllNodesWithText(required).fetchSemanticsNodes().size shouldBe 3 // the code input has no supporting line
        onAllNodesWithText(required)[0].assertIsDisplayed()
        form.value[F.CODE].visibleError shouldBe form.value[F.PHONE].visibleError
    }
}