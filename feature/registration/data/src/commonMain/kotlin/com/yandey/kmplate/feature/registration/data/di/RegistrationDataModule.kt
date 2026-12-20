package com.yandey.kmplate.feature.registration.data.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** The profile store is a class of its own (`ProfileStore`): no `@Named` needed. */
@Module
@ComponentScan("com.yandey.kmplate.feature.registration.data")
@Configuration
class RegistrationDataModule