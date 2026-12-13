package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_character_counter
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * A single- or multi-line text input with a floating [label], helper or error text and optional icons (M3 TextField /
 * OutlinedTextField). With [maxLength], input is cut at that length and a character counter shows below the field.
 */
@Composable
public fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    supportingText: String? = null,
    leadingIcon: Painter? = null,
    trailingIcon: Painter? = null,
    style: InputFieldStyle = InputFieldStyle.Filled,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLength: Int? = null,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    colors: InputFieldColors = InputFieldDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val (fieldValue, setFieldValue) = rememberTextFieldValue(value)
    val counter = maxLength?.let { stringResource(Res.string.common_character_counter, value.length, it) }
    InputFieldCore(
        value = fieldValue,
        onValueChange = { new ->
            val limited = if (maxLength != null && new.text.length > maxLength) new.copy(text = new.text.take(maxLength)) else new
            setFieldValue(limited)
            if (limited.text != value) onValueChange(limited.text)
        },
        modifier = modifier,
        style = style,
        label = label,
        placeholder = placeholder,
        isError = isError,
        enabled = enabled,
        colors = colors,
        textStyle = textStyle,
        shape = shape,
        readOnly = readOnly,
        singleLine = singleLine,
        prefix = prefix?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailingIcon?.let { { Icon(it, contentDescription = null) } },
        supportingText = if (supportingText == null && counter == null) {
            null
        } else {
            { SupportingRow(supportingText, counter) }
        },
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = imeKeyboardActions(onImeAction),
    )
}

/** Helper or error text at the start, an optional character counter at the end. */
@Composable
internal fun SupportingRow(text: String?, counter: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Text(text.orEmpty(), modifier = Modifier.weight(1f))
        if (counter != null) Text(counter)
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun InputFieldStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        InputFieldStyle.entries.forEach { style ->
            InputField(value = "", onValueChange = {}, label = "Empty", placeholder = "Placeholder", style = style)
            InputField(value = "Ada Lovelace", onValueChange = {}, label = "Filled in", leadingIcon = AppIcons.Person, style = style)
            InputField(value = "ada@", onValueChange = {}, label = "Error", supportingText = "Enter a valid email", isError = true, style = style)
            InputField(value = "Read only", onValueChange = {}, label = "Disabled", enabled = false, style = style)
        }
        InputField(value = "Hello", onValueChange = {}, label = "Counter", maxLength = 40, supportingText = "Shown on your profile")
        InputField(value = "9.99", onValueChange = {}, label = "Price", prefix = "$", suffix = "USD")
    }
}