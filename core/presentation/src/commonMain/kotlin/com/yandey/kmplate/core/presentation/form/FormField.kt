package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.presentation.text.UiText

/** One form input in a screen's UiState (kmp-form-validation). */
@Immutable
data class FormField<T>(
    val value: T,
    val error: UiText? = null,
) {
    val isValid: Boolean get() = error == null
}