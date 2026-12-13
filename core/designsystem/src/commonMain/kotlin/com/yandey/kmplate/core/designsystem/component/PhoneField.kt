package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_change_country
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_gb
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_id
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_in
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_jp
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_sg
import com.yandey.kmplate.core.designsystem.generated.resources.common_country_us
import com.yandey.kmplate.core.designsystem.generated.resources.common_phone_length
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The countries PhoneField knows (spec `countries`): dial code, flag and national number mask (`#` = digit).
 *
 * @property dialCode The international prefix, e.g. "+62".
 * @property flag The country's flag emoji.
 * @property mask The national number's shape; each `#` is one digit.
 */
public enum class PhoneCountry(
    public val dialCode: String,
    public val flag: String,
    public val mask: String,
) {
    ID("+62", "🇮🇩", "###-####-####"),
    US("+1", "🇺🇸", "(###) ###-####"),
    GB("+44", "🇬🇧", "#### ######"),
    SG("+65", "🇸🇬", "#### ####"),
    JP("+81", "🇯🇵", "##-####-####"),
    IN("+91", "🇮🇳", "#####-#####"),
}

/**
 * Color overrides for [PhoneField]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property chipColor The chip color.
 * @property textColor The text color.
 */
@Immutable
public data class PhoneFieldColors(
    val containerColor: Color = Color.Unspecified,
    val chipColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [PhoneField]. */
public object PhoneFieldDefaults {
    /** [PhoneFieldColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        containerColor: Color = Color.Unspecified,
        chipColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
    ): PhoneFieldColors = PhoneFieldColors(containerColor, chipColor, textColor)
}

/**
 * Enters a phone number with its [country]: the dial code is a chip ([onCountryClick] opens your picker) and the
 * national [number] (digits only) is shown with the country's mask. With [validateLength], a number shorter than the
 * mask shows an error in place of [supportingText].
 */
@Composable
public fun PhoneField(
    number: String,
    onNumberChange: (String) -> Unit,
    onCountryClick: () -> Unit,
    modifier: Modifier = Modifier,
    country: PhoneCountry = PhoneCountry.ID,
    showFlag: Boolean = true,
    showDialCode: Boolean = true,
    validateLength: Boolean = false,
    label: String? = null,
    supportingText: String? = null,
    style: InputFieldStyle = InputFieldStyle.Filled,
    isError: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    colors: PhoneFieldColors = PhoneFieldDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val mask = remember(country) { PhoneMask(country.mask) }
    val digits = number.filter(Char::isDigit)
    val tooShort = validateLength && digits.length < mask.digitCount
    val lengthError = if (tooShort) stringResource(Res.string.common_phone_length, mask.digitCount, stringResource(country.displayName)) else null
    val (fieldValue, setFieldValue) = rememberTextFieldValue(digits)
    InputFieldCore(
        value = fieldValue,
        onValueChange = { new ->
            val cleaned = new.text.filter(Char::isDigit)
            setFieldValue(if (cleaned == new.text) new else new.copy(text = cleaned))
            if (cleaned != digits) onNumberChange(cleaned)
        },
        modifier = modifier,
        style = style,
        label = label,
        placeholder = country.mask.replace('#', '0'),
        isError = isError || tooShort,
        enabled = enabled,
        colors = InputFieldColors(colors.containerColor, Color.Unspecified, colors.textColor),
        textStyle = textStyle,
        shape = shape,
        leadingIcon = { CountryChip(country, showFlag, showDialCode, enabled, colors, onCountryClick) },
        supportingText = (lengthError ?: supportingText)?.let { { Text(it) } },
        visualTransformation = mask,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = imeAction),
        keyboardActions = imeKeyboardActions(onImeAction),
    )
}

private val PhoneCountry.displayName: StringResource
    get() = when (this) {
        PhoneCountry.ID -> Res.string.common_country_id
        PhoneCountry.US -> Res.string.common_country_us
        PhoneCountry.GB -> Res.string.common_country_gb
        PhoneCountry.SG -> Res.string.common_country_sg
        PhoneCountry.JP -> Res.string.common_country_jp
        PhoneCountry.IN -> Res.string.common_country_in
    }

@Composable
private fun CountryChip(
    country: PhoneCountry,
    showFlag: Boolean,
    showDialCode: Boolean,
    enabled: Boolean,
    colors: PhoneFieldColors,
    onClick: () -> Unit,
) {
    val description = stringResource(Res.string.cd_change_country)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ShapeTokens.Small,
        color = colors.chipColor.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHigh },
        contentColor = colors.textColor.takeOrElse { MaterialTheme.colorScheme.onSurface },
        modifier = Modifier.padding(start = Spacing.S).semantics { contentDescription = description },
    ) {
        Row(
            Modifier.padding(start = Spacing.S, end = Spacing.Xs, top = Spacing.Xs, bottom = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showFlag) Text(country.flag, style = MaterialTheme.typography.labelLarge)
            Text(if (showDialCode) country.dialCode else country.name, style = MaterialTheme.typography.labelLarge)
            Icon(AppIcons.ArrowDropDown, contentDescription = null, modifier = Modifier.size(ChipIconSize))
        }
    }
}

private val ChipIconSize = 18.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PhoneFieldStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PhoneField(number = "81234567890", onNumberChange = {}, onCountryClick = {}, label = "Indonesia")
        PhoneField(number = "4155550123", onNumberChange = {}, onCountryClick = {}, label = "United States", country = PhoneCountry.US, style = InputFieldStyle.Outlined)
        PhoneField(number = "8123", onNumberChange = {}, onCountryClick = {}, label = "Too short", validateLength = true)
        PhoneField(number = "", onNumberChange = {}, onCountryClick = {}, label = "No flag, code", country = PhoneCountry.JP, showFlag = false, showDialCode = false)
        PhoneField(number = "91234567", onNumberChange = {}, onCountryClick = {}, label = "Disabled", country = PhoneCountry.SG, enabled = false)
    }
}