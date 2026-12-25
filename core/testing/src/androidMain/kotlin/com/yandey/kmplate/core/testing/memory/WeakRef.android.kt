package com.yandey.kmplate.core.testing.memory

import java.lang.ref.WeakReference

internal actual class WeakRef actual constructor(target: Any) {
    private val reference = WeakReference(target)

    actual val isReleased: Boolean get() = reference.get() == null
}

/** `Runtime.gc()`: on Android `System.gc()` may do nothing. */
@Suppress("ExplicitGarbageCollectionCall") // What the leak tests are about: only garbage that was collected shows what is still held.
internal actual fun collectGarbage() {
    Runtime.getRuntime().gc()
    // References are cleared on another thread.
    Thread.sleep(REFERENCE_QUEUE_MILLIS)
}

private const val REFERENCE_QUEUE_MILLIS = 50L