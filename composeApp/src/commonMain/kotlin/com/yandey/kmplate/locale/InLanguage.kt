package com.yandey.kmplate.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.yandey.kmplate.core.common.locale.AppLanguage

/**
 * Only [InLanguage] sets it and nothing reads it: a static local that changes draws everything below it again, and with it
 * every text and date in the new language.
 */
private val LocalLanguage = staticCompositionLocalOf<String?> { null }

/**
 * Draws [content] again when the language changes, with its state: the back stack, scroll positions and input stay.
 * [selected] is the user's choice, null while the app follows the phone.
 */
@Composable
internal fun InLanguage(selected: AppLanguage?, content: @Composable () -> Unit) = CompositionLocalProvider(LocalLanguage provides shownLanguage(selected), content = content)

/** What tells that the screen's language changed: another value once texts and dates are written in the new one. */
@Composable
internal expect fun shownLanguage(selected: AppLanguage?): String?