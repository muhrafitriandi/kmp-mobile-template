package com.yandey.kmplate.core.designsystem.format

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class DateDisplayTest {
    @Test
    fun theYearOfTheWeek_isRefused_andNamed() {
        // "YYYY" writes 2027 for 2026-12-31 in some countries.
        shouldThrow<IllegalArgumentException> { DateDisplay.Pattern("dd MMM YYYY") }.message shouldContain "'Y'"
        shouldThrow<IllegalArgumentException> { DateDisplay.Skeleton("YMMMd") }.message shouldContain "'Y'"
    }

    @Test
    fun aSkeleton_hasNoHours() {
        // dateTime adds them, in the user's clock.
        shouldThrow<IllegalArgumentException> { DateDisplay.Skeleton("yMMMdHm") }
    }

    @Test
    fun aBlankFormat_isRefused() {
        shouldThrow<IllegalArgumentException> { DateDisplay.Pattern(" ") }
        shouldThrow<IllegalArgumentException> { DateDisplay.Skeleton("") }
    }

    @Test
    fun quotedText_andOtherScripts_mayHoldAnyLetter() {
        shouldNotThrowAny {
            DateDisplay.Pattern("dd 'of' MMMM yyyy 'at' HH:mm")
            DateDisplay.Pattern("y年M月d日")
        }
    }
}