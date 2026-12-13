package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.input.ImeAction
import com.yandey.kmplate.core.designsystem.component.CodeInput
import com.yandey.kmplate.core.designsystem.component.CurrencyField
import com.yandey.kmplate.core.designsystem.component.InputField
import com.yandey.kmplate.core.designsystem.component.PasswordField
import com.yandey.kmplate.core.designsystem.component.PhoneCountry
import com.yandey.kmplate.core.designsystem.component.PhoneField
import com.yandey.kmplate.core.designsystem.money.Currency

// Adapters (ADR 0012): they bind a FieldState to a design-system input, which stays free of form types. Each one shows the
// visible error (or the async check's state), reports leaving the field, takes focus from FormFocus and sets the keyboard's
// action: Next by default, which moves to the next field; give the last field ImeAction.Done and onImeAction = submit.

/** [InputField] bound to [field]. */
@Composable
public fun FormInputField(
    field: FieldState,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    leadingIcon: Painter? = null,
    maxLength: Int? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
) {
    val error = field.visibleError
    val errorText = error?.let { field.supportingText(null) }
    InputField(
        value = field.text,
        onValueChange = onValueChange,
        modifier = fieldModifier(modifier, focusRequester, errorText, onBlur),
        label = label,
        placeholder = placeholder,
        supportingText = field.supportingText(helper),
        leadingIcon = leadingIcon,
        isError = error != null,
        enabled = enabled,
        maxLength = maxLength,
        imeAction = imeAction,
        onImeAction = onImeAction,
    )
}

/** [PasswordField] bound to [field]. Whether the text is [visible] is screen state (`rememberSaveable`), never the ViewModel's. */
@Composable
public fun FormPasswordField(
    field: FieldState,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    visible: Boolean,
    onVisibilityChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    helper: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
) {
    val errorText = field.visibleError?.let { field.supportingText(null) }
    PasswordField(
        value = field.text,
        onValueChange = onValueChange,
        onVisibilityChange = onVisibilityChange,
        modifier = fieldModifier(modifier, focusRequester, errorText, onBlur),
        label = label,
        supportingText = field.supportingText(helper),
        visible = visible,
        isError = errorText != null,
        enabled = enabled,
        imeAction = imeAction,
        onImeAction = onImeAction,
    )
}

/** [PhoneField] bound to [field]: the field's text is the digits the user typed, without the mask. */
@Composable
public fun FormPhoneField(
    field: FieldState,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    onCountryClick: () -> Unit,
    modifier: Modifier = Modifier,
    country: PhoneCountry = PhoneCountry.ID,
    label: String? = null,
    helper: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
) {
    val errorText = field.visibleError?.let { field.supportingText(null) }
    PhoneField(
        number = field.text,
        onNumberChange = onValueChange,
        onCountryClick = onCountryClick,
        modifier = fieldModifier(modifier, focusRequester, errorText, onBlur),
        country = country,
        label = label,
        supportingText = field.supportingText(helper),
        isError = errorText != null,
        enabled = enabled,
        imeAction = imeAction,
        onImeAction = onImeAction,
    )
}

/**
 * [CurrencyField] bound to [field]. The field holds the amount in minor units as text (`"12550"` for 125.50), so the form's
 * rule parses it like any other number (`Rules.int()` or a `Long` rule) and the submitted value is typed.
 */
@Composable
public fun FormCurrencyField(
    field: FieldState,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    modifier: Modifier = Modifier,
    currency: Currency = Currency.USD,
    label: String? = null,
    helper: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
) {
    val errorText = field.visibleError?.let { field.supportingText(null) }
    CurrencyField(
        amount = field.text.toLongOrNull() ?: 0L,
        onAmountChange = { onValueChange(it.toString()) },
        modifier = fieldModifier(modifier, focusRequester, errorText, onBlur),
        currency = currency,
        label = label,
        supportingText = field.supportingText(helper),
        isError = errorText != null,
        enabled = enabled,
        imeAction = imeAction,
        onImeAction = onImeAction,
    )
}

/** [CodeInput] bound to [field]. It has no supporting line of its own: show `field.visibleError` under it if the screen needs to. */
@Composable
public fun FormCodeInput(
    field: FieldState,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
) {
    val errorText = field.visibleError?.let { field.supportingText(null) }
    CodeInput(
        value = field.text,
        onValueChange = onValueChange,
        modifier = fieldModifier(modifier, focusRequester, errorText, onBlur),
        length = length,
        isError = errorText != null,
        enabled = enabled,
        imeAction = imeAction,
        onImeAction = onImeAction,
    )
}