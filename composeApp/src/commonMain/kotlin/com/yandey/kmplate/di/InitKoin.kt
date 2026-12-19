package com.yandey.kmplate.di

import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.observability.UncaughtExceptionReporter
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration
import org.koin.plugin.module.dsl.startKoin

/**
 * Starts Koin. Call it exactly once per process: `Application.onCreate` on Android, `iOSApp.init` on iOS (Swift:
 * `InitKoinKt.doInitKoin(config: nil)`). Never from a composable or `MainViewController`, which can run more than once.
 * Then every uncaught exception is sent to `CrashReporter` before the app crashes, and background work starts
 * (WorkManager on Android, the BGTaskScheduler windows on iOS).
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoinGraph(config).get<BackgroundWork>().start()
}

/** The graph and the crash hook without background work, which leaves the process: app UI tests start this one. */
internal fun startKoinGraph(config: KoinAppDeclaration? = null): Koin = startKoin<KmplateApp>(config).koin.also { it.get<UncaughtExceptionReporter>().install() }