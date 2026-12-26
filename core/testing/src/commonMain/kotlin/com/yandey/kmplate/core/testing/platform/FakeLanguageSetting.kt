package com.yandey.kmplate.core.testing.platform

import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.testing.locale.FakeCurrentLanguage
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the choice in memory, on a phone in the default language; the device's own language stays as it is. */
class FakeLanguageSetting(selected: AppLanguage? = null) : LanguageSetting {
    private val current = FakeCurrentLanguage(selected ?: AppLanguage.DEFAULT)
    override val selected = MutableStateFlow(selected)
    override val language = current.language

    override fun select(language: AppLanguage?) {
        selected.value = language
        current.language.value = language ?: AppLanguage.DEFAULT
    }
}