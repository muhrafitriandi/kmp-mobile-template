package com.yandey.kmplate.core.designsystem.format

import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfUp
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.localeIdentifier
import platform.Foundation.preferredLanguages

/** The current locale as a BCP 47 tag, e.g. "en-US": the language the app is shown in, with the phone's region. */
actual fun currentLocaleTag(): String {
    val phone = NSLocale.currentLocale
    val language = shownLanguage() ?: phone.languageCode
    // The phone's locale also holds the user's own choices (calendar, numbers), but keeps the language the app started in.
    if (phone.languageCode == language) return phone.localeIdentifier.replace('_', '-')
    return listOfNotNull(language, phone.countryCode).joinToString("-")
}

/**
 * The first preferred language, which changes while the app runs (ADR 0039), or the app's default when it doesn't ship that
 * one (`Info.plist` `CFBundleLocalizations`; a test has none and takes the language as it is).
 */
private fun shownLanguage(): String? {
    val preferred = NSLocale.preferredLanguages.take(1)
    val shipped = NSBundle.mainBundle.localizations
    val shown = if (shipped.isEmpty()) preferred else NSBundle.preferredLocalizationsFromArray(shipped, forPreferences = preferred)
    return (shown.firstOrNull() as? String)?.substringBefore('-')
}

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