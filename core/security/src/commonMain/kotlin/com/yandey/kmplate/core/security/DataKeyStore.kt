package com.yandey.kmplate.core.security

/**
 * The [SecureStore] that holds only [DataCipher][com.yandey.kmplate.core.common.security.DataCipher]'s key, apart from the
 * app's: `SecureStore.clear()` on sign-out must not make every encrypted file unreadable.
 */
internal interface DataKeyStore : SecureStore