package com.yandey.kmplate.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/**
 * Bindings only the app can decide (`SignedOutTokenProvider` until an auth feature exists, `AppDirectories` per platform)
 * and the app-wide `AppearanceViewModel`.
 */
@Module
@ComponentScan("com.yandey.kmplate.di", "com.yandey.kmplate.appearance")
@Configuration
class AppModule