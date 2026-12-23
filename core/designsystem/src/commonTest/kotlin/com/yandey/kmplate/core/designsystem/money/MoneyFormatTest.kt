package com.yandey.kmplate.core.designsystem.money

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The same cases as the spec playground's MoneyFormat checks, so Kotlin and the spec format money identically. */
class MoneyFormatTest {
    private fun format(amount: Long, config: MoneyConfig) = MoneyFormat.format(amount, config)

    private fun parse(
        text: String,
        config: MoneyConfig,
        mode: MoneyInputMode = MoneyInputMode.Natural,
        allowNegative: Boolean = false,
    ) = MoneyFormat.parseInput(text, config, mode, allowNegative).let { "${it.amount} | ${it.display}" }

    @Test
    fun every_preset_uses_its_local_convention() {
        listOf(
            Triple(Currency.IDR, 1_250_000L, "Rp 1.250.000"),
            Triple(Currency.USD, 123_456L, "$1,234.56"),
            Triple(Currency.EUR, 123_456L, "1.234,56 €"),
            Triple(Currency.JPY, 1_235L, "¥1,235"),
            Triple(Currency.INR, 12_345_678L, "₹1,23,456.78"),
            Triple(Currency.INR, 99_900L, "₹999.00"),
            Triple(Currency.BHD, 1_250L, "BD 1.250"),
            Triple(Currency.VND, 1_250_000L, "1.250.000 ₫"),
            Triple(Currency.CHF, 123_456L, "CHF 1’234.56"),
        ).forEach { (currency, amount, expected) ->
            withClue("$currency $amount") { format(amount, MoneyConfig.of(currency)) shouldBe expected }
        }
    }

    @Test
    fun negative_amounts_use_the_chosen_style() {
        format(-123_456, MoneyConfig.of(Currency.USD)) shouldBe "-$1,234.56"
        format(-123_456, MoneyConfig.of(Currency.USD, negativeStyle = NegativeStyle.Parentheses)) shouldBe "($1,234.56)"
    }

    @Test
    fun display_shows_the_symbol_or_the_code_or_nothing() {
        format(123_456, MoneyConfig.of(Currency.USD, display = CurrencyDisplay.Code)) shouldBe "USD 1,234.56"
        format(123_456, MoneyConfig.of(Currency.USD, display = CurrencyDisplay.None)) shouldBe "1,234.56"
    }

    @Test
    fun overrides_replace_the_preset() {
        format(123_456, MoneyConfig.of(Currency.USD, groupingSeparator = GroupingSeparator.Space, decimalSeparator = DecimalSeparator.Comma)) shouldBe "$1 234,56"
        format(123_456, MoneyConfig.of(Currency.USD, symbolPosition = SymbolPosition.Suffix, symbolSpacing = true)) shouldBe "1,234.56 $"
        format(1_234_567, MoneyConfig.of(Currency.IDR, fractionDigits = 2)) shouldBe "Rp 12.345,67"
        format(1_234_567_890, MoneyConfig.of(Currency.USD, grouping = DigitGrouping.Indian)) shouldBe "$1,23,45,678.90"
    }

    @Test
    fun a_grouping_separator_equal_to_the_decimal_one_is_dropped_so_the_amount_reads_back() {
        // Found by MoneyFormatPropertyTest: "R$ 1,463,64" was typed back as 146.
        val config = MoneyConfig.of(Currency.BRL, groupingSeparator = GroupingSeparator.Comma)

        format(146_364, config) shouldBe "R$ 1463,64"
        parse(format(146_364, config), config) shouldBe "146364 | 1463,64"
    }

    @Test
    fun zero_and_sub_unit_amounts_pad_the_integer_part() {
        format(0, MoneyConfig.of(Currency.USD)) shouldBe "$0.00"
        format(5, MoneyConfig.of(Currency.USD)) shouldBe "$0.05"
    }

    @Test
    fun extreme_Longs_format_without_overflow() {
        format(Long.MAX_VALUE, MoneyConfig.of(Currency.USD)) shouldBe "$92,233,720,368,547,758.07"
        format(Long.MIN_VALUE, MoneyConfig.of(Currency.USD)) shouldBe "-$92,233,720,368,547,758.08"
    }

    @Test
    fun natural_input_reads_the_amount_people_type() {
        val usd = MoneyConfig.of(Currency.USD)
        parse("1234.5", usd) shouldBe "123450 | 1,234.5"
        parse("1,234,567", usd) shouldBe "123456700 | 1,234,567"
        parse("1.234,56", MoneyConfig.of(Currency.EUR)) shouldBe "123456 | 1.234,56"
        parse("12.3456", usd) shouldBe "1234 | 12.34"
        parse("1250000", MoneyConfig.of(Currency.IDR)) shouldBe "1250000 | 1.250.000"
    }

    @Test
    fun cents_input_shifts_digits_in_from_the_right() {
        val usd = MoneyConfig.of(Currency.USD)
        parse("12345", usd, MoneyInputMode.Cents) shouldBe "12345 | 123.45"
        parse("0007", usd, MoneyInputMode.Cents) shouldBe "7 | 0.07"
    }

    @Test
    fun a_minus_sign_counts_only_when_negatives_are_allowed() {
        val usd = MoneyConfig.of(Currency.USD)
        parse("-50", usd, allowNegative = true) shouldBe "-5000 | -50"
        parse("-50", usd, allowNegative = false) shouldBe "5000 | 50"
    }

    @Test
    fun input_too_large_for_a_Long_drops_the_extra_digits_instead_of_overflowing() {
        val usd = MoneyConfig.of(Currency.USD)
        MoneyFormat.parseInput("9".repeat(30), usd, MoneyInputMode.Natural, false).amount shouldBe 9_999_999_999_999_999_00L
        MoneyFormat.parseInput("9".repeat(30), usd, MoneyInputMode.Cents, false).amount shouldBe 999_999_999_999_999_999L
    }

    @Test
    fun non_digit_noise_and_emoji_are_ignored() {
        parse("\$1a2👍🏽3", MoneyConfig.of(Currency.USD)) shouldBe "12300 | 123"
        parse("", MoneyConfig.of(Currency.USD)) shouldBe "0 | 0"
    }
}