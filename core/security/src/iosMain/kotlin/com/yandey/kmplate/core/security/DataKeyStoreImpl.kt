package com.yandey.kmplate.core.security

import org.koin.core.annotation.Single

/** A Keychain service of its own, next to the app's. */
@Single(binds = [DataKeyStore::class])
internal class DataKeyStoreImpl(service: String = KeychainConfig.DATA_KEYS) :
    DataKeyStore,
    SecureStore by SecureStoreImpl(service)