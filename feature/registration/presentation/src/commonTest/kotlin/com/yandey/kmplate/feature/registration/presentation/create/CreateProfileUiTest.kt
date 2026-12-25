package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.form.AsyncCheck
import com.yandey.kmplate.core.presentation.form.UnsavedChangesGuardDefaults
import com.yandey.kmplate.core.presentation.form.rememberFormFocus
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.testing.error.FakeErrorPresenter
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.usecase.CheckUsernameAvailabilityUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.CreateProfileUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.ObserveProfileUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.SendProfilePhotoUseCase
import com.yandey.kmplate.feature.registration.domain.validation.UsernameAvailability
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_age
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_confirm_password
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_email
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_password
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_username
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_created_title
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_username_taken
import com.yandey.kmplate.feature.registration.testing.FakeProfileRepository
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** The form with its real ViewModel, on a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class CreateProfileUiTest {
    private val repository = FakeProfileRepository(takenUsernames = setOf("astronaut"))
    private val viewModel = CreateProfileViewModel(
        registration = RegistrationForm(UsernameAvailability(CheckUsernameAvailabilityUseCase(repository))),
        createProfile = CreateProfileUseCase(repository),
        sendPhoto = SendProfilePhotoUseCase(repository),
        pickedFiles = FakePickedFiles(),
        observeProfile = ObserveProfileUseCase(repository),
        messages = UserMessageController(),
        errors = FakeErrorPresenter(),
    )

    private fun ComposeUiTest.show() {
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val focus = rememberFormFocus<RegistrationField>()
            ObserveEffects(viewModel.effects) { effect ->
                if (effect is CreateProfileUiEffect.Focus) focus.focus(effect.field)
            }
            AppTheme(dynamicColor = false) { CreateProfileScreen(state, onEvent = viewModel::onEvent, focus = focus) }
        }
    }

    private suspend fun field(label: StringResource): SemanticsMatcher = hasSetTextAction() and hasText(getString(label))

    private fun ComposeUiTest.waitForUsernameCheck() = waitUntil(timeoutMillis = CHECK_TIMEOUT_MS) {
        viewModel.state.value.form[RegistrationField.USERNAME].async != AsyncCheck.Checking
    }

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Empty") { CreateProfileEmptyPreview() }
            sample("Errors") { CreateProfileErrorsPreview() }
            sample("Photo on its way") { CreateProfilePhotoUploadingPreview() }
            sample("Saved") { CreateProfileSavedPreview() }
            sample("Saved offline") { CreateProfileSavedOfflinePreview() }
        }
    }

    @Test
    fun aValidForm_submittedWithTheDoneKey_createsTheProfile() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNode(field(Res.string.registration_create_username)).performTextInput("Ada_Lovelace")
        onNode(field(Res.string.registration_create_email)).performTextInput("ada@example.com")
        onNode(field(Res.string.registration_create_age)).performTextInput("36")
        onNode(field(Res.string.registration_create_password)).performTextInput("analytical1")
        onNode(field(Res.string.registration_create_confirm_password)).performTextInput("analytical1")
        waitForUsernameCheck()
        onNode(field(Res.string.registration_create_confirm_password)).performImeAction()

        waitUntil(timeoutMillis = CHECK_TIMEOUT_MS) { viewModel.state.value.savedProfile != null }
        onNodeWithText(getString(Res.string.registration_created_title)).assertIsDisplayed()
        repository.saved shouldBe listOf(Profile(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent))
    }

    @Test
    fun anEmptySubmit_focusesTheFirstField() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNode(field(Res.string.registration_create_confirm_password)).performClick()
        onNode(field(Res.string.registration_create_confirm_password)).performImeAction()

        onNode(field(Res.string.registration_create_username)).assertIsFocused()
        repository.saved shouldBe emptyList()
    }

    @Test
    fun backOnAnEditedForm_asksBeforeThrowingItAway() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        onNode(field(Res.string.registration_create_email)).performTextInput("ada@example.com")

        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()
        onNodeWithText(getString(UnsavedChangesGuardDefaults.discardText)).assertIsDisplayed()
        onNodeWithText(getString(UnsavedChangesGuardDefaults.keepEditingText)).performClick()

        onNodeWithText(getString(UnsavedChangesGuardDefaults.discardText)).assertDoesNotExist()
        onNode(field(Res.string.registration_create_email)).assertIsDisplayed()
    }

    @Test
    fun aTakenUsername_isShown_onceTheFieldIsLeft() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        onNode(field(Res.string.registration_create_username)).performTextInput("astronaut")
        onNode(field(Res.string.registration_create_email)).performClick() // leaves the username
        waitForUsernameCheck()

        onNodeWithText(getString(Res.string.registration_validation_username_taken)).assertIsDisplayed()
    }

    @Test
    fun aServerFieldError_showsTheApisOwnText_onItsField_andFocusesIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        repository.saveFailure = RegistrationError.Rejected(listOf(DataError.Api.FieldError("email", SERVER_TEXT)))
        show()

        onNode(field(Res.string.registration_create_username)).performTextInput("ada_lovelace")
        onNode(field(Res.string.registration_create_email)).performTextInput("ada@example.com")
        onNode(field(Res.string.registration_create_age)).performTextInput("36")
        onNode(field(Res.string.registration_create_password)).performTextInput("analytical1")
        onNode(field(Res.string.registration_create_confirm_password)).performTextInput("analytical1")
        waitForUsernameCheck()
        onNode(field(Res.string.registration_create_confirm_password)).performImeAction()

        onNodeWithText(SERVER_TEXT).assertIsDisplayed()
        onNode(field(Res.string.registration_create_email)).assertIsFocused()
        repository.saved shouldBe emptyList()
    }

    private companion object {
        const val SERVER_TEXT = "Disposable email addresses aren't accepted."
        const val CHECK_TIMEOUT_MS = 5_000L
    }
}