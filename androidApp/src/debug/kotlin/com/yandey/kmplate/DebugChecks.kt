package com.yandey.kmplate

import android.os.StrictMode
import com.yandey.kmplate.core.common.memory.LeakWatch
import leakcanary.AppWatcher

/**
 * Debug builds: StrictMode logs (tag `StrictMode`) disk or network access on the main thread and leaked closeables,
 * SQLite cursors, registrations and activities. Logged, not fatal, so a third-party library can't make the app unusable;
 * a new StrictMode line in Logcat is a bug to fix. LeakCanary starts by itself and watches activities; [LeakWatch] adds the
 * screens' ViewModels and web views (ADR 0036). A leak shows as a notification, and in the "Leaks" app. Release builds have an empty `enableDebugChecks`.
 */
internal fun enableDebugChecks() {
    StrictMode.setThreadPolicy(
        StrictMode.ThreadPolicy.Builder()
            .detectDiskReads()
            .detectDiskWrites()
            .detectNetwork()
            .detectCustomSlowCalls()
            .penaltyLog()
            .build(),
    )
    StrictMode.setVmPolicy(
        StrictMode.VmPolicy.Builder()
            .detectLeakedClosableObjects()
            .detectLeakedSqlLiteObjects()
            .detectLeakedRegistrationObjects()
            .detectActivityLeaks()
            .penaltyLog()
            .build(),
    )
    LeakWatch.sendTo { AppWatcher.objectWatcher.expectWeaklyReachable(it, "${it::class.java.name} should be released") }
}