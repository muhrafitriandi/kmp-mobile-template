package com.yandey.kmplate.di

import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.testEnvironment
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.GlobalContext
import org.koin.dsl.KoinAppDeclaration

/** The real graph on a device, started the way `KmplateApplication` starts it: with the app's `Context` and background work. */
class KoinGraphTest : KoinGraphContractTest() {
    override fun startGraph(config: KoinAppDeclaration): Koin {
        initKoin(testEnvironment) {
            androidContext(InstrumentationRegistry.getInstrumentation().targetContext)
            config()
        }
        return GlobalContext.get()
    }
}