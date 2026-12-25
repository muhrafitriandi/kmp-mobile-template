package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.FileAttachment
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.LoadingOverlay
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.component.UploadState
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.form.AsyncCheck
import com.yandey.kmplate.core.presentation.form.FieldState
import com.yandey.kmplate.core.presentation.form.FormFocus
import com.yandey.kmplate.core.presentation.form.FormInputField
import com.yandey.kmplate.core.presentation.form.FormPasswordField
import com.yandey.kmplate.core.presentation.form.FormState
import com.yandey.kmplate.core.presentation.form.UnsavedChangesGuard
import com.yandey.kmplate.core.presentation.form.rememberFormFocus
import com.yandey.kmplate.core.presentation.image.RemoteImage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.presentation.country.countryLabel
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_age
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_confirm_password
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_email
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_password
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_password_helper
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_saving
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_submit
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_title
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_username
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_create_username_helper
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_created_another
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_created_body
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_created_done
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_created_title
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_pending_body
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_pending_title
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_add
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_change
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_rejected_body
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_rejected_title
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel
import org.jetbrains.compose.resources.stringResource

private val PhotoSize = 56.dp

@Composable
internal fun CreateProfileScreen(
    state: CreateProfileUiState,
    onEvent: (CreateProfileUiEvent) -> Unit,
    focus: FormFocus<RegistrationField>,
) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.registration_create_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(CreateProfileUiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Box(Modifier.fillMaxSize()) {
            val saved = state.savedProfile
            if (saved != null) {
                ProfileCreated(saved, onEvent, Modifier.padding(contentPadding))
            } else {
                ProfileForm(state, onEvent, focus, contentPadding)
            }
            LoadingOverlay(visible = state.form.submitting, message = stringResource(Res.string.registration_create_saving))
        }
    }
    UnsavedChangesGuard(
        edited = state.hasUnsavedChanges,
        asking = state.confirmingDiscard,
        onBack = { onEvent(CreateProfileUiEvent.Back) },
        onDiscard = { onEvent(CreateProfileUiEvent.DiscardChanges) },
        onKeepEditing = { onEvent(CreateProfileUiEvent.KeepEditing) },
    )
}

