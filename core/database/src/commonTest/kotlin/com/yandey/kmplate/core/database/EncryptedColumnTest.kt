package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class EncryptedColumnTest {
    private val cipher = FakeDataCipher()
    private val email = EncryptedColumn("profile.email", cipher)

    @Test
    fun aValue_isReadBack_andTheCellDoesNotShowIt() = runTest {
        // The last one looks like an encrypted cell and must survive too.
        listOf("", "ada@example.com", "ключ 🔐", "enc1:hello").forEach { value ->
            val cell = email.encrypt(value).getOrNull().shouldNotBeNull()

            withClue(value) {
                if (value.isNotEmpty()) cell shouldNotContain value
                email.decrypt(cell) shouldBe Result.Success(value)
            }
        }
    }

    @Test
    fun aRowFromBeforeTheEncryption_isStillRead() = runTest {
        email.decrypt("ada@example.com") shouldBe Result.Success("ada@example.com")
    }

    @Test
    fun aLostKey_orACellOfAnotherColumn_isLost_andAKeyNotReadableNowIsNot() = runTest {
        val cell = email.encrypt("ada@example.com").getOrNull().shouldNotBeNull()
        val lost = Result.Failure(DataError.Local.NOT_FOUND)

        EncryptedColumn("profile.email", FakeDataCipher(key = 7)).decrypt(cell) shouldBe lost
        EncryptedColumn("profile.name", cipher).decrypt(cell) shouldBe lost
        email.decrypt("enc1:not base64!") shouldBe lost

        cipher.failure = DataError.Local.UNKNOWN
        email.decrypt(cell) shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }
}