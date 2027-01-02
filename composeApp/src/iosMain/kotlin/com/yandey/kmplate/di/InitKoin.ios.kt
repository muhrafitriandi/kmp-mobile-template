package com.yandey.kmplate.di

import com.yandey.kmplate.buildEnvironment
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.notification.NotificationTaps
import com.yandey.kmplate.core.security.forgetEarlierInstall
import org.koin.mp.KoinPlatform

/**
 * Starts Koin for the iOS app, with the values of the environment its Xcode scheme built the framework for
 * (`KMPLATE_ENVIRONMENT`, ADR 0024). Swift: `InitKoin_iosKt.doInitKoin(remoteCrashReporter:)`, once, in `iOSApp.init`.
 */
fun initKoin(remoteCrashReporter: CrashReporter?) {
    forgetEarlierInstall(appDirectories()) // before anything writes a file: an empty folder is how it knows a first launch
    initKoin(buildEnvironment, remoteCrashReporter)
    KoinPlatform.getKoin().get<NotificationTaps>().start(::openDeepLink) // here, or the tap that starts the app is lost
}