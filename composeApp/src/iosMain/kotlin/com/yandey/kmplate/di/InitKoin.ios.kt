package com.yandey.kmplate.di

import com.yandey.kmplate.core.security.forgetEarlierInstall

import com.yandey.kmplate.buildEnvironment

/**
 * Starts Koin for the iOS app, with the values of the environment its Xcode scheme built the framework for
 * (`KMPLATE_ENVIRONMENT`, ADR 0024). Swift: `InitKoin_iosKt.doInitKoin()`, once, in `iOSApp.init`.
 */
fun initKoin() {
    forgetEarlierInstall(appDirectories()) // before anything writes a file: an empty folder is how it knows a first launch
    initKoin(buildEnvironment)
}