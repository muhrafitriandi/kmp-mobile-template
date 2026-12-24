package com.yandey.kmplate.integrity

import android.app.Activity
import android.os.Build

/**
 * Hides other apps' windows while this activity is on screen, so none can cover a button to steal a tap or draw a false
 * login. From Android 12. Before it, only a sensitive screen refuses covered taps: refusing them everywhere would lock
 * out users of screen dimmers.
 */
fun Activity.hideOverlays() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) window.setHideOverlayWindows(true)
}