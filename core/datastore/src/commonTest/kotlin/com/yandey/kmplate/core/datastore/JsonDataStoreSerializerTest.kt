package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test

class JsonDataStoreSerializerTest {
    private suspend fun read(json: String): TestSettings = TestSettingsSerializer.readFrom(Buffer().writeUtf8(json))

    @Test
    fun writeThenRead_returnsTheSameValue_includingUnicode() = runTest {
        val settings = TestSettings(themeMode = "DARK 🌙 ß", launchCount = Int.MAX_VALUE)
        val buffer = Buffer()

        TestSettingsSerializer.writeTo(settings, buffer)

        TestSettingsSerializer.readFrom(buffer) shouldBe settings
    }

    @Test
    fun unknownAndMissingKeys_fallBackToDefaults_insteadOfFailing() = runTest {
        read("""{"themeMode":"DARK","removedInV2":true}""") shouldBe TestSettings(themeMode = "DARK")
        read("{}") shouldBe TestSettings()
    }

    @Test
    fun corruptContent_isACorruptionException() = runTest {
        listOf("", "{", "not json", """{"launchCount":"many"}""", "[]").forEach { content ->
            withClue("content=[$content]") { shouldThrow<CorruptionException> { read(content) } }
        }
    }
}