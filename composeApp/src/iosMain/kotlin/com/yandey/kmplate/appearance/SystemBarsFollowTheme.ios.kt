package com.yandey.kmplate.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * The app's windows take the app's light or dark, which the status bar (and the keyboard) follow. Following the system
 * leaves the style unset, so `isSystemInDarkTheme()` still reads the system's.
 */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    LaunchedEffect(themeMode) {
        val style = themeMode.toUserInterfaceStyle()
        UIApplication.sharedApplication.connectedScenes.forEach { scene ->
            (scene as? UIWindowScene)?.windows?.forEach { window -> (window as? UIWindow)?.overrideUserInterfaceStyle = style }
        }
    }
}

internal fun ThemeMode.toUserInterfaceStyle(): UIUserInterfaceStyle = when (this) {
    ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
    ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
}