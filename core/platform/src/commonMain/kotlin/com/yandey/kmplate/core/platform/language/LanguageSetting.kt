package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.locale.CurrentLanguage
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single

/**
 * The language the user picked for this app, apart from the phone's (ADR 0039). A choice changes the app's texts, dates,
 * numbers and `Accept-Language` at once and survives a restart. Where the system keeps a language per app (Android 13, iOS)
 * this is that one, so the app and the system's settings always agree. Call it from the main thread. Only a screen that
 * lets the user choose needs it; everything else asks [CurrentLanguage]. Tests use `FakeLanguageSetting` (`core:testing`).
 */
interface LanguageSetting : CurrentLanguage {
    /** The user's choice, or null while the app follows the phone. */
    val selected: StateFlow<AppLanguage?>

    /** Shows the app in [language], or in the phone's language for null. */
    fun select(language: AppLanguage?)
}

/** The setting as every layer sees it: the language alone. */
@Single
internal class CurrentLanguageImpl(setting: LanguageSetting) : CurrentLanguage by setting