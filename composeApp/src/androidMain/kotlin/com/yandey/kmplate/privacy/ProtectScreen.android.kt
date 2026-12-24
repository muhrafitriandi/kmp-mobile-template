package com.yandey.kmplate.privacy

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * `FLAG_SECURE` leaves the window out of screenshots, recordings and the app switcher; dialogs and sheets above it inherit
 * it. Taps that arrive through another app's window are dropped, for Android versions `hideOverlays` can't help.
 */
@Composable
internal actual fun ProtectScreen(enabled: Boolean) {
    val window = LocalActivity.current?.window ?: return
    if (!enabled) return
    DisposableEffect(window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.decorView.filterTouchesWhenObscured = true
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            window.decorView.filterTouchesWhenObscured = false
        }
    }
}