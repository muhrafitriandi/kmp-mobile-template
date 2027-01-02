package com.yandey.kmplate

import android.content.Context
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
internal fun crashlyticsReporter(context: Context): CrashReporter? = if (FirebaseApp.getApps(context).isEmpty()) null else CrashlyticsReporter(FirebaseCrashlytics.getInstance())