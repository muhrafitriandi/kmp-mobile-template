package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_hide_password
import com.yandey.kmplate.core.designsystem.generated.resources.cd_show_password
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** An input for secrets: masked until the eye icon is tapped. The caller owns [visible] and flips it in [onVisibilityChange]. */
@Composable
public fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    onVisibilityChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    supportingText: String? = null,
    visible: Boolean = false,
    style: InputFieldStyle = InputFieldStyle.Filled,
    isError: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    colors: InputFieldColors = InputFieldDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val (fieldValue, setFieldValue) = rememberTextFieldValue(value)
    InputFieldCore(
        value = fieldValue,
        onValueChange = { new ->
            setFieldValue(new)
            if (new.text != value) onValueChange(new.text)
        },
        modifier = modifier,
        style = style,
        label = label,
        placeholder = null,
        isError = isError,
        enabled = enabled,
        colors = colors,
        textStyle = textStyle,
        shape = shape,
        trailingIcon = {
            IconButton(onClick = { onVisibilityChange(!visible) }, enabled = enabled) {
                Icon(
                    painter = if (visible) AppIcons.VisibilityOff else AppIcons.Visibility,
                    contentDescription = stringResource(if (visible) Res.string.cd_hide_password else Res.string.cd_show_password),
                )
            }
        },
        supportingText = supportingText?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = imeKeyboardActions(onImeAction),
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PasswordFieldStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PasswordField(value = "hunter2", onValueChange = {}, onVisibilityChange = {}, label = "Masked")
        PasswordField(value = "hunter2", onValueChange = {}, onVisibilityChange = {}, label = "Visible", visible = true)
        PasswordField(value = "abc", onValueChange = {}, onVisibilityChange = {}, label = "Error", isError = true, supportingText = "Too short")
        PasswordField(value = "hunter2", onValueChange = {}, onVisibilityChange = {}, label = "Disabled", enabled = false, style = InputFieldStyle.Outlined)
    }
}