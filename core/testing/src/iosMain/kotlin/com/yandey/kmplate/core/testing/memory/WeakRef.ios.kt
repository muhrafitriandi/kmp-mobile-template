package com.yandey.kmplate.core.testing.memory

import platform.Foundation.NSDate
import platform.Foundation.NSRunLoop
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi

@OptIn(ExperimentalNativeApi::class)
internal actual class WeakRef actual constructor(target: Any) {
    private val reference = WeakReference(target)

    actual val isReleased: Boolean get() = reference.get() == null
}

/** Twice, with a turn of the main loop between: an Objective-C object is let go there, after Kotlin's own side is collected. */
@OptIn(NativeRuntimeApi::class)
internal actual fun collectGarbage() {
    GC.collect()
    NSRunLoop.mainRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(MAIN_LOOP_SECONDS))
    GC.collect()
}

private const val MAIN_LOOP_SECONDS = 0.05