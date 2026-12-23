package com.yandey.kmplate.core.testing.security

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.security.DataCipher

/**
 * A [DataCipher] without cryptography: the output doesn't show the input, and reading it needs the same context and [key],
 * as with the real one. Give two fakes different keys for a lost key.
 */
class FakeDataCipher(private val key: Byte = 42) : DataCipher {
    /** When set, every call fails with it, as while the device's key can't be read. */
    var failure: DataError.Local? = null

    override suspend fun encrypt(plain: ByteArray, context: String): Result<ByteArray, DataError.Local> {
        failure?.let { return Result.Failure(it) }
        return Result.Success(scrambled(mark(context) + plain))
    }

    override suspend fun decrypt(encrypted: ByteArray, context: String): Result<ByteArray, DataError.Local> {
        failure?.let { return Result.Failure(it) }
        val mark = mark(context)
        val marked = scrambled(encrypted)
        val isReadable = marked.size >= mark.size && marked.copyOf(mark.size).contentEquals(mark)
        return if (isReadable) Result.Success(marked.copyOfRange(mark.size, marked.size)) else Result.Failure(DataError.Local.NOT_FOUND)
    }

    private fun mark(context: String): ByteArray = "$context:".encodeToByteArray()

    private fun scrambled(bytes: ByteArray): ByteArray = ByteArray(bytes.size) { (bytes[it].toInt() xor key.toInt()).toByte() }
}