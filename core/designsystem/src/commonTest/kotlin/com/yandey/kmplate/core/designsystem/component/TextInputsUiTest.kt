package com.yandey.kmplate.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.Test

/** Text input behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class TextInputsUiTest {
    @Test
    fun inputField_cutsInputAtMaxLength_andCountsCharacters() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var value = ""
        setContent {
            var text by remember { mutableStateOf("") }
            AppTheme(dynamicColor = false) {
                InputField(value = text, onValueChange = {
                    text = it
                    value = it
                }, label = "Name", maxLength = 5)
            }
        }

        onNode(hasSetTextAction()).performTextInput("Lovelace")

        value shouldBe "Lovel"
        onNodeWithText("5/5").assertIsDisplayed()
    }

    @Test
    fun passwordField_eyeIcon_reportsTheFlippedVisibility() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var visible = false
        setContent {
            AppTheme(dynamicColor = false) { PasswordField(value = "secret", onValueChange = {}, onVisibilityChange = { visible = it }, label = "Password") }
        }

        onNodeWithContentDescription("Show password").performClick()

        visible shouldBe true
    }

    /** MASVS-PLATFORM-3 (docs/SECURITY.md): a secret is masked on screen and marked as a password for accessibility services. */
    @Test
    fun passwordField_masksTheValue_untilTheEyeIconShowsIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            var visible by remember { mutableStateOf(false) }
            AppTheme(dynamicColor = false) {
                PasswordField(value = "secret", onValueChange = {}, visible = visible, onVisibilityChange = { visible = it }, label = "Password")
            }
        }
        val field = onNode(hasSetTextAction())

        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text shouldNotContain "secret"

        onNodeWithContentDescription("Show password").performClick()

        // Still a password field for accessibility services (the keyboard type sets it); only the text is shown now.
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        field.assert(hasText("secret"))
    }

    @Test
    fun currencyField_typedDigits_becomeMinorUnits() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var amount = 0L
        setContent {
            var current by remember { mutableStateOf(0L) }
            AppTheme(dynamicColor = false) {
                CurrencyField(amount = current, onAmountChange = {
                    current = it
                    amount = it
                }, label = "Amount")
            }
        }

        onNode(hasSetTextAction()).performTextInput("1234.5")

        amount shouldBe 123_450L
        onNodeWithText("1,234.5").assertIsDisplayed()
    }

    @Test
    fun phoneField_keepsDigitsOnly_andShowsTheMask() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var number = ""
        setContent {
            var current by remember { mutableStateOf("") }
            AppTheme(dynamicColor = false) {
                PhoneField(number = current, onNumberChange = {
                    current = it
                    number = it
                }, onCountryClick = {}, country = PhoneCountry.US)
            }
        }

        onNode(hasSetTextAction()).performTextInput("415-555 0123")

        number shouldBe "4155550123"
        onNodeWithText("(415) 555-0123").assertIsDisplayed()
    }

    @Test
    fun codeInput_stopsAtItsLength() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var code = ""
        setContent {
            var current by remember { mutableStateOf("") }
            AppTheme(dynamicColor = false) {
                CodeInput(value = current, onValueChange = {
                    current = it
                    code = it
                }, length = 4)
            }
        }

        onNode(hasSetTextAction()).performTextReplacement("123456")

        code shouldBe "1234"
    }

    @Test
    fun searchField_clearButton_emptiesTheQuery() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var query = "hiking"
        setContent {
            AppTheme(dynamicColor = false) { SearchField(query = query, onQueryChange = { query = it }, trailing = SearchTrailing.Clear) }
        }

        onNodeWithContentDescription("Clear search").performClick()

        query shouldBe ""
    }
}