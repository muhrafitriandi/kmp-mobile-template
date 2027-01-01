package com.yandey.kmplate.core.notification.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** Notifications the app shows itself, and the question whether it may (ADR 0045). */
@Module
@ComponentScan("com.yandey.kmplate.core.notification")
@Configuration
class CoreNotificationModule