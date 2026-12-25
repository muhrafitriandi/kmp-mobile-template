package com.yandey.kmplate.core.designsystem.format

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Skeletons, relative times and ranges: Android's ICU (device only) and Foundation write the same in every locale tested. */
class DatePatternsContractIntegrationTest {
    private val date = LocalDate(2026, 12, 3)
    private val now = LocalDateTime(2026, 12, 3, 14, 5).toInstant(TimeZone.UTC)

    @Test
    fun aSkeleton_isWrittenTheLocalesWay() {
        LocaleFormat.date(date, DateDisplay.Skeleton("yMMM"), "en-US") shouldBe "Dec 2026"
        LocaleFormat.date(date, DateDisplay.Skeleton("yMMM"), "id-ID") shouldBe "Des 2026"
        LocaleFormat.date(date, DateDisplay.Skeleton("yMMM"), "ja-JP") shouldBe "2026年12月"
        LocaleFormat.date(date, DateDisplay.Skeleton("MMMEd"), "en-US") shouldBe "Thu, Dec 3"
    }

    @Test
    fun aSkeletonWithTime_followsTheClock_inEveryLocale() {
        TEST_LOCALES.forEach { locale ->
            withClue(locale) {
                dateTime(HourCycle.H24, locale) shouldContain Regex("14.05")
                // Not 12:05. "\\b" finds no edge in "午後2:05".
                dateTime(HourCycle.H12, locale) shouldContain Regex("(^|\\D)2.05")
            }
        }
    }

    @Test
    fun relativeTimes_areTheSameOnBothPlatforms() {
        relative(Duration.ZERO) shouldBe "now"
        relative((-5).minutes) shouldBe "5 minutes ago"
        relative(3.hours) shouldBe "in 3 hours"
        relative((-1).days) shouldBe "yesterday"
        relative(1.days) shouldBe "tomorrow"
        relative((-1).days, "id-ID") shouldBe "kemarin"
        // A name for the day before yesterday exists in German; both platforms count instead.
        relative((-2).days, "de-DE") shouldBe "vor 2 Tagen"
    }

    @Test
    fun pastAndFuture_differ_inEveryLocale() {
        TEST_LOCALES.forEach { locale ->
            withClue(locale) { relative((-5).minutes, locale) shouldNotBe relative(5.minutes, locale) }
        }
    }

    @Test
    fun aRange_leavesOutWhatBothDatesShare() {
        range(date, LocalDate(2026, 12, 5)) shouldBe "Dec 3 - 5, 2026"
        range(date, LocalDate(2027, 1, 5)) shouldBe "Dec 3, 2026 - Jan 5, 2027"
        range(date, date) shouldBe "Dec 3, 2026"
    }

    private fun dateTime(hourCycle: HourCycle, localeTag: String) = LocaleFormat.dateTime(now, hourCycle, DateDisplay.Skeleton("yMMMd"), TimeZone.UTC, localeTag)

    private fun relative(distance: Duration, localeTag: String = "en-US") = LocaleFormat.relative(now + distance, now, timeZone = TimeZone.UTC, localeTag = localeTag)

    // CLDR versions differ in the kind of dash and space around it.
    private fun range(start: LocalDate, end: LocalDate) = LocaleFormat.range(start, end, localeTag = "en-US").replace(Regex("[\\s\u2009\u00A0\u202F]"), " ").replace('\u2013', '-')
}