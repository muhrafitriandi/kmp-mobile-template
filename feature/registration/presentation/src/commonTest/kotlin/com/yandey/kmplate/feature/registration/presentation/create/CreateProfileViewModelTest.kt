package com.yandey.kmplate.feature.registration.presentation.create

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.designsystem.component.UploadState
import com.yandey.kmplate.core.platform.file.PickedFile
import com.yandey.kmplate.core.presentation.error.ErrorDecision
import com.yandey.kmplate.core.presentation.error.ErrorPresenter
import com.yandey.kmplate.core.presentation.form.AsyncCheck
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.error.FakeErrorPresenter
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.usecase.CheckUsernameAvailabilityUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.CreateProfileUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.ObserveProfileUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.SendProfilePhotoUseCase
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.domain.validation.UsernameAvailability
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_not_sent
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_too_large
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_password_mismatch
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_username_taken
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel
import com.yandey.kmplate.feature.registration.testing.FakeProfileRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

class CreateProfileViewModelTest {
    private val repository = FakeProfileRepository(takenUsernames = setOf("astronaut"))
    private val pickedFiles = FakePickedFiles()
    private val messages = UserMessageController()

    private fun viewModel(errors: ErrorPresenter = FakeErrorPresenter()) = CreateProfileViewModel(
        registration = RegistrationForm(UsernameAvailability(CheckUsernameAvailabilityUseCase(repository))),
        createProfile = CreateProfileUseCase(repository),
        sendPhoto = SendProfilePhotoUseCase(repository),
        pickedFiles = pickedFiles,
        observeProfile = ObserveProfileUseCase(repository),
        messages = messages,
        errors = errors,
    )

    private fun CreateProfileViewModel.type(field: RegistrationField, text: String) {
        onEvent(CreateProfileUiEvent.FieldChanged(field, text))
        onEvent(CreateProfileUiEvent.FieldBlurred(field))
    }

    private fun TestScope.fillValid(vm: CreateProfileViewModel, username: String = " Ada_Lovelace ") {
        vm.type(RegistrationField.USERNAME, username)
        vm.type(RegistrationField.EMAIL, "Ada@Example.com")
        vm.type(RegistrationField.AGE, " 36 ")
        vm.type(RegistrationField.PASSWORD, "analytical1")
        vm.type(RegistrationField.CONFIRM_PASSWORD, "analytical1")
        advanceUntilIdle() // the username's debounced availability check
    }

    private val CreateProfileViewModel.form get() = state.value.form

    @Test
    fun aNewForm_showsNoErrors_andCannotBeSubmitted() = runViewModelTest {
        val form = viewModel().form

        form.fields.values.all { it.visibleError == null } shouldBe true
        form.canSubmit shouldBe false
    }

