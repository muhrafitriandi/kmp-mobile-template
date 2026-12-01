package com.yandey.kmplate

import android.app.Application
import com.yandey.kmplate.di.initKoin
import org.koin.android.ext.koin.androidContext

/** Starts Koin once per process, before any Activity exists. */
class KmplateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@KmplateApplication) }
    }
}