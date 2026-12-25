package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable

internal actual val solidNavigationBar: WindowInsets
    @Composable get() = WindowInsets(0)

@Composable
internal actual fun SheetColoredNavigationBar() = Unit