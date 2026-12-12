package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.presentation.form.AsyncCheck
import com.yandey.kmplate.core.presentation.form.FieldState
import com.yandey.kmplate.core.presentation.form.FormState
import com.yandey.kmplate.core.presentation.form.rememberFormFocus
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel

// Previews build the state by hand: the form's schema needs the domain's async validator, which previews don't have.
private fun previewForm(vararg fields: Pair<RegistrationField, FieldState>) = FormState(RegistrationField.entries.associateWith { FieldState() } + fields)

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CreateProfileEmptyPreview() {
    CreateProfileScreen(CreateProfileUiState(form = previewForm()), onEvent = {}, focus = rememberFormFocus())
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CreateProfileErrorsPreview() {
    val form = previewForm(
        RegistrationField.USERNAME to FieldState(text = "astronaut", async = AsyncCheck.Checking),
        RegistrationField.EMAIL to FieldState(text = "ada@", error = UiText.Dynamic("Enter a valid email address"), showError = true),
        RegistrationField.AGE to FieldState(text = "17", error = UiText.Dynamic("Must be at least 18"), showError = true),
    )
    CreateProfileScreen(CreateProfileUiState(form = form), onEvent = {}, focus = rememberFormFocus())
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CreateProfileSavedPreview() {
    val saved = ProfileUiModel(username = "ada_lovelace", email = "ada@example.com", age = 36)
    CreateProfileScreen(CreateProfileUiState(form = previewForm(), savedProfile = saved), onEvent = {}, focus = rememberFormFocus())
}