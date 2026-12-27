package com.yandey.kmplate.core.security

/**
 * The [SecureStore] that holds only [DataCipher][com.yandey.kmplate.core.common.security.DataCipher]'s key, apart from the
 * app's: `SecureStore.clear()` must not make every encrypted file unreadable.
 */
internal interface DataKeyStore : SecureStore