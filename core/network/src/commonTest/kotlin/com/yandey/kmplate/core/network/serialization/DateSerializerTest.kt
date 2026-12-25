package com.yandey.kmplate.core.network.serialization

import com.yandey.kmplate.core.common.date.DateInput
import com.yandey.kmplate.core.common.date.DateInputFormat
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.time.Instant

class DateSerializerTest {
    // The app's settings (HttpClientFactory).
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val moment = Instant.parse("2026-12-03T10:15:00Z")

    @Test
    fun aStringAndANumber_areRead() {
        dateIn("""{"at":"2026-12-03T10:15:00Z","id":1}""") shouldBe moment
        dateIn("""{"at":1796292900,"id":1}""") shouldBe moment
        dateIn("""{"at":"1796292900","id":1}""") shouldBe moment
    }

    @Test
    fun whatCantBeRead_isNull_andTheRestOfTheResponseStillArrives() {
        listOf("""{"id":1}""", """{"at":null,"id":1}""", """{"at":"soon","id":1}""", """{"at":{"day":3},"id":1}""", """{"at":[3],"id":1}""")
            .forEach { withClue(it) { json.decodeFromString<Dto>(it) shouldBe Dto(at = null, id = 1) } }
    }

    @Test
    fun aRequest_writesIso() {
        json.encodeToString(Dto(moment, id = 1)) shouldBe """{"at":"2026-12-03T10:15:00Z","id":1}"""
        json.encodeToString(Dto(null, id = 1)) shouldBe """{"id":1}"""
    }

    private fun dateIn(text: String) = json.decodeFromString<Dto>(text).at

    private object TestDateSerializer : DateSerializer(DateInput(DateInputFormat.Iso, DateInputFormat.EpochSeconds))

    @Serializable
    private data class Dto(
        @Serializable(TestDateSerializer::class) val at: Instant? = null,
        val id: Int,
    )
}