package com.yandey.kmplate.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/**
 * The app's one Koin module (kmp-di-koin): it scans the app's root package, so every annotated class and every binding
 * function of every module `:composeApp` depends on is registered here, and nowhere else. A module adds no module class
 * of its own: its classes carry `@Single` / `@Factory` / `@KoinViewModel`, and what can't be annotated (a library type,
 * a value built by a factory) is a public top-level function in the module's `di` package. Keep the package the app's
 * root package: `rename-template.sh` rewrites it with every other one.
 */
@Module
@ComponentScan("com.yandey.kmplate")
@Configuration
class AppModule