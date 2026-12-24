package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.security.decryptText
import com.yandey.kmplate.core.common.security.encryptText
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test

/** Real encryption (the JDK on the host and on Android, CryptoKit on the simulator); only the key's store is in memory. */
class DataCipherImplTest {
    private class InMemoryKeyStore : DataKeyStore {
        val values = mutableMapOf<String, String>()
        var failure: DataError.Local? = null

        override suspend fun get(key: String): Result<String?, DataError.Local> {
            yield()
            return failure?.let { Result.Failure(it) } ?: Result.Success(values[key])
        }

        override suspend fun put(key: String, value: String): EmptyResult<DataError.Local> {
            values[key] = value
            return Result.Success(Unit)
        }

        override suspend fun remove(key: String): EmptyResult<DataError.Local> = Result.Success(Unit).also { values -= key }

        override suspend fun clear(): EmptyResult<DataError.Local> = Result.Success(Unit).also { values.clear() }
    }

    private val keys = InMemoryKeyStore()

    /** A new process: the key is read from [keys] again. */
    private fun TestScope.cipher() = DataCipherImpl(keys, TestAppDispatchers(StandardTestDispatcher(testScheduler)))

    @Test
    fun anyText_isReadBack_alsoByTheNextProcess() = runTest {
        listOf("", "ada@example.com", "pässwörd 🔐 ключ", "x".repeat(100_000)).forEach { text ->
            val encrypted = cipher().encryptText(text, "profile.email").getOrNull().shouldNotBeNull()

            withClue(text.take(20)) { cipher().decryptText(encrypted, "profile.email") shouldBe Result.Success(text) }
        }
    }

    @Test
    fun theSameText_isEncryptedDifferentlyEachTime() = runTest {
        val cipher = cipher()

        cipher.encryptText("ada", "profile.email") shouldNotBe cipher.encryptText("ada", "profile.email")
    }

    @Test
    fun dataMovedToAnotherPlace_orChanged_isLost_notReadWrongly() = runTest {
        val cipher = cipher()
        val encrypted = cipher.encrypt("ada".encodeToByteArray(), "profile.email").getOrNull().shouldNotBeNull()
        val lost = Result.Failure(DataError.Local.NOT_FOUND)

        cipher.decrypt(encrypted, "profile.name") shouldBe lost
        encrypted.indices.forEach { i ->
            val changed = encrypted.copyOf().also { it[i] = (it[i] + 1).toByte() }
            withClue("byte $i") { cipher.decrypt(changed, "profile.email") shouldBe lost }
        }
        listOf(0, 1, 11, 12, encrypted.size - 1).forEach { size -> withClue("$size bytes") { cipher.decrypt(encrypted.copyOf(size), "profile.email") shouldBe lost } }
        cipher.decryptText("not base64!", "profile.email") shouldBe lost
    }

    @Test
    fun aLostKey_isReplaced_andOldDataIsLost() = runTest {
        val old = cipher().encryptText("ada", "profile.email").getOrNull().shouldNotBeNull()
        keys.clear()
        val cipher = cipher()

        cipher.decryptText(old, "profile.email") shouldBe Result.Failure(DataError.Local.NOT_FOUND)
        cipher.decryptText(cipher.encryptText("new", "profile.email").getOrNull().shouldNotBeNull(), "profile.email") shouldBe Result.Success("new")
    }

    @Test
    fun aKeyThatCannotBeReadRightNow_isNotReplaced() = runTest {
        val old = cipher().encryptText("ada", "profile.email").getOrNull().shouldNotBeNull()
        val cipher = cipher()

        keys.failure = DataError.Local.UNKNOWN
        cipher.decryptText(old, "profile.email") shouldBe Result.Failure(DataError.Local.UNKNOWN)
        cipher.encryptText("new", "profile.email") shouldBe Result.Failure(DataError.Local.UNKNOWN)

        keys.failure = null
        cipher.decryptText(old, "profile.email") shouldBe Result.Success("ada")
    }

    @Test
    fun aFirstUseFromManyPlacesAtOnce_makesOneKey() = runTest {
        val cipher = cipher()

        val encrypted = List(20) { async { cipher.encryptText("$it", "c").getOrNull().shouldNotBeNull() } }.awaitAll()

        encrypted.forEachIndexed { i, text -> cipher().decryptText(text, "c") shouldBe Result.Success("$i") }
    }
}