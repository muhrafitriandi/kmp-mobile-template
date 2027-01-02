package com.yandey.kmplate

import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yandey.kmplate.core.common.report.CrashReporter

/** Sends reports to Firebase Crashlytics, which catches uncaught exceptions itself. */
internal class CrashlyticsReporter(private val crashlytics: FirebaseCrashlytics) : CrashReporter {
    override fun recordException(throwable: Throwable) = crashlytics.recordException(throwable)

    override fun log(message: String) = crashlytics.log(message)

    override fun setUserId(userId: String?) = crashlytics.setUserId(userId.orEmpty())
}

/** Null when this environment has no `google-services.json`: then Firebase didn't start. */
internal fun crashlyticsReporter(context: Context): CrashReporter? {
    if (FirebaseApp.getApps(context).isEmpty()) return null
    val crashlytics = FirebaseCrashlytics.getInstance()
    // Debug and release builds of an environment are one app in the console.
    val isDebug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    crashlytics.setCustomKey("build_type", if (isDebug) "debug" else "release")
    return CrashlyticsReporter(crashlytics)
}