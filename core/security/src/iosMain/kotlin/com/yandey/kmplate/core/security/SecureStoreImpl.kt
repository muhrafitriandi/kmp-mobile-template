package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import org.koin.core.annotation.Single
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecInteractionNotAllowed
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Generic-password Keychain items, one per key, under a service named after the bundle id. Readable after the first unlock
 * (background refresh works) and never synced or restored onto another device.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Single
class SecureStoreImpl(private val service: String = KeychainConfig.SECURE_STORE) : SecureStore {
    override suspend fun get(key: String): Result<String?, DataError.Local> = memScoped {
        val result = alloc<CFTypeRefVar>()
        val status = withQuery(itemQuery(key) + (kSecReturnData to kCFBooleanTrue) + (kSecMatchLimit to kSecMatchLimitOne)) {
            SecItemCopyMatching(it, result.ptr)
        }
        when (status) {
            errSecSuccess -> {
                val data = CFBridgingRelease(result.value) as? NSData
                Result.Success(data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() })
            }

            errSecItemNotFound -> Result.Success(null)

            else -> keychainFailure(status)
        }
    }

    override suspend fun put(key: String, value: String): EmptyResult<DataError.Local> {
        val data = NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding) ?: return Result.Failure(DataError.Local.UNKNOWN)
        val valueAttributes = listOf<Pair<CFStringRef?, Any?>>(kSecValueData to data)
        val updated = withQuery(itemQuery(key)) { query -> withQuery(valueAttributes) { attributes -> SecItemUpdate(query, attributes) } }
        val status = if (updated == errSecItemNotFound) {
            withQuery(itemQuery(key) + valueAttributes + (kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)) { SecItemAdd(it, null) }
        } else {
            updated
        }
        return status.toEmptyResult()
    }

    override suspend fun remove(key: String): EmptyResult<DataError.Local> = withQuery(itemQuery(key)) { SecItemDelete(it) }.toEmptyResult()

    override suspend fun clear(): EmptyResult<DataError.Local> = removeAll()

    /** [clear] for the first launch, which can't wait for a coroutine. */
    internal fun removeAll(): EmptyResult<DataError.Local> = withQuery(serviceQuery()) { SecItemDelete(it) }.toEmptyResult()

    private fun serviceQuery(): List<Pair<CFStringRef?, Any?>> = listOf(kSecClass to kSecClassGenericPassword, kSecAttrService to service)

    private fun itemQuery(key: String): List<Pair<CFStringRef?, Any?>> = serviceQuery() + (kSecAttrAccount to key)

    /** Deleting something that isn't there is not an error. */
    private fun Int.toEmptyResult(): EmptyResult<DataError.Local> = if (this == errSecSuccess || this == errSecItemNotFound) Result.Success(Unit) else keychainFailure(this)

    /** Before the first unlock after a restart no item is readable, which is expected; any other status is reported. */
    private fun keychainFailure(status: Int): Result.Failure<DataError.Local> {
        if (status != errSecInteractionNotAllowed) UnexpectedFailures.report(KeychainException(status))
        return Result.Failure(DataError.Local.UNKNOWN)
    }

    /** Builds a CFDictionary for one Security call and releases everything it retained afterwards. */
    private inline fun <T> withQuery(entries: List<Pair<CFStringRef?, Any?>>, block: (CFDictionaryRef?) -> T): T {
        val retained = mutableListOf<CFTypeRef?>()
        val dictionary = CFDictionaryCreateMutable(null, entries.size.convert(), null, null)
        entries.forEach { (key, value) ->
            // CF constants are already CF objects; Kotlin/ObjC values (String, NSData) are bridged and released below.
            val cfValue: CFTypeRef? = if (value is CPointer<*>) value else CFBridgingRetain(value).also { retained += it }
            CFDictionaryAddValue(dictionary, key, cfValue)
        }
        try {
            return block(dictionary)
        } finally {
            retained.forEach { CFRelease(it) }
            CFRelease(dictionary)
        }
    }
}

/** A Keychain call failed with [status], an `OSStatus` of the Security framework (`errSec…`). */
class KeychainException internal constructor(status: Int) : Exception("Keychain status $status")

/** The names this app's Keychain items are kept under. */
internal object KeychainConfig {
    /** The app's [SecureStore]. The bundle id is only missing in unit tests outside an app. */
    val SECURE_STORE = NSBundle.mainBundle.bundleIdentifier ?: "com.yandey.kmplate.securestore"

    /** [DataKeyStore]: apart from [SECURE_STORE], because clearing that one must keep the data readable. */
    val DATA_KEYS = "$SECURE_STORE.datakeys"

    /** Every name, for a first launch: a new one goes here too. */
    val services = listOf(SECURE_STORE, DATA_KEYS)
}