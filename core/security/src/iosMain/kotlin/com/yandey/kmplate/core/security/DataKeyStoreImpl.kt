package com.yandey.kmplate.core.security

import org.koin.core.annotation.Single
import platform.Foundation.NSBundle

/** A Keychain service of its own, next to the app's. */
@Single(binds = [DataKeyStore::class])
internal class DataKeyStoreImpl(service: String = "${NSBundle.mainBundle.bundleIdentifier ?: KeychainConfig.FALLBACK_SERVICE}.datakeys") :
    DataKeyStore,
    SecureStore by SecureStoreImpl(service)