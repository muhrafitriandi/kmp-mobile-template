package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class NormalizeTest {
    private fun Validator<String, String, Nothing>.gives(vararg rows: Pair<String, String>) = rows.forEach { (input, output) ->
        withClue("input=[$input]") { validate(input) shouldBe Result.Success(output) }
    }

    @Test
    fun trim_collapseSpaces_lowercase() {
        Normalize.trim().gives("  a b  " to "a b", "" to "")
        Normalize.collapseSpaces().gives("  Ada \t  Lovelace\n" to "Ada Lovelace", "   " to "")
        Normalize.lowercase().gives("ÄDA@Mail.COM" to "äda@mail.com")
    }

    @Test
    fun digits_removesAMask() {
        Normalize.digits().gives("+62 812-3456-789" to "628123456789", "(021) 555" to "021555", "١٢" to "", "" to "")
    }

    @Test
    fun number_rewritesTheLocaleNotation_forRulesDecimal() {
        Normalize.number(decimalSeparator = ',', groupingSeparator = '.').gives("1.234,5" to "1234.5", " 0,25 " to "0.25")
        Normalize.number(groupingSeparator = ',').gives("1,234.5" to "1234.5")
        Normalize.number().gives("1.5" to "1.5")
        val amount = Normalize.number(decimalSeparator = ',', groupingSeparator = '.') then Rules.decimal()
        amount.validate("1.234,50") shouldBe Result.Success(1234.5)
        shouldThrow<IllegalArgumentException> { Normalize.number(decimalSeparator = '.', groupingSeparator = '.') }
    }
}