package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The current locale as a BCP 47 tag, e.g. "en-US". */
public actual fun currentLocaleTag(): String = Locale.getDefault().toLanguageTag()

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