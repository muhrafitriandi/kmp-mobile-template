package com.yandey.kmplate.core.security.di

import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.security.CoreSecurityEnvironment
import com.yandey.kmplate.core.security.integrity.IntegrityConfig
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/**
 * `SecureStore` is bound by the platform `SecureStoreImpl` (Keystore on Android, Keychain on iOS), and so is each
 * `IntegrityCheck`, which `DeviceIntegrityImpl` collects.
 */
@Module
@ComponentScan("com.yandey.kmplate.core.security")
@Configuration
class CoreSecurityModule {
    /** The environment's integrity settings, read once. */
    @Single
    fun integrityConfig(@Provided environment: EnvironmentConfig): IntegrityConfig =
        CoreSecurityEnvironment(environment).run { IntegrityConfig.of(enabled = integrityChecks, signingCert = signingCert) }
}