package com.yandey.kmplate.core.network.serialization

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.time.Instant

/** One response with every way the backend writes a date. */
class ApiDatesTest {
    private val json = Json { explicitNulls = false }

    @Test
    fun eachField_isReadIntoItsType_withoutCodeOfItsOwn() {
        val response = """
            {
              "id": "TRX-001",
              "transactionDate": "2026-12-25T14:30:45+07:00",
              "createdAt": "2026-12-25T07:30:45Z",
              "dueDate": "2027-01-25",
              "updatedAt": 1798209045000
            }
        """

        json.decodeFromString<TransactionDto>(response) shouldBe TransactionDto(
            id = "TRX-001",
            transactionDate = Instant.parse("2026-12-25T07:30:45Z"),
            createdAt = Instant.parse("2026-12-25T07:30:45Z"),
            dueDate = LocalDate(2027, 1, 25),
            updatedAt = Instant.parse("2026-12-25T14:30:45Z"),
        )
    }

    @Test
    fun aDay_isNullWhenItCantBeRead_andARequestWritesOnlyTheDay() {
        json.decodeFromString<TransactionDto>("""{"id":"1","dueDate":"2027-02-30"}""") shouldBe TransactionDto(id = "1")
        json.encodeToString(TransactionDto(id = "1", dueDate = LocalDate(2027, 1, 25))) shouldBe """{"id":"1","dueDate":"2027-01-25"}"""
    }

    @Serializable
    private data class TransactionDto(
        val id: String,
        @Serializable(ApiDateSerializer::class) val transactionDate: Instant? = null,
        @Serializable(ApiDateSerializer::class) val createdAt: Instant? = null,
        @Serializable(ApiDaySerializer::class) val dueDate: LocalDate? = null,
        @Serializable(ApiDateSerializer::class) val updatedAt: Instant? = null,
    )
}