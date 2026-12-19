package com.yandey.kmplate.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.uikit.LocalUIViewController
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import platform.UIKit.UIUserInterfaceStyle

/**
 * The window that shows the app takes the app's light or dark, which the status bar (and the keyboard) follow. Following
 * the system leaves the style unset, so `isSystemInDarkTheme()` still reads the system's. The window comes from the
 * view controller hosting Compose, not `UIApplication.sharedApplication`, which a test binary doesn't have.
 */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    val viewController = LocalUIViewController.current
    LaunchedEffect(viewController, themeMode) {
        viewController.viewIfLoaded?.window?.overrideUserInterfaceStyle = themeMode.toUserInterfaceStyle()
    }
}

internal fun ThemeMode.toUserInterfaceStyle(): UIUserInterfaceStyle = when (this) {
    ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
    ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
}