package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_change_currency
import com.yandey.kmplate.core.designsystem.generated.resources.common_currency_max
import com.yandey.kmplate.core.designsystem.generated.resources.common_currency_separator_clash
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.money.Currency
import com.yandey.kmplate.core.designsystem.money.CurrencyDisplay
import com.yandey.kmplate.core.designsystem.money.DecimalSeparator
import com.yandey.kmplate.core.designsystem.money.DigitGrouping
import com.yandey.kmplate.core.designsystem.money.GroupingSeparator
import com.yandey.kmplate.core.designsystem.money.MoneyConfig
import com.yandey.kmplate.core.designsystem.money.MoneyFormat
import com.yandey.kmplate.core.designsystem.money.MoneyInputMode
import com.yandey.kmplate.core.designsystem.money.NegativeStyle
import com.yandey.kmplate.core.designsystem.money.SymbolPosition
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

/**
 * Color overrides for [CurrencyField]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property focusedIndicatorColor The focused indicator color.
 * @property textColor The text color.
 * @property symbolColor The symbol color.
 */
@Immutable
data class CurrencyFieldColors(
    val containerColor: Color = Color.Unspecified,
    val focusedIndicatorColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
    val symbolColor: Color = Color.Unspecified,
)

/** Default values for [CurrencyField]. */
object CurrencyFieldDefaults {
    /** [CurrencyFieldColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        focusedIndicatorColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
        symbolColor: Color = Color.Unspecified,
    ): CurrencyFieldColors = CurrencyFieldColors(containerColor, focusedIndicatorColor, textColor, symbolColor)
}

/**
 * Enters money in any [currency], formatted as it is typed (MoneyFormat). [amount] is a Long of minor units in
 * [fractionDigits] decimals; every format rule left at Default / null follows the currency. Natural input types like a
 * calculator, Cents fills digits from the right like a card terminal. Above [maxAmount] the field shows an error.
 * [showCurrencyPicker] adds a currency chip; [onCurrencyClick] opens your picker.
 */
@Composable
fun CurrencyField(
    amount: Long,
    onAmountChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    currency: Currency = Currency.USD,
    display: CurrencyDisplay = CurrencyDisplay.Symbol,
    symbolPosition: SymbolPosition = SymbolPosition.Default,
    symbolSpacing: Boolean? = null,
    fractionDigits: Int? = null,
    groupingSeparator: GroupingSeparator = GroupingSeparator.Default,
    decimalSeparator: DecimalSeparator = DecimalSeparator.Default,
    grouping: DigitGrouping = DigitGrouping.Default,
    negativeStyle: NegativeStyle = NegativeStyle.Minus,
    allowNegative: Boolean = false,
    inputMode: MoneyInputMode = MoneyInputMode.Natural,
    maxAmount: Long? = null,
    label: String? = null,
    supportingText: String? = null,
    showCurrencyPicker: Boolean = false,
    style: InputFieldStyle = InputFieldStyle.Filled,
    textAlign: TextAlignment = TextAlignment.Start,
    isError: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    colors: CurrencyFieldColors = CurrencyFieldDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
    onCurrencyClick: (() -> Unit)? = null,
) {
    val config = remember(currency, display, symbolPosition, symbolSpacing, fractionDigits, groupingSeparator, decimalSeparator, grouping, negativeStyle) {
        MoneyConfig.of(currency, display, symbolPosition, symbolSpacing, fractionDigits, groupingSeparator, decimalSeparator, grouping, negativeStyle)
    }
    val parse = { text: String -> MoneyFormat.parseInput(text, config, inputMode, allowNegative) }
    // While the typed text still means [amount] keep it as typed ("12." mid-entry, "" for 0); otherwise show [amount] formatted.
    var typed by remember(config, inputMode, allowNegative) { mutableStateOf(TextFieldValue()) }
    val fieldValue = if (parse(typed.text).amount == amount) typed else editingText(amount, config, allowNegative).let { TextFieldValue(it, TextRange(it.length)) }

    val problem = moneyProblem(config, amount, maxAmount)
    val baseStyle = textStyle ?: MaterialTheme.typography.bodyLarge
    val suffixSymbol = config.symbolPosition == SymbolPosition.Suffix
    val symbol: (@Composable () -> Unit)? = if (config.symbol.isEmpty()) {
        null
    } else {
        (
            {
                MoneySymbol(config, baseStyle, if (enabled) colors.symbolColor else MaterialTheme.colorScheme.disabledContent())
            }
            )
    }
    InputFieldCore(
        value = fieldValue,
        onValueChange = { new ->
            val input = parse(new.text)
            typed = TextFieldValue(input.display, TextRange(input.display.length))
            if (input.amount != amount) onAmountChange(input.amount)
        },
        modifier = modifier,
        style = style,
        label = label,
        placeholder = null,
        isError = isError || problem != null,
        enabled = enabled,
        colors = InputFieldColors(colors.containerColor, colors.focusedIndicatorColor, colors.textColor),
        textStyle = baseStyle.copy(textAlign = if (textAlign == TextAlignment.End) TextAlign.End else TextAlign.Start),
        shape = shape,
        prefix = symbol.takeUnless { suffixSymbol },
        suffix = symbol.takeIf { suffixSymbol },
        trailingIcon = if (showCurrencyPicker) ({ CurrencyChip(currency, enabled, onCurrencyClick) }) else null,
        supportingText = (problem ?: supportingText)?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboard(config, inputMode), imeAction = imeAction),
        keyboardActions = imeKeyboardActions(onImeAction),
    )
}

