package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.text.KeyboardActions

/**
 * The keyboard's action key. With no handler the platform default applies (Next moves focus, Done closes the keyboard);
 * a handler replaces it (Done on a form's last field submits).
 */
internal fun imeKeyboardActions(onImeAction: (() -> Unit)?): KeyboardActions = if (onImeAction == null) KeyboardActions.Default else KeyboardActions(onAny = { onImeAction() })