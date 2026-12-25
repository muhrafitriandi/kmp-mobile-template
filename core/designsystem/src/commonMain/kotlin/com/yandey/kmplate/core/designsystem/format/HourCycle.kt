package com.yandey.kmplate.core.designsystem.format

import androidx.compose.runtime.Composable

/** How a clock shows hours: 1–12 with AM/PM, or 0–23. The user picks it in the device settings. */
enum class HourCycle { H12, H24 }

/**
 * The device's 12- or 24-hour setting, for [LocaleFormat.time]. Read where the time is drawn: Android only gives it
 * through a `Context`, so a UI model carries the `LocalTime` and the composable formats it.
 */
@Composable
expect fun deviceHourCycle(): HourCycle

/**
 * Changes a localized time pattern to [hourCycle]: the hour letters become `HH` or `h`, and the day period (`a`) is
 * dropped for 24 hours or added for 12 when the locale's pattern has none. The day periods `b` and `B` ("in the
 * afternoon") become `a`: java.time before Android 14 refuses them. Text in quotes is left as it is.
 */
internal fun String.withHourCycle(hourCycle: HourCycle): String {
    val runs = patternRuns()
    val dayPeriod = runs.firstOrNull { it.isDayPeriod }
    val result = StringBuilder()
    runs.filter { !it.isDayPeriod || it === dayPeriod }.forEach { result.appendRun(it, hourCycle) }
    if (hourCycle == HourCycle.H12 && dayPeriod == null) result.append(" a")
    return result.toString().trim()
}

/** A run of one pattern letter ("HH", "mm", ":"), or quoted text with its quotes. */
private class PatternRun(
    val text: String,
    val quoted: Boolean,
) {
    val letter: Char get() = text.first()
    val isDayPeriod: Boolean get() = !quoted && letter in DAY_PERIOD_LETTERS
}

private fun StringBuilder.appendRun(run: PatternRun, hourCycle: HourCycle) {
    when {
        run.quoted -> append(run.text)
        run.letter in HOUR_LETTERS -> append(if (hourCycle == HourCycle.H24) "HH" else "h")
        run.isDayPeriod -> if (hourCycle == HourCycle.H24) trimEndWhitespace() else append('a')
        else -> append(run.text)
    }
}

private fun String.patternRuns(): List<PatternRun> {
    val runs = mutableListOf<PatternRun>()
    var index = 0
    while (index < length) {
        val quoted = this[index] == QUOTE
        val end = if (quoted) quotedEnd(index) else runEnd(index)
        runs += PatternRun(substring(index, end), quoted)
        index = end
    }
    return runs
}

// `'o''clock'` and `''` stay one run: the next quote ends it, an unclosed one runs to the end.
private fun String.quotedEnd(start: Int): Int = indexOf(QUOTE, start + 1).let { if (it < 0) length else it + 1 }

private fun String.runEnd(start: Int): Int {
    var end = start + 1
    while (end < length && this[end] == this[start]) end++
    return end
}

private fun StringBuilder.trimEndWhitespace() {
    while (isNotEmpty() && last().isWhitespace()) deleteAt(lastIndex)
}

private const val QUOTE = '\''
private val HOUR_LETTERS = setOf('h', 'H', 'k', 'K')
private val DAY_PERIOD_LETTERS = setOf('a', 'b', 'B')