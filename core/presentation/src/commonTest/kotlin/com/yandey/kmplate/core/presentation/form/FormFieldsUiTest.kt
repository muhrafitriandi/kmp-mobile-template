package com.yandey.kmplate.core.presentation.form

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.input.ImeAction
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.checked
import com.yandey.kmplate.core.common.validation.email
import com.yandey.kmplate.core.common.validation.required
import com.yandey.kmplate.core.common.validation.then
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_checking
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_checked
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_required
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** The adapters on a device and the iOS simulator: blur marks touched, errors are shown and announced, IME and focus work. */
@OptIn(ExperimentalTestApi::class)
class FormFieldsUiTest {
    private enum class F { NAME, EMAIL, TERMS }

    private val schema = FormSchema<F>(ErrorDisplay.AfterBlur).apply {
        text(F.NAME, Rules.required())
        text(F.EMAIL, Rules.required() then Rules.email())
        checkbox(F.TERMS, Rules.checked())
    }
    private val form = mutableStateOf(schema.initialState())
    private var submits = 0

    private fun ComposeUiTest.show() {
        setContent {
            val focus = rememberFormFocus<F>()
            AppTheme(dynamicColor = false) {
                Column {
                    FormInputField(
                        field = form.value[F.NAME],
                        onValueChange = { form.value = form.value.onChange(schema, F.NAME, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.NAME) },
                        label = "Name",
                        focusRequester = focus.requester(F.NAME),
                    )
                    FormInputField(
                        field = form.value[F.EMAIL],
                        onValueChange = { form.value = form.value.onChange(schema, F.EMAIL, it) },
                        onBlur = { form.value = form.value.onBlur(schema, F.EMAIL) },
                        label = "Email",
                        imeAction = ImeAction.Done,
                        onImeAction = { submits++ },
                        focusRequester = focus.requester(F.EMAIL),
                    )
                    FormCheckbox(
                        field = form.value[F.TERMS],
                        onCheckedChange = { form.value = form.value.onCheckedChange(schema, F.TERMS, it) },
                        label = "I accept the terms",
                    )
                    PillButton(text = "Focus email", onClick = { focus.focus(F.EMAIL) })
                    Text("Submits: $submits")
                }
            }
        }
    }

    private val name = hasSetTextAction() and hasText("Name")
    private val email = hasSetTextAction() and hasText("Email")

    @Test
    fun leavingAField_showsItsError_andAnnouncesIt_butNotOnAFieldNeverVisited() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        val required = getString(Res.string.common_validation_required)

        onNode(name).performClick()
        onNode(email).performClick() // leaves Name

        form.value[F.NAME].touched shouldBe true
        onNodeWithText(required).assertIsDisplayed()
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Error, required)).fetchSemanticsNodes().size shouldBe 1
        form.value[F.EMAIL].touched shouldBe false // still focused
    }

    @Test
    fun theDoneKeyOnTheLastField_runsItsAction() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNode(email).performClick()
        onNode(email).performImeAction()

        submits shouldBe 1
    }

    @Test
    fun formFocus_movesFocusToAField() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNodeWithText("Focus email").performClick()

        onNode(email).assertIsFocused()
    }

    @Test
    fun aRunningCheck_andACheckboxError_areShown() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        form.value = form.value.copy(fields = form.value.fields + (F.NAME to form.value[F.NAME].copy(async = AsyncCheck.Checking)))
        show()
        onNodeWithText(getString(Res.string.common_validation_checking)).assertIsDisplayed()

        form.value = form.value.onSubmitAttempt(schema)
        onNodeWithText(getString(Res.string.common_validation_not_checked)).assertIsDisplayed()
        onNodeWithText("I accept the terms").performClick()
        form.value[F.TERMS].checked shouldBe true
        form.value[F.TERMS].error shouldBe null
    }
}