    @Test
    fun anError_showsOnlyOnceTheFieldIsLeft() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.EMAIL, "ada@"))
        vm.form[RegistrationField.EMAIL].visibleError.shouldBeNull()

        vm.onEvent(CreateProfileUiEvent.FieldBlurred(RegistrationField.EMAIL))
        vm.form[RegistrationField.EMAIL].visibleError.shouldNotBeNull()
    }

    @Test
    fun aTakenUsername_isCheckedAfterTheDebounce_andShownOnItsField() = runViewModelTest {
        val vm = viewModel()

        vm.type(RegistrationField.USERNAME, "Astronaut")
        vm.form[RegistrationField.USERNAME].async shouldBe AsyncCheck.Checking
        repository.availabilityChecks.shouldBeEmpty()

        advanceUntilIdle()

        repository.availabilityChecks shouldBe listOf("astronaut") // the normalized value
        vm.form[RegistrationField.USERNAME].visibleError shouldBe UiText.Resource(Res.string.registration_validation_username_taken)
    }

    @Test
    fun aFailedAvailabilityCheck_isAHint_andDoesNotBlockTheSubmit() = runViewModelTest {
        repository.availabilityFailure = DataError.Network.NO_INTERNET
        val vm = viewModel()

        fillValid(vm)

        (vm.form[RegistrationField.USERNAME].async is AsyncCheck.Unavailable) shouldBe true
        vm.form.canSubmit shouldBe true
    }

    @Test
    fun theConfirmation_followsThePassword() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)

        vm.type(RegistrationField.PASSWORD, "different1")

        vm.form[RegistrationField.CONFIRM_PASSWORD].visibleError shouldBe UiText.Resource(Res.string.registration_validation_password_mismatch)
        vm.form.canSubmit shouldBe false
    }

    @Test
    fun anEmptySubmit_showsEveryError_andFocusesTheFirstField() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(CreateProfileUiEvent.Submit)
            effects.awaitItem() shouldBe CreateProfileUiEffect.Focus(RegistrationField.USERNAME)
            val form = states.expectMostRecentItem().form
            // The confirmation matches the (empty) password: only the password itself is wrong there. No country is fine.
            val optional = setOf(RegistrationField.CONFIRM_PASSWORD, RegistrationField.COUNTRY)
            form.fields.filterKeys { it !in optional }.values.all { it.visibleError != null } shouldBe true
            form[RegistrationField.CONFIRM_PASSWORD].showError shouldBe true
            form[RegistrationField.COUNTRY].visibleError.shouldBeNull()
        }
        repository.saved.shouldBeEmpty()
    }

    @Test
    fun aValidSubmit_savesTheParsedValues_andShowsTheProfile() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)

        repository.saved shouldBe listOf(Profile(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent))
        vm.state.value.savedProfile shouldBe ProfileUiModel(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent)
    }

    @Test
    fun theCountryPicker_opensWithTheCurrentChoice_andItsResultIsSaved() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)
        vm.test {
            vm.onEvent(CreateProfileUiEvent.PickCountry)
            effects.awaitItem() shouldBe CreateProfileUiEffect.OpenCountryPicker(selected = null)

            // The picker's result arrives as a change of the field, like typing.
            vm.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.COUNTRY, "JP"))
            vm.onEvent(CreateProfileUiEvent.PickCountry)
            effects.awaitItem() shouldBe CreateProfileUiEffect.OpenCountryPicker(selected = "JP")
        }

        vm.onEvent(CreateProfileUiEvent.Submit)

        repository.saved.single().country shouldBe "JP"
    }

    @Test
    fun noCountry_isSavedAsNone() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)
        vm.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.COUNTRY, "JP"))
        vm.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.COUNTRY, "")) // "No country" picked

        vm.onEvent(CreateProfileUiEvent.Submit)

        repository.saved.single().country.shouldBeNull()
    }

    @Test
    fun aProfileSavedOffline_showsAsPending_andFollowsItOnceItIsSent() = runViewModelTest {
        repository.offline = true
        val vm = viewModel()
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)
        vm.state.value.savedProfile?.status shouldBe ProfileStatus.Pending

        // The background send: the kept profile becomes sent.
        repository.profile.value = repository.profile.value?.copy(status = ProfileStatus.Sent)
        vm.state.value.savedProfile?.status shouldBe ProfileStatus.Sent

        // Another profile kept by then (an older send) doesn't replace the one shown.
        repository.profile.value = repository.profile.value?.copy(username = "someone_else", status = ProfileStatus.Rejected)
        vm.state.value.savedProfile?.username shouldBe "ada_lovelace"
    }

    @Test
    fun aSecondSubmit_whileSaving_isIgnored() = runViewModelTest {
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        val vm = viewModel()
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)
        vm.form.submitting shouldBe true
        vm.form.canSubmit shouldBe false
        vm.onEvent(CreateProfileUiEvent.Submit)
        gate.complete(Unit)

        repository.saved.size shouldBe 1
        vm.form.submitting shouldBe false
    }

    @Test
    fun aUsernameTakenBeforeSaving_showsTheBackendsOwnText_onItsField_withFocus() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)
        repository.takenUsernames = setOf("ada_lovelace") // someone took it after the check

        vm.test {
            vm.onEvent(CreateProfileUiEvent.Submit)
            effects.awaitItem() shouldBe CreateProfileUiEffect.Focus(RegistrationField.USERNAME)
        }
        vm.form[RegistrationField.USERNAME].visibleError shouldBe UiText.Dynamic(FakeProfileRepository.USERNAME_TAKEN_MESSAGE)
        vm.state.value.savedProfile.shouldBeNull()
    }

    @Test
    fun aRefusalNamingSeveralFields_marksEach_focusesTheTopOne_andShowsTheRestAsAMessage() = runViewModelTest {
        repository.saveFailure = RegistrationError.Rejected(
            listOf(
                DataError.Api.FieldError(field = "password", message = "Used in a known breach"),
                DataError.Api.FieldError(field = "email", message = "This domain is blocked"),
                DataError.Api.FieldError(field = "referral_code", message = "Referral codes are closed"),
            ),
        )
        val vm = viewModel()
        fillValid(vm)

        vm.test {
            vm.onEvent(CreateProfileUiEvent.Submit)
            effects.awaitItem() shouldBe CreateProfileUiEffect.Focus(RegistrationField.EMAIL)
        }
        vm.form[RegistrationField.EMAIL].visibleError shouldBe UiText.Dynamic("This domain is blocked")
        vm.form[RegistrationField.PASSWORD].visibleError shouldBe UiText.Dynamic("Used in a known breach")
        vm.form[RegistrationField.USERNAME].visibleError.shouldBeNull()
        messages.current.first() shouldBe UserMessage(UiText.Dynamic("Referral codes are closed"))

        vm.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.EMAIL, "ada@example.org"))
        vm.form[RegistrationField.EMAIL].visibleError.shouldBeNull() // the server's text gives way to the rules
    }

    @Test
    fun aFullDisk_isShown_andTheFormStays() = runViewModelTest {
        repository.saveFailure = RegistrationError.Data(DataError.Local.DISK_FULL)
        val errors = FakeErrorPresenter()
        val vm = viewModel(errors)
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)

        errors.shown shouldBe listOf(DataError.Local.DISK_FULL)
        vm.state.value.savedProfile.shouldBeNull()
        vm.form[RegistrationField.EMAIL].text shouldBe "Ada@Example.com" // what the user typed, never rewritten
    }

    @Test
    fun retryOnTheErrorsSheet_savesTheSameProfileAgain() = runViewModelTest {
        val paused = DataError.Api(code = "SIGN_UPS_PAUSED")
        repository.saveFailure = RegistrationError.Data(paused)
        val errors = FakeErrorPresenter(ErrorDecision.Retry)
        val vm = viewModel(errors)
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)
        vm.form.submitting shouldBe false // the sheet is open: nothing runs under it
        repository.saveFailure = null
        advanceUntilIdle()

        errors.shown shouldBe listOf(paused)
        repository.saved.single().username shouldBe "ada_lovelace"
        vm.state.value.savedProfile.shouldNotBeNull()
    }

    @Test
    fun backOnAnEditedForm_asksFirst_keepEditingStays_andDiscardLeaves() = runViewModelTest {
        val vm = viewModel()
        vm.type(RegistrationField.EMAIL, "ada@example.com")
        vm.test {
            vm.onEvent(CreateProfileUiEvent.Back)
            states.expectMostRecentItem().confirmingDiscard shouldBe true
            effects.expectNoEvents()

            vm.onEvent(CreateProfileUiEvent.KeepEditing)
            states.expectMostRecentItem().confirmingDiscard shouldBe false
            effects.expectNoEvents()

            vm.onEvent(CreateProfileUiEvent.Back)
            vm.onEvent(CreateProfileUiEvent.DiscardChanges)
            effects.awaitItem() shouldBe CreateProfileUiEffect.NavigateBack
            states.expectMostRecentItem().confirmingDiscard shouldBe false
        }
    }

    @Test
    fun aSavedProfile_isNotAnUnsavedChange_soBackLeaves() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)
        vm.onEvent(CreateProfileUiEvent.Submit)
        vm.state.value.hasUnsavedChanges shouldBe false

        vm.test {
            vm.onEvent(CreateProfileUiEvent.Back)
            effects.awaitItem() shouldBe CreateProfileUiEffect.NavigateBack
        }
    }

    @Test
    fun createAnother_startsAnEmptyForm_andBack_navigates() = runViewModelTest {
        val vm = viewModel()
        fillValid(vm)
        vm.onEvent(CreateProfileUiEvent.Submit)

        vm.onEvent(CreateProfileUiEvent.CreateAnother)

        vm.state.value.savedProfile.shouldBeNull()
        vm.form.fields.values.all { it.text.isEmpty() } shouldBe true
        vm.test {
            vm.onEvent(CreateProfileUiEvent.Back)
            effects.awaitItem() shouldBe CreateProfileUiEffect.NavigateBack
        }
    }

    private val picked = CreateProfileUiEvent.PhotoPicked(PickedFile("content://photos/1"))

    @Test
    fun thePhotoButton_opensTheSystemsPicker() = runViewModelTest {
        val vm = viewModel()
        vm.test {
            vm.onEvent(CreateProfileUiEvent.PickPhoto)
            effects.awaitItem() shouldBe CreateProfileUiEffect.OpenPhotoPicker
        }
    }

    @Test
    fun aPickedPhoto_isSentAtOnce_andSavedWithTheProfile() = runViewModelTest {
        val gate = CompletableDeferred<Unit>()
        repository.photoGate = gate
        val vm = viewModel()

        vm.onEvent(picked)
        vm.state.value.photo shouldBe PhotoUpload(FakePickedFiles.photo(), UploadState.Uploading, FakeProfileRepository.HALF_WAY)
        gate.complete(Unit)
        vm.state.value.photo?.state shouldBe UploadState.Done

        fillValid(vm)
        vm.onEvent(CreateProfileUiEvent.Submit)
        repository.saved.single().photoId shouldBe "photo-1"
    }

    @Test
    fun aProfile_isNotSavedWithoutItsPhoto_andTheUserIsTold() = runViewModelTest {
        repository.photoResult = Result.Failure(DataError.Network.NO_INTERNET)
        val vm = viewModel()
        vm.onEvent(picked)
        vm.state.value.photo?.state shouldBe UploadState.Failed
        fillValid(vm)

        vm.onEvent(CreateProfileUiEvent.Submit)
        repository.saved.shouldBeEmpty()
        messages.current.first() shouldBe UserMessage(UiText.Resource(Res.string.registration_photo_not_sent))

        repository.photoResult = Result.Success("photo-2")
        vm.onEvent(CreateProfileUiEvent.RetryPhoto)
        vm.onEvent(CreateProfileUiEvent.Submit)
        repository.sentPhotos.size shouldBe 2
        repository.saved.single().photoId shouldBe "photo-2"
    }

    @Test
    fun aRemovedPhoto_stopsItsUpload_andTheProfileIsSavedWithoutOne() = runViewModelTest {
        val gate = CompletableDeferred<Unit>()
        repository.photoGate = gate
        val vm = viewModel()
        vm.onEvent(picked)

        vm.onEvent(CreateProfileUiEvent.RemovePhoto)
        gate.complete(Unit)

        vm.state.value.photo.shouldBeNull()
        fillValid(vm)
        vm.onEvent(CreateProfileUiEvent.Submit)
        repository.saved.single().photoId.shouldBeNull()
    }

    @Test
    fun anotherPhoto_takesThePlaceOfTheOneBeingSent() = runViewModelTest {
        val gate = CompletableDeferred<Unit>()
        repository.photoGate = gate
        val vm = viewModel()
        vm.onEvent(picked)

        val second = FakePickedFiles.photo(sizeBytes = 10).copy(path = "/cache/picked/2")
        pickedFiles.next = Result.Success(second)
        repository.photoGate = null
        vm.onEvent(picked)
        gate.complete(Unit)

        vm.state.value.photo shouldBe PhotoUpload(second, UploadState.Done, FakeProfileRepository.HALF_WAY, id = "photo-1")
    }

    @Test
    fun aPhotoThatCannotBeUsed_isExplained_andTheOneBeforeStays() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(picked)
        pickedFiles.next = Result.Success(FakePickedFiles.photo(sizeBytes = 5L * 1024 * 1024 + 1))

        vm.onEvent(picked)

        messages.current.first() shouldBe UserMessage(UiText.Resource(Res.string.registration_photo_too_large, RegistrationRules.PHOTO_MAX_MEGABYTES))
        vm.state.value.photo?.file shouldBe FakePickedFiles.photo()
        repository.sentPhotos.size shouldBe 1
    }

    @Test
    fun aPhotoAlone_isAnUnsavedChange() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(picked)

        vm.onEvent(CreateProfileUiEvent.Back)

        vm.state.value.confirmingDiscard shouldBe true
    }
}