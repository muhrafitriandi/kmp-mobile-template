package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.security.DataCipher
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/**
 * Everything private in a row as one value of type [T], encrypted together in one `TEXT` column (ADR 0030). A property
 * added to [T] is encrypted without further code. What a query filters or sorts by stays in a column of its own, unencrypted.
 * For one text, [EncryptedColumn] is enough.
 *
 * [T] is stored as JSON: give a property added after a release a default, so older rows are still read.
 *
 * @param name `table.column`. Part of the encryption: never rename it after release.
 */
class EncryptedValue<T : Any>(
    private val name: String,
    private val serializer: KSerializer<T>,
    cipher: DataCipher,
) {
    private val column = EncryptedColumn(name, cipher)
    private var lossReported = false

    /** What to store for [value]. */
    suspend fun encrypt(value: T): Result<String, DataError.Local> = column.encrypt(json.encodeToString(serializer, value))

    /**
     * The value of a [stored] cell, or null when it is lost for good: its key is gone, or it no longer fits [T]. Treat a
     * lost row as one that was never stored. A failure is about now (the key can't be read yet): keep the row.
     */
    suspend fun decrypt(stored: String): Result<T?, DataError.Local> = when (val text = column.decrypt(stored)) {
        is Result.Success -> Result.Success(parse(text.data) ?: lost())
        is Result.Failure -> if (text.error == DataError.Local.NOT_FOUND) Result.Success(lost()) else text
    }

    @Suppress("SwallowedException") // its message would quote the private value; lost() reports the column instead
    private fun parse(text: String): T? = try {
        json.decodeFromString(serializer, text)
    } catch (e: IllegalArgumentException) { // SerializationException, and a `require` in T's init block
        null
    }

    /** Reported once: a lost key loses every row, and a list reads them all again on each change. */
    private fun lost(): T? {
        if (!lossReported) UnexpectedFailures.report(LostValueException(name))
        lossReported = true
        return null
    }

    private companion object {
        /** An older version of the app can read a row with a property it doesn't know. */
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** A value of [column] can never be read again. */
internal class LostValueException(column: String) : Exception("A stored value of $column is lost")