@Composable
private fun ProfileForm(
    state: CreateProfileUiState,
    onEvent: (CreateProfileUiEvent) -> Unit,
    focus: FormFocus<RegistrationField>,
    contentPadding: PaddingValues,
) {
    val form = state.form
    val changed = { field: RegistrationField -> { text: String -> onEvent(CreateProfileUiEvent.FieldChanged(field, text)) } }
    val blurred = { field: RegistrationField -> { onEvent(CreateProfileUiEvent.FieldBlurred(field)) } }
    val submit = { onEvent(CreateProfileUiEvent.Submit) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        ProfilePhoto(state.photo, onEvent)
        FormInputField(
            field = form[RegistrationField.USERNAME],
            onValueChange = changed(RegistrationField.USERNAME),
            onBlur = blurred(RegistrationField.USERNAME),
            label = stringResource(Res.string.registration_create_username),
            helper = stringResource(
                Res.string.registration_create_username_helper,
                RegistrationRules.USERNAME_MIN_LENGTH,
                RegistrationRules.USERNAME_MAX_LENGTH,
            ),
            leadingIcon = AppIcons.Person,
            focusRequester = focus.requester(RegistrationField.USERNAME),
            modifier = Modifier.fillMaxWidth(),
        )
        FormInputField(
            field = form[RegistrationField.EMAIL],
            onValueChange = changed(RegistrationField.EMAIL),
            onBlur = blurred(RegistrationField.EMAIL),
            label = stringResource(Res.string.registration_create_email),
            leadingIcon = AppIcons.Mail,
            focusRequester = focus.requester(RegistrationField.EMAIL),
            modifier = Modifier.fillMaxWidth(),
        )
        FormInputField(
            field = form[RegistrationField.AGE],
            onValueChange = changed(RegistrationField.AGE),
            onBlur = blurred(RegistrationField.AGE),
            label = stringResource(Res.string.registration_create_age),
            focusRequester = focus.requester(RegistrationField.AGE),
            modifier = Modifier.fillMaxWidth(),
        )
        CountryRow(form[RegistrationField.COUNTRY].text, onClick = { onEvent(CreateProfileUiEvent.PickCountry) })
        PasswordFields(state, onEvent, focus, onSubmit = submit)
        PillButton(
            text = stringResource(Res.string.registration_create_submit),
            onClick = submit,
            enabled = form.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The photo itself, and below it how far its upload is, with a way to repeat or remove it. */
@Composable
private fun ProfilePhoto(photo: PhotoUpload?, onEvent: (CreateProfileUiEvent) -> Unit) {
    ListRow(
        headline = stringResource(Res.string.registration_photo),
        supportingText = stringResource(if (photo == null) Res.string.registration_photo_add else Res.string.registration_photo_change),
        leadingContent = {
            RemoteImage(photo?.file?.path, contentDescription = null, Modifier.size(PhotoSize), shape = CircleShape, fallback = AppIcons.Person)
        },
        onClick = { onEvent(CreateProfileUiEvent.PickPhoto) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (photo != null) {
        FileAttachment(
            fileName = photo.file.name,
            sizeBytes = photo.file.sizeBytes,
            state = photo.state,
            progress = photo.progress,
            onRemove = { onEvent(CreateProfileUiEvent.RemovePhoto) },
            onRetry = { onEvent(CreateProfileUiEvent.RetryPhoto) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The country is picked on its own screen, which sends the choice back ([CreateProfileUiEvent.PickCountry]). */
@Composable
private fun CountryRow(code: String, onClick: () -> Unit) {
    ListRow(
        headline = stringResource(Res.string.registration_country),
        supportingText = countryLabel(code.ifBlank { null }),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The password and its confirmation share one visibility toggle; Done on the confirmation submits. */
@Composable
private fun PasswordFields(
    state: CreateProfileUiState,
    onEvent: (CreateProfileUiEvent) -> Unit,
    focus: FormFocus<RegistrationField>,
    onSubmit: () -> Unit,
) {
    val changed = { field: RegistrationField -> { text: String -> onEvent(CreateProfileUiEvent.FieldChanged(field, text)) } }
    val blurred = { field: RegistrationField -> { onEvent(CreateProfileUiEvent.FieldBlurred(field)) } }
    FormPasswordField(
        field = state.form[RegistrationField.PASSWORD],
        onValueChange = changed(RegistrationField.PASSWORD),
        onBlur = blurred(RegistrationField.PASSWORD),
        visible = state.passwordVisible,
        onVisibilityChange = { onEvent(CreateProfileUiEvent.PasswordVisibilityChanged(it)) },
        label = stringResource(Res.string.registration_create_password),
        helper = stringResource(Res.string.registration_create_password_helper, RegistrationRules.PASSWORD_MIN_LENGTH),
        focusRequester = focus.requester(RegistrationField.PASSWORD),
        modifier = Modifier.fillMaxWidth(),
    )
    FormPasswordField(
        field = state.form[RegistrationField.CONFIRM_PASSWORD],
        onValueChange = changed(RegistrationField.CONFIRM_PASSWORD),
        onBlur = blurred(RegistrationField.CONFIRM_PASSWORD),
        visible = state.passwordVisible,
        onVisibilityChange = { onEvent(CreateProfileUiEvent.PasswordVisibilityChanged(it)) },
        label = stringResource(Res.string.registration_create_confirm_password),
        imeAction = ImeAction.Done,
        onImeAction = onSubmit,
        focusRequester = focus.requester(RegistrationField.CONFIRM_PASSWORD),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ProfileCreated(
    profile: ProfileUiModel,
    onEvent: (CreateProfileUiEvent) -> Unit,
    modifier: Modifier,
) {
    val summary = stringResource(Res.string.registration_created_body, profile.username, profile.email)
    EmptyState(
        title = stringResource(
            when (profile.status) {
                ProfileStatus.Sent -> Res.string.registration_created_title
                ProfileStatus.Pending -> Res.string.registration_pending_title
                ProfileStatus.Rejected -> Res.string.registration_rejected_title
            },
        ),
        body = when (profile.status) {
            ProfileStatus.Sent -> summary
            ProfileStatus.Pending -> stringResource(Res.string.registration_pending_body, summary)
            ProfileStatus.Rejected -> stringResource(Res.string.registration_rejected_body, summary)
        },
        icon = when (profile.status) {
            ProfileStatus.Sent -> AppIcons.CheckCircle
            ProfileStatus.Pending -> AppIcons.CloudOff
            ProfileStatus.Rejected -> AppIcons.Error
        },
        primaryActionLabel = stringResource(Res.string.registration_created_another),
        onPrimaryActionClick = { onEvent(CreateProfileUiEvent.CreateAnother) },
        secondaryActionLabel = stringResource(Res.string.registration_created_done),
        onSecondaryActionClick = { onEvent(CreateProfileUiEvent.Back) },
        modifier = modifier.fillMaxSize().padding(Spacing.L),
    )
}

// Previews build the state by hand: the form's schema needs the domain's async validator, which previews don't have.
private fun previewForm(vararg fields: Pair<RegistrationField, FieldState>) = FormState(RegistrationField.entries.associateWith { FieldState() } + fields)

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CreateProfileEmptyPreview() {
    CreateProfileScreen(CreateProfileUiState(form = previewForm()), onEvent = {}, focus = rememberFormFocus())
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CreateProfileErrorsPreview() {
    val form = previewForm(
        RegistrationField.USERNAME to FieldState(text = "astronaut", async = AsyncCheck.Checking),
        RegistrationField.EMAIL to FieldState(text = "ada@", error = UiText.Dynamic("Enter a valid email address"), showError = true),
        RegistrationField.AGE to FieldState(text = "17", error = UiText.Dynamic("Must be at least 18"), showError = true),
    )
    val photo = PhotoUpload(LocalFile(path = "", name = "ada.jpg", mimeType = "image/jpeg", sizeBytes = 1_800_000), UploadState.Failed)
    CreateProfileScreen(CreateProfileUiState(form = form, photo = photo), onEvent = {}, focus = rememberFormFocus())
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CreateProfileSavedPreview() {
    val saved = ProfileUiModel(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent)
    CreateProfileScreen(CreateProfileUiState(form = previewForm(), savedProfile = saved), onEvent = {}, focus = rememberFormFocus())
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CreateProfileSavedOfflinePreview() {
    val saved = ProfileUiModel(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Pending)
    CreateProfileScreen(CreateProfileUiState(form = previewForm(), savedProfile = saved), onEvent = {}, focus = rememberFormFocus())
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CreateProfilePhotoUploadingPreview() {
    val photo = PhotoUpload(LocalFile(path = "", name = "ada.jpg", mimeType = "image/jpeg", sizeBytes = 1_800_000), progress = 0.4f)
    CreateProfileScreen(CreateProfileUiState(form = previewForm(), photo = photo), onEvent = {}, focus = rememberFormFocus())
}