/** A configuration that can't work (same decimal and grouping separator) or an amount above [maxAmount]; null when fine. */
@Composable
private fun moneyProblem(
    config: MoneyConfig,
    amount: Long,
    maxAmount: Long?,
): String? = when {
    config.fractionDigits > 0 && config.groupingSeparator.isNotEmpty() && config.groupingSeparator == config.decimalSeparator ->
        stringResource(Res.string.common_currency_separator_clash)

    maxAmount != null && amount.absoluteValue > maxAmount -> stringResource(Res.string.common_currency_max, MoneyFormat.format(maxAmount, config))

    else -> null
}

/** The currency symbol as the field's prefix or suffix, spaced from the number as the currency writes it. */
@Composable
private fun MoneySymbol(
    config: MoneyConfig,
    style: TextStyle,
    color: Color,
) {
    val gap = if (config.symbolSpacing) SymbolSpacing else SymbolGap
    val suffix = config.symbolPosition == SymbolPosition.Suffix
    Row {
        if (suffix) Spacer(Modifier.width(gap))
        Text(config.symbol, style = style, color = color.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant })
        if (!suffix) Spacer(Modifier.width(gap))
    }
}

/** A decimal key only when the person types the decimals themselves. */
private fun moneyKeyboard(config: MoneyConfig, inputMode: MoneyInputMode): KeyboardType =
    if (config.fractionDigits > 0 && inputMode == MoneyInputMode.Natural) KeyboardType.Decimal else KeyboardType.Number

/** The text shown for [amount] while editing: the number without the symbol (the field shows that as a prefix/suffix). */
private fun editingText(
    amount: Long,
    config: MoneyConfig,
    allowNegative: Boolean,
): String {
    val number = MoneyFormat.number(amount, config)
    return when {
        amount >= 0 || !allowNegative -> number
        config.parentheses -> "($number)"
        else -> "-$number"
    }
}

@Composable
private fun CurrencyChip(
    currency: Currency,
    enabled: Boolean,
    onClick: (() -> Unit)?,
) {
    val description = stringResource(Res.string.cd_change_currency)
    Surface(
        onClick = { onClick?.invoke() },
        enabled = enabled && onClick != null,
        shape = ShapeTokens.Small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.disabledContent(),
        modifier = Modifier.padding(end = Spacing.M).semantics { contentDescription = description },
    ) {
        Row(
            Modifier.heightIn(min = ChipMinHeight).padding(start = ChipStartPadding, end = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(currency.name, style = MaterialTheme.typography.labelLarge)
            Icon(AppIcons.ArrowDropDown, contentDescription = null, modifier = Modifier.size(ChipIconSize))
        }
    }
}

private val SymbolGap = 2.dp
private val SymbolSpacing = 6.dp
private val ChipIconSize = 18.dp
private val ChipMinHeight = 32.dp
private val ChipStartPadding = 10.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CurrencyFieldStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        CurrencyField(amount = 123_456, onAmountChange = {}, label = "USD")
        CurrencyField(amount = 1_250_000, onAmountChange = {}, label = "IDR", currency = Currency.IDR, showCurrencyPicker = true, onCurrencyClick = {})
        CurrencyField(amount = 123_456, onAmountChange = {}, label = "EUR, outlined, end", currency = Currency.EUR, style = InputFieldStyle.Outlined, textAlign = TextAlignment.End)
        CurrencyField(amount = 12_345_678, onAmountChange = {}, label = "INR, Indian grouping", currency = Currency.INR)
        CurrencyField(amount = -150_000, onAmountChange = {}, label = "Negative", allowNegative = true, negativeStyle = NegativeStyle.Parentheses)
        CurrencyField(amount = 500_000, onAmountChange = {}, label = "Over max", maxAmount = 100_000)
        CurrencyField(amount = 999, onAmountChange = {}, label = "Disabled", enabled = false)
    }
}