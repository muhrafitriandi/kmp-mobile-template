package com.yandey.kmplate

import android.app.Application
import com.yandey.kmplate.di.NetworkInspectionModule
import com.yandey.kmplate.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.plugin.module.dsl.module

/** Starts Koin once per process, before any Activity exists. Adds the Android-shell bindings (ADR 0006) per build type. */
class KmplateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // First, so StrictMode also sees what start-up does on the main thread.
        enableDebugChecks()
        initKoin {
            androidContext(this@KmplateApplication)
            module<NetworkInspectionModule>()
        }
    }
}