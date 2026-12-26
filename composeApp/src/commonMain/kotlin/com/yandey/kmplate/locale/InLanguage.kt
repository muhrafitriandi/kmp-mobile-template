package com.yandey.kmplate.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Only [InLanguage] sets it and nothing reads it: a static local that changes draws everything below it again, and with it
 * every text and date in the new language.
 */
private val LocalLanguage = staticCompositionLocalOf<String?> { null }

/**
 * Draws [content] again when [language] changes, with its state: the back stack, scroll positions and input stay. Android
 * starts the activity again for a new language, iOS tells nobody.
 */
@Composable
internal fun InLanguage(language: String?, content: @Composable () -> Unit) = CompositionLocalProvider(LocalLanguage provides language, content = content)