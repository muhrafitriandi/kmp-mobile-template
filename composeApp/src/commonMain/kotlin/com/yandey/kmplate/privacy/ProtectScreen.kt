package com.yandey.kmplate.privacy

import androidx.compose.runtime.Composable

/** While [enabled], keeps what is on screen away from other apps and other eyes (`SensitiveRoute`). The shell calls it once. */
@Composable
internal expect fun ProtectScreen(enabled: Boolean)