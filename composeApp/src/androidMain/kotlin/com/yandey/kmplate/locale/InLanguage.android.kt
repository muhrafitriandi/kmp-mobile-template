package com.yandey.kmplate.locale

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.yandey.kmplate.core.common.locale.AppLanguage

/** The activity's own languages: they change a moment after the choice, and also when the phone's language does. */
@Composable
internal actual fun shownLanguage(selected: AppLanguage?): String? = LocalConfiguration.current.locales.toLanguageTags()