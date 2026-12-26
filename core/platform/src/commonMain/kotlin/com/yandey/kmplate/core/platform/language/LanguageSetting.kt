package com.yandey.kmplate.core.platform.language

import kotlinx.coroutines.flow.StateFlow

/**
 * The language the user picked for this app, apart from the phone's (ADR 0039). A choice changes the app's texts, dates,
 * numbers and `Accept-Language` at once and survives a restart. Where the system keeps a language per app (Android 13, iOS)
 * this is that one, so the app and the system's settings always agree. Call it from the main thread. Tests use
 * `FakeLanguageSetting` (`core:testing`).
 */
interface LanguageSetting {
    /** A code of `AppLanguages.supported`, or null while the app follows the phone. */
    val selected: StateFlow<String?>

    /** Shows the app in [code], one of `AppLanguages.supported`, or in the phone's language for null. */
    fun select(code: String?)
}