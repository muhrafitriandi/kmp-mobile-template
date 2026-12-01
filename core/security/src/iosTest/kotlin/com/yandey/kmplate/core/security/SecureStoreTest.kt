package com.yandey.kmplate.core.security

/** Runs the shared contract against the real Keychain (simulator). */
class SecureStoreTest : SecureStoreContractTest() {
    override fun createStore(): SecureStore = SecureStoreImpl(service = TEST_SERVICE)

    private companion object {
        const val TEST_SERVICE = "com.yandey.kmplate.securestore.test"
    }
}