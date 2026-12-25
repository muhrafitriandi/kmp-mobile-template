package com.yandey.kmplate.core.testing.memory

/** A platform weak reference. */
internal expect class WeakRef(target: Any) {
    val isReleased: Boolean
}

internal expect fun collectGarbage()