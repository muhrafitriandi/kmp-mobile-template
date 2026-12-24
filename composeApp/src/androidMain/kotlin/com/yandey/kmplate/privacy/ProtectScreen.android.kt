package com.yandey.kmplate.privacy

import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberProtectedWindow(): ProtectedWindow? {
    val window = LocalActivity.current?.window
    return remember(window) { window?.let(::SecureWindow) }
}

/**
 * `FLAG_SECURE` leaves the window out of screenshots, recordings and the app switcher; dialogs and sheets above it inherit
 * it. Taps that arrive through another app's window are dropped, for Android versions `hideOverlays` can't help.
 */
private class SecureWindow(private val window: Window) : ProtectedWindow {
    override fun protect() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.decorView.filterTouchesWhenObscured = true
    }

    override fun unprotect() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.decorView.filterTouchesWhenObscured = false
    }
}