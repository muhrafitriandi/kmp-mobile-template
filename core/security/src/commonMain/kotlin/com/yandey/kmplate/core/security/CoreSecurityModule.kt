package com.yandey.kmplate.core.security

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** `SecureStore` is bound by the platform `SecureStoreImpl` (Keystore on Android, Keychain on iOS). */
@Module
@ComponentScan
@Configuration
class CoreSecurityModule