package com.yandey.kmplate.core.security

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRetain
import platform.Security.SecItemCopyMatching
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import kotlin.test.Test
import kotlin.test.fail

/** TEMPORARY diagnostic (KMP-1303): prints the raw OSStatus of a Keychain read in the simulator test runner. */
@OptIn(ExperimentalForeignApi::class)
class KeychainProbeTest {
    private fun probe(callbacks: Boolean): Int = memScoped {
        val dictionary = if (callbacks) {
            CFDictionaryCreateMutable(null, 4.convert(), kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        } else {
            CFDictionaryCreateMutable(null, 4.convert(), null, null)
        }
        CFDictionaryAddValue(dictionary, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(dictionary, kSecAttrService, CFBridgingRetain("com.yandey.kmplate.probe"))
        CFDictionaryAddValue(dictionary, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(dictionary, kSecMatchLimit, kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>()
        SecItemCopyMatching(dictionary, result.ptr)
    }

    @Test
    fun printStatus() {
        fail(
            "KEYCHAIN-PROBE withCallbacks=${probe(
                callbacks = true,
            )} withoutCallbacks=${probe(callbacks = false)} (-25300 = not found, -34018 = missing entitlement, -50 = bad param)",
        )
    }
}