package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.matchers.nulls.shouldBeNull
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
    fun aLostKey_isNull_andReportedOnce_withoutTheValue() = runTest {
        val cell = people.encrypt(ada).getOrNull().shouldNotBeNull()
        val afterRestore = EncryptedValue("people.content", Person.serializer(), FakeDataCipher(key = 7))

        val reported = unexpectedFailuresDuring { repeat(3) { afterRestore.decrypt(cell) shouldBe Result.Success(null) } }

        reported.map { it.message } shouldBe listOf("A stored value of people.content is lost")
    }

    @Test
    fun aValueThatNoLongerFits_isNull_andReportedWithoutItsText() = runTest {
        val column = EncryptedColumn("people.content", cipher)

        for (text in listOf("""{"name":"Ada"""", """{"name":"Ada"}""", "Ada")) {
            val cell = column.encrypt(text).getOrNull().shouldNotBeNull()
            val people = EncryptedValue("people.content", Person.serializer(), cipher)

            val reported = unexpectedFailuresDuring { people.decrypt(cell) shouldBe Result.Success(null) }

            reported.map { it.message } shouldBe listOf("A stored value of people.content is lost")
            reported.single().cause.shouldBeNull()
        }
    }

    @Test
    fun aKeyThatCantBeReadNow_isAFailure_notALoss() = runTest {
        val cell = people.encrypt(ada).getOrNull().shouldNotBeNull()
        cipher.failure = DataError.Local.UNKNOWN

        people.decrypt(cell) shouldBe Result.Failure(DataError.Local.UNKNOWN)
        people.encrypt(ada) shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }
}