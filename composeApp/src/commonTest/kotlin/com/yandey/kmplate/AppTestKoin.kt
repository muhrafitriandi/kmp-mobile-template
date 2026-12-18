package com.yandey.kmplate

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.di.startKoinGraph
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Starts the app's real Koin graph for an app UI test, with only what needs a `Context` or leaves the device replaced
 * (background work isn't started: the test bundle has no BGTaskScheduler identifiers),
 * then [overrides] (loaded last, so they win). Stop it with `stopKoin()` after the test.
 */
internal fun startAppTestKoin(vararg overrides: Module) {
    startKoinGraph()
    loadKoinModules(listOf(deviceBoundaryModule) + overrides)
}

private val deviceBoundaryModule = module {
    // The Android provider reads the PackageManager, and these tests have no Context.
    single { AppInfo(version = "1.0.0", environment = "test") }
    // The Android implementation starts activities from the Context; a test must not leave the app anyway.
    single<ExternalActions> { FakeExternalActions() }
    // sample:start settings
    // The settings sample is the app's AppearanceSource; its real store is a DataStore file, which needs a Context.
    single<SettingsRepository> { FakeSettingsRepository() }
    // sample:end
}