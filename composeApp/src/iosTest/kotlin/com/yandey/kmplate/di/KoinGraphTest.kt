package com.yandey.kmplate.di

import com.yandey.kmplate.testEnvironment
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration

/**
 * The real graph on the simulator, started the way `iOSApp.init` starts it but without background work: the test bundle
 * lists no `BGTaskScheduler` identifiers. `BackgroundScheduler` and `BackgroundWork` resolve through the task queue here.
 */
class KoinGraphTest : KoinGraphContractTest() {
    override fun startGraph(config: KoinAppDeclaration): Koin = startKoinGraph(testEnvironment, config)
}