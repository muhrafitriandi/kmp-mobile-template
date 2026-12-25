package com.yandey.kmplate.core.common.memory

import kotlin.concurrent.Volatile

/**
 * Told about every object that nothing should hold any more: a screen's ViewModel when the screen is gone, a web view when
 * it is removed (ADR 0036). Debug builds hand them to LeakCanary, the leak tests keep a weak reference to each; a release
 * build connects nothing, and a call does nothing. Process-wide, like `UnexpectedFailures`: the objects that end their own
 * life have nothing injected for it.
 */
object LeakWatch {
    @Volatile
    private var watcher: ((Any) -> Unit)? = null

    /** Hands every later object to [watcher], which must not hold it; null disconnects. */
    fun sendTo(watcher: ((Any) -> Unit)?) {
        this.watcher = watcher
    }

    /** [target] has done its work and should be freed now. Whatever still holds it is a leak. */
    fun expectReleased(target: Any) {
        watcher?.invoke(target)
    }
}