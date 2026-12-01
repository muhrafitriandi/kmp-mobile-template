package com.yandey.kmplate.di

import org.koin.dsl.KoinAppDeclaration
import org.koin.plugin.module.dsl.startKoin

/**
 * Starts Koin. Call it exactly once per process: `Application.onCreate` on Android, `iOSApp.init` on iOS (Swift:
 * `InitKoinKt.doInitKoin(config: nil)`). Never from a composable or `MainViewController`, which can run more than once.
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin<KmplateApp>(config)
}