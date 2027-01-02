package com.yandey.kmplate.di

import com.yandey.kmplate.buildEnvironment
import com.yandey.kmplate.core.notification.NotificationTaps
import com.yandey.kmplate.core.security.forgetEarlierInstall
import io.github.muhrafitriandi.inspectra.ktor.inspect
import io.ktor.client.HttpClient
import org.koin.mp.KoinPlatform

/**
 * Starts Koin for the iOS app, with the values of the environment its Xcode scheme built the framework for
 * (`KMPLATE_ENVIRONMENT`, ADR 0024). Swift: `InitKoin_iosKt.doInitKoin()`, once, in `iOSApp.init`.
 */
fun initKoin() {
    forgetEarlierInstall(appDirectories()) // before anything writes a file: an empty folder is how it knows a first launch
    initKoin(buildEnvironment)
    KoinPlatform.getKoin().get<NotificationTaps>().start(::openDeepLink) // here, or the tap that starts the app is lost
    // Debug builds: the floating button, with the app's API calls and mocks (ADR 0051). Empty in release.
    KoinPlatform.getKoin().get<HttpClient>().inspect(redact = setOf("X-Client-Id"))
}