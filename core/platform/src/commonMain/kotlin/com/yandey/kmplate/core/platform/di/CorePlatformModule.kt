package com.yandey.kmplate.core.platform.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/**
 * The bindings of `core:platform`. Keep the public API small: an interface and its factory, each with a KDoc (Detekt
 * requires it, ADR 0018); implementations are `internal`. Platform
 * implementations go in androidMain / iosMain with a binding there (kmp-di-koin).
 */
@Module
@ComponentScan("com.yandey.kmplate.core.platform")
@Configuration
class CorePlatformModule