package com.yandey.kmplate.core.testing.validation

import kotlinx.datetime.LocalDate

/**
 * Inputs that break naive rules, grouped by angle (kmp-unit-testing "how would I break this?"). Run a field's rule against the
 * groups that apply to it; each value has a reason it is here.
 */
object AdversarialInputs {
    /** Text a user sees as empty: whitespace of several kinds, and characters that draw nothing. */
    val blank: List<String> = listOf(
        "",
        " ",
        "\t\n\r",
        "\u00A0", // no-break space
        "\u3000", // ideographic space
        "\u200B", // zero-width space: not whitespace to isBlank()
        "\u200E\u200F", // direction marks
        "\uFEFF", // byte order mark
    )

    /** Characters that are two UTF-16 chars or several code points: a length rule that counts chars miscounts them. */
    val emoji: List<String> = listOf(
        "😀", // a surrogate pair
        "👍🏽", // emoji + skin-tone modifier: two code points
        "🇮🇩", // a flag: two regional indicators
        "👨\u200D👩\u200D👧", // a ZWJ family: five code points
    )

    /** Right-to-left scripts and mixed direction. */
    val rightToLeft: List<String> = listOf("مرحبا", "שלום", "abc \u202Eفيديو\u202C") // the last carries a direction override

    /** Whole numbers just past what an `Int` holds, and digits from other scripts that `toIntOrNull` may not expect. */
    val numbersThatOverflowOrLookLikeNumbers: List<String> = listOf(
        "2147483648",
        "-2147483649",
        "99999999999999999999",
        "١٨", // Arabic-Indic digits
        "１８", // full-width digits
        "1e3",
        "0x12",
        "NaN",
        "Infinity",
    )

    /** Dates at a leap-day edge: the day itself, the day after it in a non-leap year, and an impossible 29 February. */
    val leapDays: List<LocalDate> = listOf(LocalDate(2008, 2, 29), LocalDate(2024, 2, 29), LocalDate(2026, 3, 1))

    /** ISO text for a 29 February that doesn't exist (2026 isn't a leap year) and one that does. */
    const val IMPOSSIBLE_LEAP_DAY = "2026-02-29"
    const val REAL_LEAP_DAY = "2024-02-29"
}