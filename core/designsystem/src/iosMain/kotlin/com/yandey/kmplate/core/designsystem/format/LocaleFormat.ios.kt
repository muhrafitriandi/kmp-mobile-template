package com.yandey.kmplate.core.designsystem.format

import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfUp
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier

// NSLocale.currentLocale takes its language from the app's localizations (Info.plist CFBundleLocalizations).
/** The current locale as a BCP 47 tag, e.g. "en-US". */
actual fun currentLocaleTag(): String = NSLocale.currentLocale.localeIdentifier.replace('_', '-')

internal actual fun platformDecimal(
    value: Double,
    fractionDigits: Int,
    localeTag: String,
): String {
    val formatter = NSNumberFormatter().apply {
        numberStyle = NSNumberFormatterDecimalStyle
        locale = nsLocale(localeTag)
        minimumFractionDigits = fractionDigits.toULong()
        maximumFractionDigits = fractionDigits.toULong()
        roundingMode = NSNumberFormatterRoundHalfUp
    }
    return checkNotNull(formatter.stringFromNumber(NSNumber(double = value))) { "Could not format $value" }
}

internal actual fun platformNumber(value: Number, localeTag: String): String {
    val formatter = NSNumberFormatter().apply {
        numberStyle = NSNumberFormatterDecimalStyle
        locale = nsLocale(localeTag)
        maximumFractionDigits = MAX_FRACTION_DIGITS.toULong()
    }
    // A whole number as such: a Double can't hold every Long.
    val number = if (value is Double) NSNumber(double = value) else NSNumber(longLong = value.toLong())
    return checkNotNull(formatter.stringFromNumber(number)) { "Could not format $value" }
}

internal fun nsLocale(localeTag: String) = NSLocale(localeIdentifier = localeTag.replace('-', '_'))