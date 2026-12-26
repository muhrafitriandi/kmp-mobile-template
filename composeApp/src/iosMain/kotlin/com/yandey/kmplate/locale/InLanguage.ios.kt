package com.yandey.kmplate.locale

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.common.locale.AppLanguage

/** iOS tells nobody that the language changed, and closes the app when the phone's language does, so the choice itself is the sign. */
@Composable
internal actual fun shownLanguage(selected: AppLanguage?): String? = selected?.code