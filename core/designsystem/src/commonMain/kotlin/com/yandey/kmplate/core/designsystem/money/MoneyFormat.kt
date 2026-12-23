package com.yandey.kmplate.core.designsystem.money

private const val GROUP_SIZE = 3
private const val INDIAN_GROUP_SIZE = 2
private const val RADIX = 10L

/**
 * The effective format: a [Currency] preset with any overrides applied. Build it with [MoneyConfig.of].
 *
 * @property fractionDigits How many digits follow the decimal separator.
 * @property symbol The symbol or code shown, or "" for none.
 * @property symbolPosition Prefix or Suffix (never Default here).
 * @property symbolSpacing Whether a space separates the symbol from the number.
 * @property groupingSeparator The text between digit groups.
 * @property decimalSeparator The text before the decimals.
 * @property indianGrouping Whether digits group as lakh and crore (12,34,567).
 * @property parentheses Whether a negative amount is wrapped in parentheses instead of a minus sign.
 */
data class MoneyConfig(
    val fractionDigits: Int,
    val symbol: String,
    val symbolPosition: SymbolPosition,
    val symbolSpacing: Boolean,
    val groupingSeparator: String,
    val decimalSeparator: String,
    val indianGrouping: Boolean,
    val parentheses: Boolean,
) {
    /** Builds a [MoneyConfig] from a [Currency] and overrides. */
    companion object {
        /**
         * Overrides left at Default / null keep the currency's convention. A grouping separator that is the same as the
         * decimal separator is dropped, so every amount reads back the same. Same rules as the spec's playground.
         */
        @Suppress("LongParameterList")
        fun of(
            currency: Currency,
            display: CurrencyDisplay = CurrencyDisplay.Symbol,
            symbolPosition: SymbolPosition = SymbolPosition.Default,
            symbolSpacing: Boolean? = null,
            fractionDigits: Int? = null,
            groupingSeparator: GroupingSeparator = GroupingSeparator.Default,
            decimalSeparator: DecimalSeparator = DecimalSeparator.Default,
            grouping: DigitGrouping = DigitGrouping.Default,
            negativeStyle: NegativeStyle = NegativeStyle.Minus,
        ): MoneyConfig {
            val decimal = (decimalSeparator.takeUnless { it == DecimalSeparator.Default } ?: currency.decimalSeparator).text
            val group = (groupingSeparator.takeUnless { it == GroupingSeparator.Default } ?: currency.groupingSeparator).text
            return MoneyConfig(
                fractionDigits = (fractionDigits ?: currency.fractionDigits).coerceAtLeast(0),
                symbol = when (display) {
                    CurrencyDisplay.Symbol -> currency.symbol
                    CurrencyDisplay.Code -> currency.name
                    CurrencyDisplay.None -> ""
                },
                symbolPosition = symbolPosition.takeUnless { it == SymbolPosition.Default } ?: currency.symbolPosition,
                symbolSpacing = if (display == CurrencyDisplay.Code) true else symbolSpacing ?: currency.symbolSpacing,
                // "1,463,64" can't be read back: with both separators the same, the digits aren't grouped ("1463,64").
                groupingSeparator = group.takeUnless { it == decimal }.orEmpty(),
                decimalSeparator = decimal,
                indianGrouping = (grouping.takeUnless { it == DigitGrouping.Default } ?: currency.grouping) == DigitGrouping.Indian,
                parentheses = negativeStyle == NegativeStyle.Parentheses,
            )
        }
    }
}

/**
 * What [MoneyFormat.parseInput] made of the typed text: the amount in minor units and the text to show while editing.
 *
 * @property amount The amount in minor units.
 * @property display The formatted text for the field.
 */
data class MoneyInput(
    val amount: Long,
    val display: String,
)

/** Money is a Long of minor units (cents). Formatting and parsing use integer math only, never Double. */
object MoneyFormat {
    /** "Rp 1.250.000", "$1,234.56", "1.234,56 €", "₹1,23,456.78". */
    fun format(amount: Long, config: MoneyConfig): String {
        val number = number(amount, config)
        val space = if (config.symbolSpacing && config.symbol.isNotEmpty()) " " else ""
        val body = when {
            config.symbol.isEmpty() -> number
            config.symbolPosition == SymbolPosition.Suffix -> number + space + config.symbol
            else -> config.symbol + space + number
        }
        return wrapNegative(body, amount < 0, config)
    }

