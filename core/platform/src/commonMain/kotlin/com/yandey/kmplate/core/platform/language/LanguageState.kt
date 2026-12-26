package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.common.locale.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The two flows of a [LanguageSetting]: the choice, and the language it gives on a phone set to [phoneTags]. */
internal class LanguageState(
    selected: AppLanguage?,
    private val phoneTags: () -> List<String>,
) {
    private val _selected = MutableStateFlow(selected)
    val selected: StateFlow<AppLanguage?> = _selected.asStateFlow()

    private val _language = MutableStateFlow(shownFor(selected))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    /** Call it for a new choice, and with the same one when the phone's language changed. */
    fun update(selected: AppLanguage?) {
        _selected.value = selected
        _language.value = shownFor(selected)
    }

    private fun shownFor(selected: AppLanguage?): AppLanguage = selected ?: phoneTags().firstOrNull()?.let(AppLanguage::of) ?: AppLanguage.DEFAULT
}