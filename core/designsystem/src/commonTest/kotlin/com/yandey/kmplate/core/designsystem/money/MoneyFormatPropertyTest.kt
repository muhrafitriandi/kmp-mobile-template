package com.yandey.kmplate.core.designsystem.money

import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** Random amounts, presets, overrides and typed text (ADR 0028): what [MoneyFormatTest]'s fixed cases can't enumerate. */
class MoneyFormatPropertyTest {
    private val presets = Arb.enum<Currency>().map { MoneyConfig.of(it) }

    // Any combination the API accepts, with up to four decimals.
    private val anyConfig = Arb.bind(
        Arb.enum<Currency>(),
        Arb.enum<CurrencyDisplay>(),
        Arb.enum<SymbolPosition>(),
        Arb.boolean().orNull(),
        Arb.int(0..4).orNull(),
        Arb.enum<GroupingSeparator>(),
        Arb.enum<DecimalSeparator>(),
        Arb.enum<DigitGrouping>(),
        Arb.enum<NegativeStyle>(),
    ) { currency, display, position, spacing, digits, grouping, decimal, digitGrouping, negative ->
        MoneyConfig.of(currency, display, position, spacing, digits, grouping, decimal, digitGrouping, negative)
    }

    // Long.MIN_VALUE has no positive twin, so typing it back can't be exact: everything else round-trips.
    private val amounts = Arb.long(-Long.MAX_VALUE..Long.MAX_VALUE)

    @Test
    fun aFormattedAmount_typedBackIn_isTheSameAmount() = runTest {
        checkAll(amounts, anyConfig) { amount, config ->
            val typed = MoneyFormat.format(amount, config)

            MoneyFormat.parseInput(typed, config, MoneyInputMode.Natural, allowNegative = true).amount shouldBe amount
        }
    }

    @Test
    fun theNumber_typedInCentsMode_isTheSameAmount() = runTest {
        checkAll(Arb.long(0..Long.MAX_VALUE), anyConfig) { amount, config ->
            MoneyFormat.parseInput(MoneyFormat.number(amount, config), config, MoneyInputMode.Cents, allowNegative = false).amount shouldBe amount
        }
    }

    @Test
    fun theNumber_hasTheAmountsDigits_andTheFractionAfterTheDecimalSeparator() = runTest {
        checkAll(amounts, presets) { amount, config ->
            val number = MoneyFormat.number(amount, config)

            number.filter(Char::isDigit).trimStart('0') shouldBe amount.toString().removePrefix("-").trimStart('0')
            if (config.fractionDigits > 0) number.substringAfterLast(config.decimalSeparator).length shouldBe config.fractionDigits
        }
    }

    @Test
    fun aNegativeAmount_isThePositiveOne_withTheChosenSign() = runTest {
        checkAll(Arb.long(1..Long.MAX_VALUE), anyConfig) { amount, config ->
            val positive = MoneyFormat.format(amount, config)

            MoneyFormat.format(-amount, config) shouldBe if (config.parentheses) "($positive)" else "-$positive"
        }
    }

    @Test
    fun anyTypedText_neverThrows_andItsDisplayReadsBackAsTheSameAmount() = runTest {
        checkAll(Arb.string(0..40), anyConfig, Arb.enum<MoneyInputMode>(), Arb.boolean()) { text, config, mode, allowNegative ->
            val input = MoneyFormat.parseInput(text, config, mode, allowNegative)

            // What the field shows after a keystroke is what the next keystroke edits: it must mean the same amount.
            MoneyFormat.parseInput(input.display, config, mode, allowNegative).amount shouldBe input.amount
        }
    }
}