    /** The number without symbol or sign: "1,234.56". */
    fun number(amount: Long, config: MoneyConfig): String {
        // toString keeps Long.MIN_VALUE exact, where negating it would overflow.
        val digits = amount.toString().removePrefix("-").padStart(config.fractionDigits + 1, '0')
        val integer = digits.dropLast(config.fractionDigits)
        val fraction = digits.takeLast(config.fractionDigits)
        return group(integer, config) + if (config.fractionDigits > 0) config.decimalSeparator + fraction else ""
    }

    /** Turns typed text into minor units and the text to show while editing. Digits that would overflow a Long are dropped. */
    fun parseInput(
        text: String,
        config: MoneyConfig,
        mode: MoneyInputMode,
        allowNegative: Boolean,
    ): MoneyInput {
        val negative = allowNegative && (text.contains('-') || text.contains('('))
        val (amount, display) = when (mode) {
            MoneyInputMode.Cents -> {
                var digits = text.filter(Char::isDigit).trimStart('0').ifEmpty { "0" }
                while (digits.toLongOrNull() == null) digits = digits.dropLast(1)
                val cents = digits.toLong()
                cents to number(cents, config)
            }

            MoneyInputMode.Natural -> parseNatural(text, config)
        }
        return MoneyInput(if (negative) -amount else amount, wrapNegative(display, negative && amount > 0, config))
    }

    private fun parseNatural(text: String, config: MoneyConfig): Pair<Long, String> {
        val integer = StringBuilder()
        var fraction: StringBuilder? = null
        for (ch in text) {
            val typedFraction = fraction
            when {
                !ch.isDigit() -> if (config.fractionDigits > 0 && typedFraction == null && isDecimalKey(ch, config)) fraction = StringBuilder()
                typedFraction == null -> integer.append(ch)
                typedFraction.length < config.fractionDigits -> typedFraction.append(ch)
            }
        }
        val fractionValue = fraction?.toString().orEmpty().padEnd(config.fractionDigits, '0').ifEmpty { "0" }.toLong()
        val scale = pow10(config.fractionDigits)
        var whole = integer.toString().trimStart('0').ifEmpty { "0" }
        while (whole.length > 1 && !fits(whole, scale, fractionValue)) whole = whole.dropLast(1)
        val display = group(whole, config) + if (fraction != null) config.decimalSeparator + fraction else ""
        return whole.toLong() * scale + fractionValue to display
    }

    /** The currency's decimal key, or "." too when "." isn't its grouping separator (many keypads only have "."). */
    private fun isDecimalKey(ch: Char, config: MoneyConfig): Boolean = ch.toString() == config.decimalSeparator ||
        (config.decimalSeparator != "." && ch == '.' && config.groupingSeparator != ".")

    private fun fits(
        whole: String,
        scale: Long,
        fraction: Long,
    ): Boolean {
        val value = whole.toLongOrNull() ?: return false
        return value <= (Long.MAX_VALUE - fraction) / scale
    }

    private fun pow10(exponent: Int): Long = (0 until exponent).fold(1L) { acc, _ -> acc * RADIX }

    private fun group(integer: String, config: MoneyConfig): String {
        val separator = config.groupingSeparator
        if (separator.isEmpty() || integer.length <= GROUP_SIZE) return integer
        val tail = integer.takeLast(GROUP_SIZE)
        val headGroup = if (config.indianGrouping) INDIAN_GROUP_SIZE else GROUP_SIZE
        val head = integer.dropLast(GROUP_SIZE).reversed().chunked(headGroup).map(String::reversed).reversed()
        return (head + tail).joinToString(separator)
    }

    private fun wrapNegative(
        text: String,
        negative: Boolean,
        config: MoneyConfig,
    ): String = when {
        !negative -> text
        config.parentheses -> "($text)"
        else -> "-$text"
    }
}