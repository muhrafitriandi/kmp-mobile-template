package com.yandey.kmplate.feature.settings.data.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** The settings store and its preload are classes of their own (`AppSettingsStore`, `AppSettingsPreload`): no `@Named` needed. */
@Module
@ComponentScan("com.yandey.kmplate.feature.settings.data")
@Configuration
class SettingsDataModule