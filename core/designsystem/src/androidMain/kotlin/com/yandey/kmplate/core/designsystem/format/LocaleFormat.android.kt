package com.yandey.kmplate.core.designsystem.format

import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** The current locale as a BCP 47 tag, e.g. "en-US". */
actual fun currentLocaleTag(): String = Locale.getDefault().toLanguageTag()

internal actual fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String = NumberFormat.getNumberInstance(Locale.forLanguageTag(localeTag)).apply {
    minimumFractionDigits = fractionDigits
    maximumFractionDigits = fractionDigits
    roundingMode = RoundingMode.HALF_UP
}.format(value)

internal actual fun platformNumber(value: Number, localeTag: String): String = NumberFormat.getNumberInstance(Locale.forLanguageTag(localeTag)).apply {
    maximumFractionDigits = MAX_FRACTION_DIGITS
}.format(value)