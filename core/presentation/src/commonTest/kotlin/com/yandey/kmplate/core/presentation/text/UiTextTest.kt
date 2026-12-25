package com.yandey.kmplate.core.presentation.text

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

class UiTextTest {
    @Test
    fun datesAndLocalizedNumbers_areWrittenInTheLocale_everythingElseAsItIs() {
        val args = listOf(LocalDate(2026, 12, 3), LocalizedNumber(1500.5), 2026, "Ada")

        args.localized("en-US").toList() shouldBe listOf("Dec 3, 2026", "1,500.5", 2026, "Ada")
        args.localized("id-ID").toList() shouldBe listOf("3 Des 2026", "1.500,5", 2026, "Ada")
    }
}