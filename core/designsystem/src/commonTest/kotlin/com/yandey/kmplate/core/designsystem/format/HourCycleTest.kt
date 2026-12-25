package com.yandey.kmplate.core.designsystem.format

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class HourCycleTest {
    @Test
    fun a12HourPattern_becomes24Hours_withoutItsDayPeriod() {
        "h:mm:ss\u202Fa".withHourCycle(HourCycle.H24) shouldBe "HH:mm:ss"
        "a h:mm:ss".withHourCycle(HourCycle.H24) shouldBe "HH:mm:ss"
        "K:mm:ss a".withHourCycle(HourCycle.H24) shouldBe "HH:mm:ss"
    }

    @Test
    fun a24HourPattern_becomes12Hours_withADayPeriod() {
        "HH.mm.ss".withHourCycle(HourCycle.H12) shouldBe "h.mm.ss a"
        "H:mm:ss".withHourCycle(HourCycle.H12) shouldBe "h:mm:ss a"
    }

    @Test
    fun aPatternAlreadyInTheCycle_keepsItsShape() {
        "h:mm:ss\u202Fa".withHourCycle(HourCycle.H12) shouldBe "h:mm:ss\u202Fa"
        "HH:mm:ss".withHourCycle(HourCycle.H24) shouldBe "HH:mm:ss"
    }

    @Test
    fun quotedText_isNeverChanged() {
        "HH 'h' mm".withHourCycle(HourCycle.H12) shouldBe "h 'h' mm a"
        "h 'a' mm a".withHourCycle(HourCycle.H24) shouldBe "HH 'a' mm"
    }

    @Test
    fun longDayPeriods_becomeAmPm() {
        // java.time before Android 14 has no letter `B`; ICU uses it for "下午" in zh-TW.
        "Bh:mm".withHourCycle(HourCycle.H12) shouldBe "ah:mm"
        "h:mm B".withHourCycle(HourCycle.H24) shouldBe "HH:mm"
    }

    @Test
    fun withoutItsDayPeriod_aTimeStaysApartFromTheDate() {
        // Found by LocaleFormatPropertyTest: zh-TW showed "1900/12/2800:00".
        "y/M/d ah:mm".withHourCycle(HourCycle.H24) shouldBe "y/M/d HH:mm"
        "d MMM y, h:mm a".withHourCycle(HourCycle.H24) shouldBe "d MMM y, HH:mm"
        "h:mm a, d/M/y".withHourCycle(HourCycle.H24) shouldBe "HH:mm, d/M/y"
        "h:mm a d/M/y".withHourCycle(HourCycle.H24) shouldBe "HH:mm d/M/y"
    }
}
