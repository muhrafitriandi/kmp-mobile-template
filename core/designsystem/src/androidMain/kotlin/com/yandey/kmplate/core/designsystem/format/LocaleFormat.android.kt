package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

/** The current locale as a BCP 47 tag, e.g. "en-US". */
actual fun currentLocaleTag(): String = Locale.getDefault().toLanguageTag()

internal actual fun platformMediumDate(date: LocalDate, localeTag: String): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(Locale.forLanguageTag(localeTag))
    .format(date.toJavaLocalDate())

internal actual fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String = NumberFormat.getNumberInstance(Locale.forLanguageTag(localeTag)).apply {
    minimumFractionDigits = fractionDigits
    maximumFractionDigits = fractionDigits
    roundingMode = RoundingMode.HALF_UP
}.format(value)
internal actual fun platformTime(
    time: LocalTime,
    hourCycle: HourCycle,
    localeTag: String,
): String {
    // The locale's medium time pattern ("h:mm:ss a", "HH.mm.ss"), with its hours changed to the user's cycle.
    val locale = Locale.forLanguageTag(localeTag)
    val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(null, FormatStyle.MEDIUM, IsoChronology.INSTANCE, locale)
    return DateTimeFormatter.ofPattern(pattern.withHourCycle(hourCycle), locale).format(time.toJavaLocalTime())
}