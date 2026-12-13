package com.yandey.kmplate.core.designsystem.money

/** How the currency is shown next to the amount: its symbol ($), its ISO code (USD) or nothing. */
public enum class CurrencyDisplay { Symbol, Code, None }

/** Default = the currency's own convention. */
public enum class SymbolPosition { Default, Prefix, Suffix }

/** The character between digit groups. Default = the currency's own convention. */
public enum class GroupingSeparator(internal val text: String) {
    Default(""),
    Comma(","),
    Period("."),
    Space(" "),
    Apostrophe("’"),
    None(""),
}

/** The character before the decimals. Default = the currency's own convention. */
public enum class DecimalSeparator(internal val text: String) {
    Default(""),
    Period("."),
    Comma(","),
}

/** Thousands: 1,234,567. Indian: 12,34,567 (lakh and crore). */
public enum class DigitGrouping { Default, Thousands, Indian }

/** How a negative amount is shown: -$5.00 (Minus) or ($5.00) (Parentheses). */
public enum class NegativeStyle { Minus, Parentheses }

/** Natural: people type the amount, a decimal separator starts the decimals. Cents: digits shift in from the right, like a card terminal. */
public enum class MoneyInputMode { Natural, Cents }

/**
 * Currency presets from the design system spec (`spec.currencies`): each one's local formatting convention.
 *
 * @property symbol The currency's symbol, e.g. "Rp" or "$".
 * @property fractionDigits How many minor-unit digits it has: 0 for IDR, 2 for USD, 3 for BHD.
 * @property groupingSeparator Its local thousands separator.
 * @property decimalSeparator Its local decimal separator.
 * @property grouping How it groups digits.
 * @property symbolPosition Whether the symbol goes before or after the amount.
 * @property symbolSpacing Whether a space separates the symbol from the amount.
 */
@Suppress("LongParameterList", "MagicNumber") // the currency table is data from spec.currencies
public enum class Currency(
    public val symbol: String,
    public val fractionDigits: Int,
    public val groupingSeparator: GroupingSeparator,
    public val decimalSeparator: DecimalSeparator,
    public val grouping: DigitGrouping,
    public val symbolPosition: SymbolPosition,
    public val symbolSpacing: Boolean,
) {
    IDR("Rp", 0, GroupingSeparator.Period, DecimalSeparator.Comma, DigitGrouping.Thousands, SymbolPosition.Prefix, true),
    USD("$", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    EUR("€", 2, GroupingSeparator.Period, DecimalSeparator.Comma, DigitGrouping.Thousands, SymbolPosition.Suffix, true),
    JPY("¥", 0, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    GBP("£", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    SGD("S$", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    MYR("RM", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    CNY("CN¥", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    INR("₹", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Indian, SymbolPosition.Prefix, false),
    KRW("₩", 0, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    AUD("A$", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    CHF("CHF", 2, GroupingSeparator.Apostrophe, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, true),
    BRL("R$", 2, GroupingSeparator.Period, DecimalSeparator.Comma, DigitGrouping.Thousands, SymbolPosition.Prefix, true),
    THB("฿", 2, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, false),
    VND("₫", 0, GroupingSeparator.Period, DecimalSeparator.Comma, DigitGrouping.Thousands, SymbolPosition.Suffix, true),
    BHD("BD", 3, GroupingSeparator.Comma, DecimalSeparator.Period, DigitGrouping.Thousands, SymbolPosition.Prefix, true),
}