package com.yandey.kmplate

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.common.storage.UserData
import com.yandey.kmplate.core.notification.Notifications
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.platform.file.PickedFiles
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.testing.notification.FakeNotifications
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.platform.FakeLanguageSetting
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.storage.FakeUserData
import com.yandey.kmplate.core.testing.storage.testAppDirectories
import com.yandey.kmplate.di.startKoinGraph
import com.yandey.kmplate.integrity.FakeDeviceIntegrity
import com.yandey.kmplate.update.StorePage
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Starts the app's real Koin graph for an app UI test, with the build's `testEnvironment` (ADR 0024) and only what needs a `Context` or leaves the device replaced
 * (background work isn't started: the test bundle has no BGTaskScheduler identifiers),
 * then [overrides] (loaded last, so they win). Stop it with `stopKoin()` after the test.
 */
internal fun startAppTestKoin(vararg overrides: Module) {
    startKoinGraph(testEnvironment)
    loadKoinModules(listOf(deviceBoundaryModule) + overrides)
}

private val deviceBoundaryModule = module {
    // The Android provider reads the PackageManager, and these tests have no Context.
    single { AppInfo(version = "1.0.0", environment = "test") }
    // The Android implementation starts activities from the Context; a test must not leave the app anyway.
    single<ExternalActions> { FakeExternalActions() }
    // The Android page is named after the package, which the Context knows.
    single { StorePage("https://store.test/app") }
    // The Android implementation shows them through the Context.
    single<Notifications> { FakeNotifications() }
    // The Android implementation asks the Context for the language.
    single<LanguageSetting> { FakeLanguageSetting() }
    // The Android implementation reads what was picked through the Context.
    single<PickedFiles> { FakePickedFiles() }
    // The Android checks ask the Context. Nothing is found unless a test says so.
    single<DeviceIntegrity> { FakeDeviceIntegrity() }
    // The Android directory comes from the Context: the app's stores run on real files in a fresh temporary one instead.
    single { testAppDirectories() }
    // The Android key store opens its file through the Context.
    single<DataCipher> { FakeDataCipher() }
    // It collects every store of the app, and most of the Android ones need the Context.
    single<UserData> { FakeUserData() }
}