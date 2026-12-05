package com.yandey.kmplate.di

import com.yandey.kmplate.core.observability.UncaughtExceptionReporter
import org.koin.dsl.KoinAppDeclaration
import org.koin.plugin.module.dsl.startKoin

/**
 * Starts Koin. Call it exactly once per process: `Application.onCreate` on Android, `iOSApp.init` on iOS (Swift:
 * `InitKoinKt.doInitKoin(config: nil)`). Never from a composable or `MainViewController`, which can run more than once.
 * Then every uncaught exception is sent to `CrashReporter` before the app crashes.
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin<KmplateApp>(config).koin.get<UncaughtExceptionReporter>().install()
}