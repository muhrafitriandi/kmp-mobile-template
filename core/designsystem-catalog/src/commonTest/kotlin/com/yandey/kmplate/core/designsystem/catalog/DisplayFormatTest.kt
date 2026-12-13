package com.yandey.kmplate.core.designsystem.catalog

import androidx.compose.ui.graphics.Color
import com.yandey.kmplate.core.designsystem.money.Currency
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The text the catalog components show for their numbers: stat values and deltas, file sizes, countdown parts, receipt totals, usage shares. */
class DisplayFormatTest {
    @Test
    fun statValues_formatPerStatFormat_withIntegerMath() {
        formatStatValue(4_820_000_000, StatFormat.Number, Currency.USD) shouldBe "4,820,000,000"
        formatStatValue(-1_200, StatFormat.Number, Currency.USD) shouldBe "-1,200"
        formatStatValue(482_000, StatFormat.Money, Currency.USD) shouldBe "$4,820.00"
        formatStatValue(124, StatFormat.Percent, Currency.USD) shouldBe "12.4%"
        formatStatValue(5, StatFormat.Percent, Currency.USD) shouldBe "0.5%"
        formatStatValue(Long.MIN_VALUE, StatFormat.Number, Currency.USD) shouldStartWith "-9,223"
    }

    @Test
    fun deltas_roundToOneDecimal_withTheirSign() {
        formatDelta(12.4f) shouldBe "+12.4%"
        formatDelta(-3f) shouldBe "-3.0%"
        formatDelta(0f) shouldBe "0.0%"
        // Rounds to zero: no sign, so the chip reads as "no change".
        formatDelta(0.04f) shouldBe "0.0%"
        formatDelta(-0.04f) shouldBe "0.0%"
    }

    @Test
    fun deltas_thatAreNotNumbers_orHuge_neverCrash() {
        formatDelta(Float.NaN) shouldBe "0.0%"
        formatDelta(Float.POSITIVE_INFINITY) shouldStartWith "+"
        formatDelta(Float.NEGATIVE_INFINITY) shouldStartWith "-"
    }

    @Test
    fun fileSizes_useBinaryUnits_withOneDecimalBelowTen() {
        formatFileSize(0) shouldBe "0 B"
        formatFileSize(1_023) shouldBe "1023 B"
        formatFileSize(1_024) shouldBe "1.0 KB"
        formatFileSize(1_240_000) shouldBe "1.2 MB"
        formatFileSize(18_400_000) shouldBe "18 MB"
        formatFileSize(-5) shouldBe "0 B"
        formatFileSize(Long.MAX_VALUE) shouldBe "8589934592 GB"
    }

    @Test
    fun countdownParts_foldLeftOutUnits_intoTheLargestShown() {
        val remaining = 93_784.seconds // 1 d 2 h 3 min 4 s
        countdownParts(remaining, CountdownUnits.DaysHoursMinutesSeconds).map { it.second } shouldContainExactly listOf(1L, 2L, 3L, 4L)
        countdownParts(remaining, CountdownUnits.HoursMinutesSeconds).map { it.second } shouldContainExactly listOf(26L, 3L, 4L)
        countdownParts(remaining, CountdownUnits.MinutesSeconds).map { it.second } shouldContainExactly listOf(1_563L, 4L)
    }

    @Test
    fun countdownParts_ofPastOrEndlessTime_stayValid() {
        countdownParts((-5).seconds, CountdownUnits.MinutesSeconds).map { it.second } shouldContainExactly listOf(0L, 0L)
        countdownParts(Duration.INFINITE, CountdownUnits.MinutesSeconds).first().second shouldBe Long.MAX_VALUE / 60
    }

    @Test
    fun receiptTotal_subtractsTheDiscount_andAddsWhatIsShown() {
        receiptTotal(10_000, ReceiptExtras(discount = 1_000, serviceFee = 250, tax = 990)) shouldBe 10_240
        receiptTotal(10_000, ReceiptExtras(null, null, null)) shouldBe 10_000
    }

    @Test
    fun usageShares_clampBadInput_andScaleDownPastTheWhole() {
        val color = Color.Red
        segmentFractions(listOf(UsageSegment("A", 0.38f, color), UsageSegment("B", 0.22f, color))) shouldContainExactly listOf(0.38f, 0.22f)
        segmentFractions(listOf(UsageSegment("A", 1f, color), UsageSegment("B", 1f, color))) shouldContainExactly listOf(0.5f, 0.5f)
        segmentFractions(listOf(UsageSegment("A", -1f, color), UsageSegment("B", Float.NaN, color))) shouldContainExactly listOf(0f, 0f)
        segmentFractions(emptyList()).shouldBeEmpty()
        percentLabel(0.375f) shouldBe "38%"
    }
}