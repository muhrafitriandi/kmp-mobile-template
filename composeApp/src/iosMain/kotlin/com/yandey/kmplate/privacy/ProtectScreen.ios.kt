package com.yandey.kmplate.privacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.yandey.kmplate.appearance.LocalHostViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNotificationName
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.systemBackgroundColor
import platform.darwin.NSObjectProtocol

/** iOS pictures the app for its switcher just after it stops being active, so the window is covered from then until it is active again. */
@Composable
internal actual fun ProtectScreen(enabled: Boolean) {
    val host = LocalHostViewController.current ?: return
    if (!enabled) return
    DisposableEffect(host) {
        val cover = ScreenCover()
        val observers = listOf(
            observe(UIApplicationWillResignActiveNotification) { host.viewIfLoaded?.window?.let(cover::putOn) },
            observe(UIApplicationDidBecomeActiveNotification) { cover.remove() },
        )
        onDispose {
            observers.forEach(NSNotificationCenter.defaultCenter::removeObserver)
            cover.remove()
        }
    }
}

private fun observe(name: NSNotificationName, onPosted: () -> Unit): NSObjectProtocol =
    NSNotificationCenter.defaultCenter.addObserverForName(name, `object` = null, queue = null) { onPosted() }

/** An opaque view over everything in a window. */
internal class ScreenCover {
    private var view: UIView? = null

    @OptIn(ExperimentalForeignApi::class)
    fun putOn(window: UIView) {
        if (view != null) return
        view = UIView(frame = window.bounds).also {
            it.backgroundColor = UIColor.systemBackgroundColor
            it.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            window.addSubview(it)
        }
    }

    fun remove() {
        view?.removeFromSuperview()
        view = null
    }
}