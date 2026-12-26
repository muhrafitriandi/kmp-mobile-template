package com.yandey.kmplate.locale

import androidx.compose.runtime.Composable

/** iOS tells nobody that the language changed, and closes the app when the phone's language does, so the choice itself is the sign. */
@Composable
internal actual fun shownLanguage(selected: String?): String? = selected