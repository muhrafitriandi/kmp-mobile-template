package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test

class EncryptedValueTest {
    @Serializable
    private data class Person(
        val name: String,
        val email: String?,
    )

    /** [Person] after an update of the app. */
    @Serializable
    private data class PersonV2(
        val name: String,
        val email: String?,
        val phone: String = "none",
    )

    private val cipher = FakeDataCipher()
    private val people = EncryptedValue("people.content", Person.serializer(), cipher)
    private val ada = Person("Ada 🔐", null)

    @Test
    fun aValue_isReadBack_andTheCellShowsNoneOfIt() = runTest {
        val cell = people.encrypt(ada).getOrNull().shouldNotBeNull()

        cell shouldStartWith "enc1:"
        cell shouldNotContain "Ada"
        people.decrypt(cell) shouldBe Result.Success(ada)
    }

    @Test
    fun aRow_isStillRead_whenThePropertiesChanged() = runTest {
        val newer = EncryptedValue("people.content", PersonV2.serializer(), cipher)

        newer.decrypt(people.encrypt(ada).getOrNull().shouldNotBeNull()) shouldBe Result.Success(PersonV2("Ada 🔐", null))
        people.decrypt(newer.encrypt(PersonV2("Ada 🔐", null, phone = "1")).getOrNull().shouldNotBeNull()) shouldBe Result.Success(ada)
    }

    @Test
    fun aLostKey_orAValueThatNoLongerFits_isNull() = runTest {
        val cell = people.encrypt(ada).getOrNull().shouldNotBeNull()
        val other = EncryptedColumn("people.content", cipher).encrypt("""{"name":1""").getOrNull().shouldNotBeNull()

        EncryptedValue("people.content", Person.serializer(), FakeDataCipher(key = 7)).decrypt(cell) shouldBe Result.Success(null)
        people.decrypt(other) shouldBe Result.Success(null)
    }

    @Test
    fun aKeyThatCantBeReadNow_isAFailure_notALoss() = runTest {
        val cell = people.encrypt(ada).getOrNull().shouldNotBeNull()
        cipher.failure = DataError.Local.UNKNOWN

        people.decrypt(cell) shouldBe Result.Failure(DataError.Local.UNKNOWN)
        people.encrypt(ada) shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }
}