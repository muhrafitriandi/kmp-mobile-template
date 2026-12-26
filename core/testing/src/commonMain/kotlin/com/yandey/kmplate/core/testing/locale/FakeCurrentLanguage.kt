package com.yandey.kmplate.core.testing.locale

import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.locale.CurrentLanguage
import kotlinx.coroutines.flow.MutableStateFlow

/** A language of the test's choice; set [language] to change it while the code under test runs. */
class FakeCurrentLanguage(language: AppLanguage = AppLanguage.DEFAULT) : CurrentLanguage {
    override val language = MutableStateFlow(language)
}