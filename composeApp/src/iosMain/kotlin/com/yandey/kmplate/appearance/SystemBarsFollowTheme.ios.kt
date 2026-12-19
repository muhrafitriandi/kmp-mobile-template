package com.yandey.kmplate.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

/**
 * The view controller `MainViewController` shows the app in. Null anywhere else (UI tests host Compose without one,
 * and `UIApplication.sharedApplication` doesn't exist in a test binary), so only the app's own window is styled.
 */
internal val LocalHostViewController = staticCompositionLocalOf<UIViewController?> { null }

/**
 * The window that shows the app takes the app's light or dark, which the status bar (and the keyboard) follow. Following
 * the system leaves the style unset, so `isSystemInDarkTheme()` still reads the system's.
 */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    val host = LocalHostViewController.current ?: return
    LaunchedEffect(host, themeMode) {
        host.viewIfLoaded?.window?.overrideUserInterfaceStyle = themeMode.toUserInterfaceStyle()
    }
}

internal fun ThemeMode.toUserInterfaceStyle(): UIUserInterfaceStyle = when (this) {
    ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
    ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
}