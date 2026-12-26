package com.yandey.kmplate.core.testing.platform

import com.yandey.kmplate.core.platform.language.LanguageSetting
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the choice in memory; the device's language stays as it is. */
class FakeLanguageSetting(selected: String? = null) : LanguageSetting {
    override val selected = MutableStateFlow(selected)

    override fun select(code: String?) {
        selected.value = code
    }
}