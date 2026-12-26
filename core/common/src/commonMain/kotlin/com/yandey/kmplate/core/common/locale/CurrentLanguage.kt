package com.yandey.kmplate.core.common.locale

import kotlinx.coroutines.flow.StateFlow

/**
 * The language the app shows now, for logic that differs per language: inject it into a use case, a repository or a
 * ViewModel (ADR 0039). Never for a text, a date or a number: `stringResource`, `LocaleFormat` and `MoneyFormat` follow the
 * language by themselves. Tests use `FakeCurrentLanguage` (`core:testing`).
 */
interface CurrentLanguage {
    /**
     * The user's choice, or the phone's language while the app follows it ([AppLanguage.DEFAULT] when the app doesn't ship
     * that one). Read `value` for one decision; collect it where the result must change with the language.
     */
    val language: StateFlow<AppLanguage>
}