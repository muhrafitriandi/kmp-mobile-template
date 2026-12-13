package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import com.yandey.kmplate.core.designsystem.icon.AppIcons

/** Filled: a tinted container with an underline. Outlined: a transparent container in a border. */
public enum class InputFieldStyle { Filled, Outlined }

/** Where text sits in a field. */
public enum class TextAlignment { Start, End }

/**
 * Overrides for InputField and PasswordField. [Color.Unspecified] keeps the theme role.
 *
 * @property containerColor The container color.
 * @property focusedIndicatorColor The focused indicator color.
 * @property textColor The text color.
 */
@Immutable
public data class InputFieldColors(
    val containerColor: Color = Color.Unspecified,
    val focusedIndicatorColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [InputField]. */
public object InputFieldDefaults {
    /** [InputFieldColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        containerColor: Color = Color.Unspecified,
        focusedIndicatorColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
    ): InputFieldColors = InputFieldColors(containerColor, focusedIndicatorColor, textColor)
}

/**
 * The M3 TextField / OutlinedTextField every text input of the design system is built on. It takes a [TextFieldValue]
 * so formatting fields (CurrencyField) can move the cursor; String fields use [rememberTextFieldValue].
 */
@Composable
internal fun InputFieldCore(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier,
    style: InputFieldStyle,
    label: String?,
    placeholder: String?,
    isError: Boolean,
    enabled: Boolean,
    colors: InputFieldColors,
    textStyle: TextStyle?,
    shape: Shape?,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val resolvedTextStyle = textStyle ?: MaterialTheme.typography.bodyLarge
    val labelSlot: (@Composable () -> Unit)? = label?.let { { Text(it) } }
    val placeholderSlot: (@Composable () -> Unit)? = placeholder?.let { { Text(it) } }
    // The spec shows an info icon at the end of a field in error when it has no trailing icon of its own.
    val trailing = trailingIcon ?: if (isError) ({ Icon(AppIcons.Info, contentDescription = null) }) else null
    when (style) {
        InputFieldStyle.Filled -> TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = resolvedTextStyle,
            label = labelSlot,
            placeholder = placeholderSlot,
            leadingIcon = leadingIcon,
            trailingIcon = trailing,
            prefix = prefix,
            suffix = suffix,
            supportingText = supportingText,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else MULTI_LINE_MIN_LINES,
            shape = shape ?: TextFieldDefaults.shape,
            colors = filledColors(colors),
        )

        InputFieldStyle.Outlined -> OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = resolvedTextStyle,
            label = labelSlot,
            placeholder = placeholderSlot,
            leadingIcon = leadingIcon,
            trailingIcon = trailing,
            prefix = prefix,
            suffix = suffix,
            supportingText = supportingText,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else MULTI_LINE_MIN_LINES,
            shape = shape ?: OutlinedTextFieldDefaults.shape,
            colors = outlinedColors(colors),
        )
    }
}

@Composable
private fun filledColors(colors: InputFieldColors) = TextFieldDefaults.colors(
    focusedTextColor = colors.textColor,
    unfocusedTextColor = colors.textColor,
    errorTextColor = colors.textColor,
    focusedContainerColor = colors.containerColor,
    unfocusedContainerColor = colors.containerColor,
    errorContainerColor = colors.containerColor,
    cursorColor = colors.focusedIndicatorColor,
    focusedIndicatorColor = colors.focusedIndicatorColor,
    focusedLabelColor = colors.focusedIndicatorColor,
)

@Composable
private fun outlinedColors(colors: InputFieldColors) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = colors.textColor,
    unfocusedTextColor = colors.textColor,
    errorTextColor = colors.textColor,
    focusedContainerColor = colors.containerColor,
    unfocusedContainerColor = colors.containerColor,
    errorContainerColor = colors.containerColor,
    cursorColor = colors.focusedIndicatorColor,
    focusedBorderColor = colors.focusedIndicatorColor,
    focusedLabelColor = colors.focusedIndicatorColor,
)

/**
 * A [TextFieldValue] that follows [text]: the caller's String stays the source of truth, while the cursor and selection
 * the person set survive recomposition. Returns the current value and the setter to call before reporting a change.
 */
@Composable
internal fun rememberTextFieldValue(text: String): Pair<TextFieldValue, (TextFieldValue) -> Unit> {
    var state by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val current = if (state.text == text) state else TextFieldValue(text, TextRange(text.length))
    return current to { state = it }
}

private const val MULTI_LINE_MIN_LINES = 3