package com.yandey.kmplate.privacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The app's window, which can keep what it shows away from other apps and other eyes. */
internal interface ProtectedWindow {
    fun protect()

    fun unprotect()
}

/** Null where there is no app window, like a preview. */
@Composable
internal expect fun rememberProtectedWindow(): ProtectedWindow?

/**
 * Protects the [window] while at least one sensitive screen is drawn. It counts them, because two can be on screen at
 * once: during a transition between them, or side by side.
 */
internal class ScreenProtection(
    private val window: ProtectedWindow?,
    private val scope: CoroutineScope,
) {
    private var screens = 0

    fun onShown() {
        if (screens++ == 0) window?.protect()
    }

    /** The system may still show the last frame with the screen in it, so the window stays protected for two more. */
    fun onGone() {
        scope.launch {
            repeat(2) { withFrameNanos {} }
            if (--screens == 0) window?.unprotect()
        }
    }
}

@Composable
internal fun rememberScreenProtection(): ScreenProtection {
    val window = rememberProtectedWindow()
    val scope = rememberCoroutineScope()
    DisposableEffect(window) { onDispose { window?.unprotect() } }
    return remember(window, scope) { ScreenProtection(window, scope) }
}

/** Next to a sensitive screen's content: [protection] holds for as long as that is drawn, transitions included. */
@Composable
internal fun ProtectScreen(protection: ScreenProtection) {
    DisposableEffect(protection) {
        protection.onShown()
        onDispose(protection::onGone)
    }
}