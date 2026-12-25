package com.yandey.kmplate.core.presentation.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing

// One preview per field state the adapters draw: a visible error, a running check, an unavailable check, a checkbox error.

@Composable
private fun FormFieldsPreview(field: FieldState, checkbox: FieldState = FieldState()) {
    Column(Modifier.padding(Spacing.L)) {
        FormInputField(field = field, onValueChange = {}, onBlur = {}, label = "Username", helper = "At least 8 characters")
        FormCheckbox(field = checkbox, onCheckedChange = {}, label = "I accept the terms")
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FormFieldsErrorPreview() = FormFieldsPreview(
    field = FieldState(text = "ada", error = ValidationError.TooShort(8).toUiText(), showError = true),
    checkbox = FieldState(error = ValidationError.NotChecked.toUiText(), showError = true),
)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FormFieldsCheckingPreview() = FormFieldsPreview(FieldState(text = "astronaut", async = AsyncCheck.Checking))

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FormFieldsUnavailablePreview() = FormFieldsPreview(FieldState(text = "astronaut", async = AsyncCheck.Unavailable(AsyncUnavailableMessage)))

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FormFieldsValidPreview() = FormFieldsPreview(FieldState(text = "astronaut", async = AsyncCheck.Done), FieldState(checked = true))