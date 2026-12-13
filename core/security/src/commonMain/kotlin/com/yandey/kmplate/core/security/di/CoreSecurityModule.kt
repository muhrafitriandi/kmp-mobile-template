package com.yandey.kmplate.core.security.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** `SecureStore` is bound by the platform `SecureStoreImpl` (Keystore on Android, Keychain on iOS). */
@Module
@ComponentScan("com.yandey.kmplate.core.security")
@Configuration
public class CoreSecurityModule