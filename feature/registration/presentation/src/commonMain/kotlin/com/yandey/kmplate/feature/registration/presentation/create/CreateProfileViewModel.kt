package com.yandey.kmplate.feature.registration.presentation.create

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.presentation.error.ErrorDecision
import com.yandey.kmplate.core.presentation.error.ErrorPresenter
import com.yandey.kmplate.core.presentation.form.SubmitAttempt
import com.yandey.kmplate.core.presentation.form.attemptSubmit
import com.yandey.kmplate.core.presentation.form.onBlur
import com.yandey.kmplate.core.presentation.form.onChange
import com.yandey.kmplate.core.presentation.form.runAsyncChecks
import com.yandey.kmplate.core.presentation.form.withFieldErrors
import com.yandey.kmplate.core.presentation.form.withServerFieldErrors
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.registration.domain.model.NewProfile
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.usecase.CreateProfileUseCase
import com.yandey.kmplate.feature.registration.domain.usecase.ObserveProfileUseCase
import com.yandey.kmplate.feature.registration.presentation.mapper.RegistrationApiFields
import com.yandey.kmplate.feature.registration.presentation.mapper.toField
import com.yandey.kmplate.feature.registration.presentation.mapper.toUiModel
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * The form validation reference (ADR 0012): every change goes through the form's reducers, the username's async check runs
 * beside them, and a submit either focuses the first field to fix or hands the parsed values to [CreateProfileUseCase].
 */
@KoinViewModel
internal class CreateProfileViewModel(
    private val registration: RegistrationForm,
    private val createProfile: CreateProfileUseCase,
    observeProfile: ObserveProfileUseCase,
    private val messages: UserMessageController,
    private val errors: ErrorPresenter,
) : MviViewModel<CreateProfileUiState, CreateProfileUiEvent, CreateProfileUiEffect>(
    CreateProfileUiState(form = registration.schema.initialState()),
) {
    private val schema = registration.schema

    init {
        schema.runAsyncChecks(viewModelScope, state, form = { it.form }) { change -> updateState { copy(form = change(form)) } }
        // A profile saved offline is sent later: the confirmation follows it from pending to sent, or refused.
        collectIntoState(observeProfile()) { kept -> copy(savedProfile = savedProfile?.let { shown -> kept?.takeIf { it.username == shown.username }?.toUiModel() ?: shown }) }
    }

    override fun onEvent(event: CreateProfileUiEvent) = when (event) {
        is CreateProfileUiEvent.FieldChanged -> updateState { copy(form = form.onChange(schema, event.field, event.text)) }

        is CreateProfileUiEvent.FieldBlurred -> updateState { copy(form = form.onBlur(schema, event.field)) }

        is CreateProfileUiEvent.PasswordVisibilityChanged -> updateState { copy(passwordVisible = event.visible) }

        CreateProfileUiEvent.PickCountry -> sendEffect(CreateProfileUiEffect.OpenCountryPicker(state.value.form[RegistrationField.COUNTRY].text.ifBlank { null }))

        CreateProfileUiEvent.Submit -> submit()

        CreateProfileUiEvent.CreateAnother -> updateState { CreateProfileUiState(form = schema.initialState()) }

        CreateProfileUiEvent.Back -> if (state.value.hasUnsavedChanges) updateState { copy(confirmingDiscard = true) } else sendEffect(CreateProfileUiEffect.NavigateBack)

        CreateProfileUiEvent.DiscardChanges -> {
            updateState { copy(confirmingDiscard = false) }
            sendEffect(CreateProfileUiEffect.NavigateBack)
        }

        CreateProfileUiEvent.KeepEditing -> updateState { copy(confirmingDiscard = false) }
    }

    private fun submit() {
        when (val attempt = state.value.form.attemptSubmit(schema)) {
            is SubmitAttempt.Blocked -> {
                updateState { copy(form = attempt.state) }
                attempt.firstInvalidField?.let { sendEffect(CreateProfileUiEffect.Focus(it)) }
            }

            is SubmitAttempt.Ready -> {
                updateState { copy(form = attempt.state) }
                save(registration.newProfile(attempt.values))
            }
        }
    }

    private fun save(profile: NewProfile) {
        launchSingle(Work.SAVE, busy = { copy(form = form.copy(submitting = it)) }) {
            createProfile(profile).fold(
                onSuccess = { saved -> updateState { copy(savedProfile = saved.toUiModel(), passwordVisible = false) } },
                onFailure = { error -> showFailure(error, profile) },
            )
        }
    }

    /** A rejected input goes back on its field (and gets focus); anything else is a message or the backend's sheet over the form. */
    private fun showFailure(error: RegistrationError, profile: NewProfile) {
        when (error) {
            RegistrationError.UsernameTaken -> showOnField(RegistrationField.USERNAME, error)
            is RegistrationError.InvalidInput -> showOnField(error.input.toField(), error.error)
            is RegistrationError.Rejected -> showServerErrors(error)
            is RegistrationError.Data -> viewModelScope.launch { if (errors.show(error.error) == ErrorDecision.Retry) save(profile) }
        }
    }

    /** The backend's text goes on the fields it names, as it is; an error naming no field here is a message over the form. */
    private fun showServerErrors(error: RegistrationError.Rejected) {
        val result = state.value.form.withServerFieldErrors(error.fieldErrors, RegistrationApiFields::toField)
        updateState { copy(form = result.state) }
        result.firstField?.let { sendEffect(CreateProfileUiEffect.Focus(it)) }
        result.unmatchedMessage?.let { messages.post(it) }
    }

    private fun showOnField(field: RegistrationField, error: Error) {
        updateState { copy(form = form.withFieldErrors(mapOf(field to schema.messageFor(error)))) }
        sendEffect(CreateProfileUiEffect.Focus(field))
    }

    private enum class Work { SAVE }
}