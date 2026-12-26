package com.yandey.kmplate.core.platform.language

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.LocaleList

/** [Application.ActivityLifecycleCallbacks] that do nothing until one is overridden. */
internal abstract class ActivityCallbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

/** The languages as BCP 47 tags, the first choice first. */
internal fun LocaleList.tags(): List<String> = List(size()) { get(it).toLanguageTag() }