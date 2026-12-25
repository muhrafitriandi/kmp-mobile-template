package com.yandey.kmplate.core.designsystem.format

import com.yandey.kmplate.core.designsystem.format.RelativeTime.Unit
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RelativeTimeTest {
    private val now = Instant.parse("2026-12-05T10:00:00Z")

    @Test
    fun eachUnit_startsWhereTheOneBeforeItEnds_inBothDirections() {
        at(59.seconds) shouldBe RelativeTime(0, Unit.NOW)
        at((-59).seconds) shouldBe RelativeTime(0, Unit.NOW)
        at((-1).minutes) shouldBe RelativeTime(-1, Unit.MINUTES)
        at(59.minutes + 59.seconds) shouldBe RelativeTime(59, Unit.MINUTES)
        at((-1).hours) shouldBe RelativeTime(-1, Unit.HOURS)
        at((-23).hours - 59.minutes) shouldBe RelativeTime(-23, Unit.HOURS)
        at((-1).days) shouldBe RelativeTime(-1, Unit.DAYS)
        at(1.days) shouldBe RelativeTime(1, Unit.DAYS)
    }

    @Test
    fun days_areCalendarDays_notPeriodsOf24Hours() {
        // Saturday 10:00; Thursday 23:00 is 35 hours ago and still two days back.
        at((-35).hours) shouldBe RelativeTime(-2, Unit.DAYS)
        at((-34).hours) shouldBe RelativeTime(-1, Unit.DAYS)
    }

    @Test
    fun theZone_decidesWhichDayItWas() {
        // 34 hours ago is Friday 00:00 in UTC, and Thursday 19:00 in New York (now: Saturday 05:00).
        at((-34).hours, TimeZone.of("America/New_York")) shouldBe RelativeTime(-2, Unit.DAYS)
    }

    private fun at(distance: Duration, timeZone: TimeZone = TimeZone.UTC) = RelativeTime.between(now, now + distance, timeZone)
}