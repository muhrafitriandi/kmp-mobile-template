package com.yandey.kmplate.core.designsystem.money

/** How the currency is shown next to the amount: its symbol ($), its ISO code (USD) or nothing. */
enum class CurrencyDisplay { Symbol, Code, None }

/** Default = the currency's own convention. */
enum class SymbolPosition { Default, Prefix, Suffix }

enum class GroupingSeparator(internal val text: String) {
    Default(""),
    Comma(","),
    Period("."),
    Space(" "),
    Apostrophe("’"),
    None(""),
}

enum class DecimalSeparator(internal val text: String) {
    Default(""),
    Period("."),
    Comma(","),
}

/** Thousands: 1,234,567. Indian: 12,34,567 (lakh and crore). */
enum class DigitGrouping { Default, Thousands, Indian }

enum class NegativeStyle { Minus, Parentheses }

/** Natural: people type the amount, a decimal separator starts the decimals. Cents: digits shift in from the right, like a card terminal. */
enum class MoneyInputMode { Natural, Cents }

/** Currency presets from the design system spec (`spec.currencies`): each one's local formatting convention. */
@Suppress("LongParameterList", "MagicNumber") // the currency table is data from spec.currencies
enum class Currency(
    val symbol: String,
    val fractionDigits: Int,
    val groupingSeparator: GroupingSeparator,
    val decimalSeparator: DecimalSeparator,
    val grouping: DigitGrouping,
    val symbolPosition: SymbolPosition,
    val symbolSpacing: Boolean,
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